package net.wastu.memoize.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.wastu.memoize.R

private val LUCIDE_NAME_REGEX = Regex("^[a-z0-9-]+$")

internal val SPACE_ICON_PRESETS = listOf(
    "folder",
    "lightbulb",
    "archive",
    "book-open",
    "briefcase",
    "code",
    "rocket",
    "star",
    "heart",
    "house",
    "compass",
    "layers",
    "sparkles",
    "target",
    "users",
    "wrench",
)

@DrawableRes
internal fun spaceIconResource(rawIcon: String): Int? {
    val trimmed = rawIcon.trim()
    if (trimmed.isEmpty()) return R.drawable.ic_space_folder
    val normalized = trimmed.removePrefix("lucide:").lowercase()
    return when (normalized) {
        "archive" -> R.drawable.ic_space_archive
        "asterisk", "astroid" -> R.drawable.ic_space_asterisk
        "book" -> R.drawable.ic_space_book
        "book-open" -> R.drawable.ic_space_book_open
        "bookmark" -> R.drawable.ic_space_bookmark
        "briefcase" -> R.drawable.ic_space_briefcase
        "calendar" -> R.drawable.ic_space_calendar
        "camera" -> R.drawable.ic_space_camera
        "chart-no-axes-combined" -> R.drawable.ic_space_chart_no_axes_combined
        "check-check" -> R.drawable.ic_space_check_check
        "code" -> R.drawable.ic_space_code
        "coffee" -> R.drawable.ic_space_coffee
        "compass" -> R.drawable.ic_space_compass
        "cpu" -> R.drawable.ic_space_cpu
        "database" -> R.drawable.ic_space_database
        "earth" -> R.drawable.ic_space_earth
        "feather" -> R.drawable.ic_space_feather
        "file-text" -> R.drawable.ic_space_file_text
        "flame" -> R.drawable.ic_space_flame
        "flask-conical" -> R.drawable.ic_space_flask_conical
        "flower-2" -> R.drawable.ic_space_flower_2
        "folder" -> R.drawable.ic_space_folder
        "gem" -> R.drawable.ic_space_gem
        "globe" -> R.drawable.ic_space_globe
        "graduation-cap" -> R.drawable.ic_space_graduation_cap
        "hash" -> R.drawable.ic_space_hash
        "heart" -> R.drawable.ic_space_heart
        "house", "home" -> R.drawable.ic_space_house
        "inbox" -> R.drawable.ic_space_inbox
        "key" -> R.drawable.ic_space_key
        "layers" -> R.drawable.ic_space_layers
        "leaf" -> R.drawable.ic_space_leaf
        "lightbulb" -> R.drawable.ic_space_lightbulb
        "lock" -> R.drawable.ic_space_lock
        "map-pin" -> R.drawable.ic_space_map_pin
        "mountain" -> R.drawable.ic_space_mountain
        "music" -> R.drawable.ic_space_music
        "notebook-pen" -> R.drawable.ic_space_notebook_pen
        "palette" -> R.drawable.ic_space_palette
        "pencil" -> R.drawable.ic_space_pencil
        "plane" -> R.drawable.ic_space_plane
        "rocket" -> R.drawable.ic_space_rocket
        "shield" -> R.drawable.ic_space_shield
        "sparkles" -> R.drawable.ic_space_sparkles
        "sprout" -> R.drawable.ic_space_sprout
        "star" -> R.drawable.ic_space_star
        "sun" -> R.drawable.ic_space_sun
        "tag" -> R.drawable.ic_space_tag
        "target" -> R.drawable.ic_space_target
        "tent" -> R.drawable.ic_space_tent
        "terminal" -> R.drawable.ic_space_terminal
        "trophy" -> R.drawable.ic_space_trophy
        "users" -> R.drawable.ic_space_users
        "utensils" -> R.drawable.ic_space_utensils
        "wrench" -> R.drawable.ic_space_wrench
        "zap" -> R.drawable.ic_space_zap
        else -> if (LUCIDE_NAME_REGEX.matches(normalized)) R.drawable.ic_space_folder else null
    }
}

internal fun isLucideSpaceIcon(rawIcon: String): Boolean =
    LUCIDE_NAME_REGEX.matches(rawIcon.trim().removePrefix("lucide:").lowercase())

@Composable
internal fun SpaceGlyph(
    icon: String,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    tint: Color = LocalContentColor.current,
) {
    val res = spaceIconResource(icon)
    if (res != null) {
        Icon(
            painter = painterResource(res),
            contentDescription = null,
            tint = tint,
            modifier = modifier.size(size),
        )
    } else {
        val fontSize = with(LocalDensity.current) { (size * 0.85f).toSp() }
        Text(
            text = icon.trim(),
            fontSize = fontSize,
            lineHeight = fontSize,
            modifier = modifier,
        )
    }
}
