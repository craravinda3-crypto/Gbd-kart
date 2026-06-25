package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

@Composable
fun ProductIllustration(
    imageKey: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    iconColor: Color = MaterialTheme.colorScheme.primary
) {
    val icon: ImageVector = when (imageKey) {
        "chair" -> Icons.Rounded.Chair
        "light" -> Icons.Rounded.Light
        "vase" -> Icons.Rounded.LocalFlorist
        "sofa" -> Icons.Rounded.Weekend
        "plant" -> Icons.Rounded.Yard
        "board" -> Icons.Rounded.Kitchen
        "bowl" -> Icons.Rounded.RiceBowl
        "pouf" -> Icons.Rounded.FilterDrama
        "desk" -> Icons.Rounded.Desk
        "cork" -> Icons.Rounded.Category
        else -> Icons.Rounded.ShoppingBag
    }

    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        // Subtle background eco element
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(iconColor.copy(alpha = 0.08f))
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(36.dp)
        )
    }
}
