package com.devmastercrack.finia.presentation.finia.model

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.devmastercrack.finia.core.theme.FiniaColors

enum class AccountType(val label: String) {
    CASH("Efectivo"),
    SAVINGS("Cuenta de ahorro"),
    DEBIT("Tarjeta de débito"),
    CREDIT("Tarjeta de crédito"),
}

enum class CardNetwork { VISA, MASTERCARD, AMEX, CARNET, OTHER }

sealed class CardBackground {
    data class Solid(val color: Color) : CardBackground()
    data class Gradient(val brush: Brush) : CardBackground()
}

/**
 * Mirrors the single flat `accounts[]` shape from Finia.dc.html: one model for every
 * account type, with card-specific fields left null for cash/savings accounts.
 */
data class Account(
    val id: String,
    val nombre: String,
    val tipo: AccountType,
    val emoji: String,
    val iconBg: Color,
    val cardBg: CardBackground,
    val cardFg: Color,
    // Cash / savings / debit balance
    val saldo: Double = 0.0,
    val saldoInicial: Double = 0.0,
    // Debit / credit card extras
    val digitos: String? = null,
    val network: CardNetwork? = null,
    val banco: String? = null,
    // Credit only
    val capacidad: Double? = null,
    val deudaTarjeta: Double? = null,
    val limite: Double? = null,
    val gastadoCorte: Double? = null,
    val corte: String? = null,
    val pago: String? = null,
) {
    val isCredit: Boolean get() = tipo == AccountType.CREDIT
    val isCard: Boolean get() = tipo == AccountType.CREDIT || tipo == AccountType.DEBIT
}

fun CardBackground.solidOrFallback(): Color = when (this) {
    is CardBackground.Solid -> color
    is CardBackground.Gradient -> FiniaColors.GoldCardGradientEnd
}

/** True when [color] is the "Sin color" card (current or the old pale gray one). */
fun isNoColorCard(color: Color): Boolean =
    color == FiniaColors.NoColorCardBg || color == FiniaColors.LegacyNoColorCardBg

/** Soft sheen laid over the "Sin color" card: a touch lighter on top, deeper at the bottom. */
val NoColorCardSheen: Brush = Brush.linearGradient(
    0f to Color.White.copy(alpha = 0.09f),
    0.55f to Color.Transparent,
    1f to Color.Black.copy(alpha = 0.16f),
)

/** Hairline light border that outlines the "Sin color" card against the light screen. */
val NoColorCardBorder: Color = Color.White.copy(alpha = 0.10f)

fun defaultEmojiFor(type: AccountType): String = when (type) {
    AccountType.CASH -> "💵"
    AccountType.SAVINGS -> "🐷"
    AccountType.DEBIT -> "💳"
    AccountType.CREDIT -> "🪙"
}

/**
 * Default color of the new account's icon circle per type (the user can still change it):
 * cash = Finia green, debit = muted slate blue, credit = near-black. The sheet's accent
 * stays Finia green on every tab.
 */
fun newAccountIconColorFor(type: AccountType): Color = when (type) {
    AccountType.DEBIT -> Color(0xFF4A6375)
    AccountType.CREDIT -> Color(0xFF1A1C19)
    else -> FiniaColors.Accent
}

/**
 * Card background for the color picked in "Ícono y color": the color paints the whole card;
 * "Sin color" ([Color.Transparent]) gives the neutral card.
 */
fun accountCardBgFor(picked: Color): Color =
    if (picked == Color.Transparent) FiniaColors.NoColorCardBg else picked

/** Readable text color on top of [accountCardBgFor]: dark on light cards, cream on dark ones. */
fun accountCardFgFor(picked: Color): Color = when {
    picked == Color.Transparent -> FiniaColors.NoColorCardFg
    picked.luminance() > 0.35f -> FiniaColors.NeutralCardFg
    else -> FiniaColors.DebitCardFg
}

val NewAccountEmojiOptions = listOf(
    "🏦", "💵", "🐷", "💳",
    "🪙", "💰", "👛", "💼",
    "🎯", "✈️", "🛍️", "🏠",
    "🚗", "🎓", "❤️", "📱",
)
val AccountEmojiOptions = listOf("💵", "🐷", "💳", "🏦", "🪙", "💰", "🎯", "📱")
val NewCategoryEmojiOptions = listOf("🏷️", "🍔", "🚗", "🏠", "💼", "🎉", "❤️", "🎓", "✈️", "🎮", "🛒", "☕")

val PastelIconBg = FiniaColors.PastelBlue
