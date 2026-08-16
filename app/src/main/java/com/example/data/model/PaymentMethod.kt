package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class PaymentMethod(
    val title: String,
    val icon: ImageVector,
    val color: Color
) {
    CASH("Cash", Icons.Default.Payments, Color(0xFF10B981)),
    BANK_ACCOUNT("Bank Account", Icons.Default.AccountBalance, Color(0xFF2563EB)),
    EASYPAISA("EasyPaisa", Icons.Default.Smartphone, Color(0xFF16A34A)),
    JAZZCASH("JazzCash", Icons.Default.PhoneAndroid, Color(0xFFDC2626)),
    CREDIT_CARD("Credit Card", Icons.Default.CreditCard, Color(0xFF7C3AED)),
    DEBIT_CARD("Debit Card", Icons.Default.AccountBalanceWallet, Color(0xFF0284C7)),
    OTHER("Other", Icons.Default.MoreHoriz, Color(0xFF6B7280));

    companion object {
        fun fromTitle(title: String): PaymentMethod {
            return entries.find { it.title.equals(title, ignoreCase = true) } ?: OTHER
        }

        fun getAllTitles(): List<String> {
            return entries.map { it.title }
        }
    }
}
