package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class ShoppingRepository(private val dao: ShoppingDao) {

    // Get all products, and pre-populate if database is empty
    fun getProductsFlow(): Flow<List<ProductEntity>> = dao.getAllProducts()

    suspend fun checkAndPrepopulateProducts() {
        if (dao.getProductCount() == 0) {
            val initialProducts = listOf(
                ProductEntity(
                    id = 1,
                    title = "Nordic Oak Armchair",
                    category = "Living Room",
                    price = 284.00,
                    description = "Handcrafted from solid European white oak. Features a curved backrest, elegant tapered legs, and high-density foam cushions upholstered in premium, eco-friendly textured linen.",
                    rating = 4.8,
                    imageKey = "chair",
                    isPopular = true
                ),
                ProductEntity(
                    id = 2,
                    title = "Ceramic Pendant Light",
                    category = "Kitchen",
                    price = 112.50,
                    description = "Hand-thrown speckled clay pendant lamp. Casts a warm, focused glow with its natural matte finish and adjustable organic cotton cord. Perfect for kitchen islands.",
                    rating = 4.6,
                    imageKey = "light",
                    isPopular = true
                ),
                ProductEntity(
                    id = 3,
                    title = "Clay Blossom Vase",
                    category = "Living Room",
                    price = 45.00,
                    description = "Minimalist raw clay vase with earthy textures. Designed to hold single botanical stems or dry prairie grass, adding rustic elegance to any mantel or table.",
                    rating = 4.5,
                    imageKey = "vase",
                    isPopular = false
                ),
                ProductEntity(
                    id = 4,
                    title = "Organic Linen Sofa",
                    category = "Living Room",
                    price = 899.00,
                    description = "Sink into cloud-like comfort with our deep-seated sofa. Crafted with FSC-certified pine wood, recycled steel springs, and 100% Belgian flax linen covers.",
                    rating = 4.9,
                    imageKey = "sofa",
                    isPopular = true
                ),
                ProductEntity(
                    id = 5,
                    title = "Fiddle Leaf Fig Plant",
                    category = "Bedroom",
                    price = 65.00,
                    description = "Bring nature indoors with this vibrant, broad-leaved Fiddle Leaf Fig. Grown organically, comes pre-potted in a lightweight terracotta-toned planter.",
                    rating = 4.7,
                    imageKey = "plant",
                    isPopular = false
                ),
                ProductEntity(
                    id = 6,
                    title = "Solid Teak Cutting Board",
                    category = "Kitchen",
                    price = 38.00,
                    description = "Heavyweight durable chopping board made from sustainably sourced Indonesian teak. Natural grain contrasts beautifully, treated only with food-safe beeswaxes.",
                    rating = 4.3,
                    imageKey = "board",
                    isPopular = false
                ),
                ProductEntity(
                    id = 7,
                    title = "Bamboo Salad Bowl",
                    category = "Kitchen",
                    price = 29.00,
                    description = "Handmade coiled bamboo bowl finished with a water-resistant matte interior coat. Ideal for tossing leafy greens or displaying fresh summer fruits.",
                    rating = 4.4,
                    imageKey = "bowl",
                    isPopular = false
                ),
                ProductEntity(
                    id = 8,
                    title = "Woven Rattan Pouf",
                    category = "Living Room",
                    price = 79.00,
                    description = "Versatile floor seating or footrest hand-woven from wild rattan. Extremely lightweight yet sturdy, stuffed with sustainable compressed fiber.",
                    rating = 4.5,
                    imageKey = "pouf",
                    isPopular = false
                ),
                ProductEntity(
                    id = 9,
                    title = "Oak Study Desk",
                    category = "Office",
                    price = 420.00,
                    description = "Clean desk featuring double drawers and built-in cable management. Compact profile suited for home offices and study nooks.",
                    rating = 4.7,
                    imageKey = "desk",
                    isPopular = true
                ),
                ProductEntity(
                    id = 10,
                    title = "Cork Desk Organizer",
                    category = "Office",
                    price = 24.50,
                    description = "Modular desk tidy set carved out of solid natural cork. Keeps your pens, paper clips, phone, and notebooks organized and easily reachable.",
                    rating = 4.2,
                    imageKey = "cork",
                    isPopular = false
                )
            )
            dao.insertProducts(initialProducts)
        }
    }

    // --- Cart ---
    fun getCartItems(): Flow<List<CartItemWithProduct>> = dao.getCartItems()

    suspend fun addToCart(productId: Int, quantity: Int = 1) {
        val existingItems = dao.getCartItems().first()
        val existing = existingItems.find { it.productId == productId }
        if (existing != null) {
            dao.insertCartItem(CartItemEntity(productId, existing.quantity + quantity))
        } else {
            dao.insertCartItem(CartItemEntity(productId, quantity))
        }
    }

    suspend fun updateCartItemQuantity(productId: Int, newQuantity: Int) {
        if (newQuantity <= 0) {
            dao.deleteCartItem(CartItemEntity(productId, 0))
        } else {
            dao.insertCartItem(CartItemEntity(productId, newQuantity))
        }
    }

    suspend fun removeFromCart(productId: Int) {
        dao.deleteCartItem(CartItemEntity(productId, 0))
    }

    suspend fun clearCart() {
        dao.clearCart()
    }

    // --- Favorites ---
    fun getFavoriteIds(): Flow<List<Int>> = dao.getFavoriteIds()

    suspend fun toggleFavorite(productId: Int) {
        val currentFavs = dao.getFavoriteIds().first()
        if (currentFavs.contains(productId)) {
            dao.removeFavorite(FavoriteEntity(productId))
        } else {
            dao.addFavorite(FavoriteEntity(productId))
        }
    }

    // --- Orders ---
    fun getOrdersWithItems(): Flow<List<OrderWithItems>> = dao.getOrdersWithItems()

    suspend fun updateOrderStatus(orderId: Int, newStatus: String) {
        val orders = dao.getOrdersWithItems().first()
        val orderWithItems = orders.find { it.order.id == orderId }
        if (orderWithItems != null) {
            val updatedOrder = orderWithItems.order.copy(status = newStatus)
            dao.updateOrder(updatedOrder)
        }
    }

    suspend fun createOrder(address: String, paymentMethod: String, cartItems: List<CartItemWithProduct>): Long {
        if (cartItems.isEmpty()) return -1L

        val totalAmount = cartItems.sumOf { it.price * it.quantity }
        val order = OrderEntity(
            timestamp = System.currentTimeMillis(),
            totalAmount = totalAmount,
            address = address,
            paymentMethod = paymentMethod,
            status = "Processing"
        )
        
        val orderId = dao.insertOrder(order).toInt()
        
        val orderItems = cartItems.map { item ->
            OrderItemEntity(
                orderId = orderId,
                productId = item.productId,
                quantity = item.quantity,
                price = item.price,
                productTitle = item.title
            )
        }
        
        dao.insertOrderItems(orderItems)
        dao.clearCart()
        return orderId.toLong()
    }

    // --- User Profile ---
    fun getUserProfile(): Flow<UserProfileEntity?> = dao.getUserProfile()

    suspend fun saveUserProfile(profile: UserProfileEntity) {
        dao.insertUserProfile(profile)
    }
}
