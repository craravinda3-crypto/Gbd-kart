package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ShoppingViewModel(private val repository: ShoppingRepository) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.checkAndPrepopulateProducts()
        }
        startOrderStatusAutoUpdater()
    }

    private fun startOrderStatusAutoUpdater() {
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(12000) // update every 12 seconds
                try {
                    val ordersList = orderHistory.value
                    for (orderWithItems in ordersList) {
                        val order = orderWithItems.order
                        val nextStatus = when (order.status) {
                            "Processing" -> "Shipped"
                            "Shipped" -> "Delivered"
                            else -> null
                        }
                        if (nextStatus != null) {
                            repository.updateOrderStatus(order.id, nextStatus)
                        }
                    }
                } catch (e: Exception) {
                    // Ignore transient errors
                }
            }
        }
    }

    fun advanceOrderStatus(orderId: Int) {
        viewModelScope.launch {
            val ordersList = orderHistory.value
            val orderWithItems = ordersList.find { it.order.id == orderId }
            if (orderWithItems != null) {
                val nextStatus = when (orderWithItems.order.status) {
                    "Processing" -> "Shipped"
                    "Shipped" -> "Delivered"
                    "Delivered" -> "Processing" // Allow loopback for testing
                    else -> "Processing"
                }
                repository.updateOrderStatus(orderId, nextStatus)
            }
        }
    }

    // --- UI Navigation ---
    private val _currentTab = MutableStateFlow("home")
    val currentTab: StateFlow<String> = _currentTab.asStateFlow()

    fun selectTab(tab: String) {
        _currentTab.value = tab
    }

    // --- Search & Category Filtering ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All Items")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    // --- Products, Favorites, and Cart ---
    val products: StateFlow<List<ProductEntity>> = repository.getProductsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteIds: StateFlow<List<Int>> = repository.getFavoriteIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cartItems: StateFlow<List<CartItemWithProduct>> = repository.getCartItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orderHistory: StateFlow<List<OrderWithItems>> = repository.getOrdersWithItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _priceRange = MutableStateFlow(0f..1000f)
    val priceRange: StateFlow<ClosedFloatingPointRange<Float>> = _priceRange.asStateFlow()

    fun updatePriceRange(range: ClosedFloatingPointRange<Float>) {
        _priceRange.value = range
    }

    fun resetPriceRange() {
        _priceRange.value = 0f..1000f
    }

    // Derived states
    val filteredProducts: Flow<List<ProductEntity>> = combine(
        products, searchQuery, selectedCategory, priceRange
    ) { prodList, query, cat, range ->
        prodList.filter { product ->
            val matchesCategory = query.isNotBlank() || cat == "All Items" || product.category.equals(cat, ignoreCase = true)
            val matchesQuery = query.isBlank() ||
                    product.title.contains(query, ignoreCase = true) ||
                    product.description.contains(query, ignoreCase = true) ||
                    product.category.contains(query, ignoreCase = true)
            val matchesPrice = product.price.toFloat() in range
            matchesCategory && matchesQuery && matchesPrice
        }
    }

    val cartSubtotal: StateFlow<Double> = cartItems.map { items ->
        items.sumOf { it.price * it.quantity }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val cartTax: StateFlow<Double> = cartSubtotal.map { subtotal ->
        subtotal * 0.08 // 8% standard tax
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val cartShipping: StateFlow<Double> = cartSubtotal.map { subtotal ->
        if (subtotal > 0 && subtotal < 150.0) 15.0 else 0.0 // Free shipping over $150
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val cartTotal: StateFlow<Double> = combine(cartSubtotal, cartTax, cartShipping) { sub, tax, ship ->
        sub + tax + ship
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // --- Product Detail View ---
    private val _selectedProduct = MutableStateFlow<ProductEntity?>(null)
    val selectedProduct: StateFlow<ProductEntity?> = _selectedProduct.asStateFlow()

    fun showProductDetails(product: ProductEntity) {
        _selectedProduct.value = product
    }

    fun dismissProductDetails() {
        _selectedProduct.value = null
    }

    // --- Product Favoriting ---
    fun toggleFavorite(productId: Int) {
        viewModelScope.launch {
            repository.toggleFavorite(productId)
        }
    }

    // --- Cart Actions ---
    fun addToCart(productId: Int, quantity: Int = 1) {
        viewModelScope.launch {
            repository.addToCart(productId, quantity)
        }
    }

    fun updateCartItemQuantity(productId: Int, newQuantity: Int) {
        viewModelScope.launch {
            repository.updateCartItemQuantity(productId, newQuantity)
        }
    }

    fun removeFromCart(productId: Int) {
        viewModelScope.launch {
            repository.removeFromCart(productId)
        }
    }

    // --- Checkout state ---
    private val _isCheckingOut = MutableStateFlow(false)
    val isCheckingOut: StateFlow<Boolean> = _isCheckingOut.asStateFlow()

    private val _shippingAddress = MutableStateFlow("")
    val shippingAddress: StateFlow<String> = _shippingAddress.asStateFlow()

    private val _paymentMethod = MutableStateFlow("Card") // Card, Cash, Google Pay
    val paymentMethod: StateFlow<String> = _paymentMethod.asStateFlow()

    private val _orderSuccessId = MutableStateFlow<Long?>(null)
    val orderSuccessId: StateFlow<Long?> = _orderSuccessId.asStateFlow()

    // --- User Profile ---
    val userProfile: StateFlow<UserProfileEntity> = repository.getUserProfile()
        .map { it ?: UserProfileEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfileEntity())

    fun saveUserProfile(profile: UserProfileEntity) {
        viewModelScope.launch {
            repository.saveUserProfile(profile)
        }
    }

    fun startCheckout() {
        _isCheckingOut.value = true
        _orderSuccessId.value = null

        val profile = userProfile.value
        val formattedAddress = listOfNotNull(
            profile.street.takeIf { it.isNotBlank() },
            profile.city.takeIf { it.isNotBlank() },
            profile.state.takeIf { it.isNotBlank() },
            profile.zipCode.takeIf { it.isNotBlank() }
        ).joinToString(", ")

        if (formattedAddress.isNotBlank()) {
            _shippingAddress.value = formattedAddress
        }
        if (profile.defaultPaymentMethod.isNotBlank()) {
            _paymentMethod.value = profile.defaultPaymentMethod
        }
    }

    fun cancelCheckout() {
        _isCheckingOut.value = false
    }

    fun updateShippingAddress(address: String) {
        _shippingAddress.value = address
    }

    fun updatePaymentMethod(method: String) {
        _paymentMethod.value = method
    }

    fun submitOrder() {
        val addressVal = _shippingAddress.value.trim()
        val paymentVal = _paymentMethod.value
        val currentItems = cartItems.value
        if (addressVal.isEmpty() || currentItems.isEmpty()) return

        viewModelScope.launch {
            val orderId = repository.createOrder(addressVal, paymentVal, currentItems)
            if (orderId != -1L) {
                _orderSuccessId.value = orderId
                _isCheckingOut.value = false
                _shippingAddress.value = ""
                _currentTab.value = "orders" // Redirect to orders history to see status
            }
        }
    }

    fun dismissOrderSuccess() {
        _orderSuccessId.value = null
    }
}

class ShoppingViewModelFactory(private val repository: ShoppingRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ShoppingViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ShoppingViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
