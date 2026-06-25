package com.example.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.ui.graphics.vector.ImageVector

object IconHelper {
    fun getIconByName(name: String): ImageVector {
        return when (name.lowercase()) {
            "chair" -> Icons.Filled.Chair
            "lightbulb" -> Icons.Filled.Lightbulb
            "bed" -> Icons.Filled.Bed
            "coffee" -> Icons.Filled.Coffee
            "spa" -> Icons.Filled.Spa
            "layers" -> Icons.Filled.Layers
            "eco" -> Icons.Filled.Eco
            "table" -> Icons.Filled.TableRestaurant
            else -> Icons.Filled.Help
        }
    }
}
