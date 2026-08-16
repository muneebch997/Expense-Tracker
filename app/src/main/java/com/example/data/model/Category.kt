package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class ExpenseCategory(
    val title: String,
    val icon: ImageVector,
    val color: Color
) {
    FOOD("Food", Icons.Default.Restaurant, Color(0xFFF97316)),
    FUEL("Fuel", Icons.Default.LocalGasStation, Color(0xFFEAB308)),
    GROCERY("Grocery", Icons.Default.ShoppingCart, Color(0xFF22C55E)),
    SHOPPING("Shopping", Icons.Default.ShoppingBag, Color(0xFFA855F7)),
    BILLS("Bills", Icons.Default.Receipt, Color(0xFFEF4444)),
    RENT("Rent", Icons.Default.Home, Color(0xFF14B8A6)),
    MEDICAL("Medical", Icons.Default.MedicalServices, Color(0xFFEC4899)),
    EDUCATION("Education", Icons.Default.School, Color(0xFF3B82F6)),
    ENTERTAINMENT("Entertainment", Icons.Default.Movie, Color(0xFF6366F1)),
    TRAVEL("Travel", Icons.Default.DirectionsCar, Color(0xFF06B6D4)),
    GIFTS("Gifts", Icons.Default.CardGiftcard, Color(0xFFF43F5E)),
    TRANSFER("Transfer", Icons.Default.SwapHoriz, Color(0xFF64748B)),
    OTHER("Other", Icons.Default.Category, Color(0xFF8B5CF6));

    companion object {
        fun fromTitle(title: String): ExpenseCategory {
            return entries.find { it.title.equals(title, ignoreCase = true) } ?: OTHER
        }

        fun getAllTitles(): List<String> {
            return entries.map { it.title }
        }
    }
}
