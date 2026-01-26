package com.chulo.kaching.compose_demo

import androidx.compose.ui.graphics.Color

/**
 * Kaching App Color Palette - Fresh Finance Green Theme
 * 
 * Inspired by modern finance apps like Mint, Robinhood, Grab
 * - VIBRANT GREEN: Primary, growth, money
 * - WHITE/LIGHT: Clean, professional
 * - CORAL/RED: Expenses, alerts
 */

// ============== PRIMARY COLORS (Vibrant Finance Green) ==============
val Primary = Color(0xFF00C853)           // Bright green (like Grab/Robinhood)
val PrimaryLight = Color(0xFF69F0AE)      // Light green
val PrimaryDark = Color(0xFF00A843)       // Deep green
val PrimaryContainer = Color(0xFFB9F6CA)  // Soft green background

// ============== ACCENT COLORS ==============
val Accent = Color(0xFFFF6B6B)            // Coral for expenses
val AccentLight = Color(0xFFFFE0E0)       // Light coral
val AccentDark = Color(0xFFE53935)        // Deep coral

// ============== SEMANTIC COLORS ==============
// Income - Green (growth, money - natural for income)
val Income = Color(0xFF10B981)            // Emerald-500 - Green for income
val IncomeLight = Color(0xFFD1FAE5)       // Light green
val IncomeDark = Color(0xFF059669)        // Deep green

// Expense - Strong Red (clear warning)
val Expense = Color(0xFFF44336)           // Red - unmistakable expense
val ExpenseLight = Color(0xFFFFCDD2)      // Light red
val ExpenseDark = Color(0xFFD32F2F)       // Deep red

// Warning - Amber
val Warning = Color(0xFFFFB300)
val WarningLight = Color(0xFFFFF3CD)
val WarningDark = Color(0xFFFF8F00)

// Error - Red
val Error = Color(0xFFE53935)
val ErrorLight = Color(0xFFFFCDD2)
val ErrorDark = Color(0xFFC62828)

// ============== CHART COLORS (Vibrant palette) ==============
val ChartFood = Color(0xFFFF7043)         // Deep Orange
val ChartTransport = Color(0xFF42A5F5)    // Blue
val ChartShopping = Color(0xFFAB47BC)     // Purple
val ChartEntertainment = Color(0xFFFFCA28) // Amber
val ChartBills = Color(0xFF26A69A)        // Teal
val ChartHealth = Color(0xFF66BB6A)       // Light Green
val ChartEducation = Color(0xFF5C6BC0)    // Indigo
val ChartOther = Color(0xFF78909C)        // Blue Grey

// ============== TEXT COLORS ==============
val TextPrimary = Color(0xFF212121)       // Almost black
val TextSecondary = Color(0xFF757575)     // Grey
val TextHint = Color(0xFFBDBDBD)          // Light grey
val TextOnDark = Color(0xFFFFFFFF)
val TextOnPrimary = Color(0xFFFFFFFF)

// ============== BACKGROUND COLORS ==============
val BackgroundPrimary = Color(0xFFF5F5F5) // Light grey
val BackgroundCard = Color(0xFFFFFFFF)    // White
val BackgroundElevated = Color(0xFFFFFFFF)
val BackgroundGray100 = Color(0xFFF5F5F5)
val BackgroundGray200 = Color(0xFFEEEEEE)
val BackgroundPink50 = Color(0xFFE8F5E9)  // Very light green

// ============== GRADIENT COLORS ==============
val GradientStart = Color(0xFF00C853)     // Bright green
val GradientMiddle = Color(0xFF69F0AE)    // Light green
val GradientEnd = Color(0xFFB9F6CA)       // Soft green
val GradientBalanceStart = Color(0xFF00C853)
val GradientBalanceEnd = Color(0xFF00A843)
val GradientSmartInsightStart = Color(0xFFE8F5E9)
val GradientSmartInsightEnd = Color(0xFFF1F8E9)
val TextCard = Color(0xFFFFFFFF)          // White - high contrast on colored cards


// ============== SPECIAL PURPOSE ==============
val AIFeature = Color(0xFF7C4DFF)         // Deep Purple
val AIFeatureLight = Color(0xFFEDE7F6)
val NavSelected = Primary
val NavUnselected = Color(0xFFBDBDBD)

// ============== CATEGORY BACKGROUNDS ==============
val CategoryFoodBg = Color(0xFFFBE9E7)    // Orange tint
val CategoryTransportBg = Color(0xFFE3F2FD) // Blue tint
val CategoryShoppingBg = Color(0xFFF3E5F5) // Purple tint
val CategoryEntertainmentBg = Color(0xFFFFF8E1) // Amber tint
val CategoryBillsBg = Color(0xFFE0F2F1)   // Teal tint
val CategoryHealthBg = Color(0xFFE8F5E9)  // Green tint
val CategoryEducationBg = Color(0xFFE8EAF6) // Indigo tint

// ============== STATUS INDICATORS ==============
val StatusOnTrack = Income
val StatusNearLimit = Warning
val StatusOverBudget = Error
val StatusWarning = Warning
val StatusSuccess = Color(0xFF00C853)
val StatusDanger = Color(0xFFE53935)

// ============== LEGACY COMPATIBILITY ==============
val CoralPink = Primary
val CoralPinkLight = PrimaryLight
val CoralPinkDark = PrimaryDark

val Peach = Color(0xFFFFCC80)
val PeachLight = Color(0xFFFFE0B2)
val PeachDark = Color(0xFFFFB74D)

val Mint = Income
val MintLight = IncomeLight
val MintDark = IncomeDark

val Lavender = Color(0xFFB388FF)
val LavenderLight = Color(0xFFEDE7F6)
val LavenderDark = Color(0xFF7C4DFF)

val SoftYellow = Color(0xFFFFF59D)
val SoftYellowLight = Color(0xFFFFFDE7)

val CandyPink = Accent
val CandyBlue = Color(0xFF81D4FA)
val CandyBlueDark = Color(0xFF29B6F6)
val CandyYellow = Color(0xFFFFE082)
val CandyPurple = Color(0xFFCE93D8)

val ChartPink = Accent
val ChartBlue = Color(0xFF42A5F5)
val ChartYellow = Color(0xFFFFCA28)
val ChartGreen = Primary

val Emerald400 = Color(0xFF00C853)
val DarkPurple = Color(0xFF212121)
val StartPink = Primary
val EndPink = PrimaryLight
val LightPinkBg = Color(0xFFE8F5E9)
val BorderPink = Color(0xFF69F0AE)

val LegacyIncome = Income
val LegacyExpense = Expense

// ============== SEMANTIC THEME OBJECT ==============
object KachingColors {
    val primary = Primary
    val primaryLight = PrimaryLight
    val primaryDark = PrimaryDark
    val accent = Accent
    
    val income = Income
    val expense = Expense
    val warning = Warning
    val error = Error
    
    val background = BackgroundPrimary
    val surface = BackgroundCard
    val surfaceVariant = BackgroundGray100
    
    val textPrimary = TextPrimary
    val textSecondary = TextSecondary
    val textHint = TextHint
    val textOnPrimary = TextOnPrimary
    
    val chartColors = listOf(
        ChartFood, ChartTransport, ChartShopping,
        ChartEntertainment, ChartBills, ChartHealth,
        ChartEducation, ChartOther
    )
}
