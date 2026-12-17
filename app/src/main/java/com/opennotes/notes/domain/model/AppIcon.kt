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

package com.opennotes.notes.domain.model

enum class AppIcon(
    val aliasSuffix: String,
    val title: String,
    val colorHex: Long,
) {
    DEFAULT("Default", "Default (Orange)", 0xFFFF9800),
    RED("Red", "Red", 0xFFF44336),
    PINK("Pink", "Pink", 0xFFE91E63),
    PURPLE("Purple", "Purple", 0xFF9C27B0),
    DEEP_PURPLE("DeepPurple", "Deep Purple", 0xFF673AB7),
    INDIGO("Indigo", "Indigo", 0xFF3F51B5),
    BLUE("Blue", "Blue", 0xFF2196F3),
    LIGHT_BLUE("LightBlue", "Light Blue", 0xFF03A9F4),
    CYAN("Cyan", "Cyan", 0xFF00BCD4),
    TEAL("Teal", "Teal", 0xFF009688),
    GREEN("Green", "Green", 0xFF4CAF50),
    LIGHT_GREEN("LightGreen", "Light Green", 0xFF8BC34A),
    LIME("Lime", "Lime", 0xFFCDDC39),
    YELLOW("Yellow", "Yellow", 0xFFFFEB3B),
    AMBER("Amber", "Amber", 0xFFFFC107),

    DEEP_ORANGE("DeepOrange", "Deep Orange", 0xFFFF5722),
    BROWN("Brown", "Brown", 0xFF795548),
    GREY("Grey", "Grey", 0xFF9E9E9E),
    BLUE_GREY("BlueGrey", "Blue Grey", 0xFF607D8B),
    BLACK("Black", "Black", 0xFF000000),
}
