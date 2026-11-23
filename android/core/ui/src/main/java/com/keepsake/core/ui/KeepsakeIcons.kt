package com.keepsake.core.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * The single icon source. Keepsake uses Material Icons with outlined glyphs for
 * rest and filled glyphs for selected navigation destinations. No other icon
 * families are mixed in.
 */
object KeepsakeIcons {
    val Home = Icons.Outlined.Home
    val HomeSelected = Icons.Filled.Home
    val Library = Icons.AutoMirrored.Outlined.MenuBook
    val LibrarySelected = Icons.AutoMirrored.Filled.MenuBook
    val Search = Icons.Outlined.Search
    val SearchSelected = Icons.Filled.Search
    val Timeline = Icons.Outlined.Timeline
    val TimelineSelected = Icons.Filled.Timeline
    val Assistant = Icons.Outlined.ChatBubbleOutline
    val AssistantSelected = Icons.Filled.ChatBubble
    val Document = Icons.Outlined.Description
    val DocumentSelected = Icons.Filled.Description
    val Settings = Icons.Outlined.Settings
    val SettingsSelected = Icons.Filled.Settings
    val Camera = Icons.Outlined.PhotoCamera
    val CameraSelected = Icons.Filled.PhotoCamera
    val Close = Icons.Filled.Close
    val Dropdown = Icons.Filled.ArrowDropDown
    val Grid = Icons.Outlined.GridView
    val List = Icons.AutoMirrored.Outlined.ViewList
    val Filter = Icons.Outlined.FilterList
    val Sort = Icons.Outlined.Sort
    val Add = Icons.Filled.Add
    val Check = Icons.Filled.Check
    val Edit = Icons.Outlined.Edit
    val Previous = Icons.Filled.ChevronLeft
    val Next = Icons.Filled.ChevronRight
    val Alarm = Icons.Outlined.Alarm
    val Notifications = Icons.Outlined.Notifications
    val Calendar = Icons.Outlined.CalendarMonth
}
