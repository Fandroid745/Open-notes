/*
 *
 *  *  Copyright (c) 2026 Dhanush Sugganahalli <dhanush41230@gmail.com>
 *  *
 *  *  This program is free software; you can redistribute it and/or modify it under
 *  *  the terms of the GNU General Public License as published by the Free Software
 *  *  Foundation; either version 3 of the License, or (at your option) any later
 *  *  version.
 *  *
 *  *  This program is distributed in the hope that it will be useful, but WITHOUT ANY
 *  *  WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A
 *  *  PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *  *
 *  *  You should have received a copy of the GNU General Public License along with
 *  *  this program.  If not, see <http://www.gnu.org/licenses/>.
 *
 */

package com.opennotes.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.opennotes.R

/**
 * Roboto Flex variable font bundled under the SIL Open Font License 1.1.
 * License text is packaged at assets/licenses/RobotoFlex-OFL.txt.
 */
@OptIn(ExperimentalTextApi::class)
private fun robotoFlexFont(
    weight: FontWeight,
    style: FontStyle = FontStyle.Normal,
): Font {
    val variations =
        if (style == FontStyle.Italic) {
            FontVariation.Settings(
                FontVariation.weight(weight.weight),
                FontVariation.slant(-10f),
            )
        } else {
            FontVariation.Settings(FontVariation.weight(weight.weight))
        }

    return Font(
        resId = R.font.roboto_flex,
        weight = weight,
        style = style,
        variationSettings = variations,
    )
}

val RobotoFlex =
    FontFamily(
        robotoFlexFont(FontWeight.Normal),
        robotoFlexFont(FontWeight.Medium),
        robotoFlexFont(FontWeight.SemiBold),
        robotoFlexFont(FontWeight.Bold),
        robotoFlexFont(FontWeight.ExtraBold),
        robotoFlexFont(FontWeight.Normal, FontStyle.Italic),
        robotoFlexFont(FontWeight.Medium, FontStyle.Italic),
        robotoFlexFont(FontWeight.SemiBold, FontStyle.Italic),
        robotoFlexFont(FontWeight.Bold, FontStyle.Italic),
        robotoFlexFont(FontWeight.ExtraBold, FontStyle.Italic),
    )

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val DefaultTypography = Typography()

private fun TextStyle.expressive(
    fontWeight: FontWeight,
    letterSpacing: TextUnit = this.letterSpacing,
): TextStyle =
    copy(
        fontFamily = RobotoFlex,
        fontWeight = fontWeight,
        letterSpacing = letterSpacing,
    )

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val AppTypography =
    Typography(
        displayLarge =
            DefaultTypography.displayLarge.expressive(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
            ),
        displayMedium =
            DefaultTypography.displayMedium.expressive(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.25).sp,
            ),
        displaySmall =
            DefaultTypography.displaySmall.expressive(
                fontWeight = FontWeight.Bold,
            ),
        headlineLarge =
            DefaultTypography.headlineLarge.expressive(
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.25).sp,
            ),
        headlineMedium =
            DefaultTypography.headlineMedium.expressive(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.1).sp,
            ),
        headlineSmall =
            DefaultTypography.headlineSmall.expressive(
                fontWeight = FontWeight.SemiBold,
            ),
        titleLarge =
            DefaultTypography.titleLarge.expressive(
                fontWeight = FontWeight.SemiBold,
            ),
        titleMedium =
            DefaultTypography.titleMedium.expressive(
                fontWeight = FontWeight.Medium,
            ),
        titleSmall =
            DefaultTypography.titleSmall.expressive(
                fontWeight = FontWeight.Medium,
            ),
        bodyLarge =
            DefaultTypography.bodyLarge.expressive(
                fontWeight = FontWeight.Normal,
            ),
        bodyMedium =
            DefaultTypography.bodyMedium.expressive(
                fontWeight = FontWeight.Normal,
            ),
        bodySmall =
            DefaultTypography.bodySmall.expressive(
                fontWeight = FontWeight.Normal,
            ),
        labelLarge =
            DefaultTypography.labelLarge.expressive(
                fontWeight = FontWeight.Medium,
            ),
        labelMedium =
            DefaultTypography.labelMedium.expressive(
                fontWeight = FontWeight.Medium,
            ),
        labelSmall =
            DefaultTypography.labelSmall.expressive(
                fontWeight = FontWeight.Medium,
            ),
    )
