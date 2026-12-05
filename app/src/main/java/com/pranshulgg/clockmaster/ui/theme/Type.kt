package com.pranshulgg.clockmaster.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import com.pranshulgg.clockmaster.R
import com.pranshulgg.clockmaster.expressive.ui.theme.clockTypography

@OptIn(ExperimentalTextApi::class)
val RobotoFlexRegular = FontFamily(
    Font(
        resId = R.font.google_sans_flex,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    )
)

@OptIn(ExperimentalTextApi::class)
val RobotoFlexMedium = FontFamily(
    Font(
        resId = R.font.google_sans_flex,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    )
)

@OptIn(ExperimentalTextApi::class)
val RobotoFlexBold = FontFamily(
    Font(
        resId = R.font.google_sans_flex,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

@OptIn(ExperimentalTextApi::class)
val RobotoFlexWide = FontFamily(
    Font(
        resId = R.font.google_sans_flex,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(700),
            FontVariation.width(125f)
        )
    )
)

val AppTypography: Typography = clockTypography()
