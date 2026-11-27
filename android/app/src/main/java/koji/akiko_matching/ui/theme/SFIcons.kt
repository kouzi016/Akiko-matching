package koji.akiko_matching.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.AccessTimeFilled
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalLibrary
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GroupOff
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.SmsFailed
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * SF Symbols は Apple のライセンス上 Android では使えないため、
 * 形の近い Material Symbols（Apache 2.0）に対応付ける。
 */
object SFIcons {
    fun of(name: String): ImageVector = when (name) {
        "arrow.clockwise" -> Icons.Filled.Refresh
        "arrow.right" -> Icons.AutoMirrored.Filled.ArrowForward
        "bag.fill" -> Icons.Filled.ShoppingBag
        "bell.fill" -> Icons.Filled.Notifications
        "bell.slash.fill" -> Icons.Filled.NotificationsOff
        "bolt.fill" -> Icons.Filled.Bolt
        "book.fill" -> Icons.AutoMirrored.Filled.MenuBook
        "books.vertical.fill" -> Icons.Filled.LocalLibrary
        "brain.head.profile" -> Icons.Filled.Psychology
        "bubble.left.and.bubble.right" -> Icons.Outlined.Forum
        "bubble.left.and.bubble.right.fill" -> Icons.Filled.Forum
        "building.2.fill" -> Icons.Filled.Apartment
        "building.columns.fill" -> Icons.Filled.AccountBalance
        "calendar" -> Icons.Filled.CalendarToday
        "calendar.badge.clock" -> Icons.Filled.EventAvailable
        "calendar.badge.exclamationmark" -> Icons.Filled.EventBusy
        "calendar.badge.plus" -> Icons.Filled.EditCalendar
        "checkmark" -> Icons.Filled.Check
        "checkmark.circle" -> Icons.Outlined.CheckCircle
        "checkmark.circle.fill" -> Icons.Filled.CheckCircle
        "chevron.down" -> Icons.Filled.KeyboardArrowDown
        "chevron.right" -> Icons.Filled.ChevronRight
        "circle" -> Icons.Outlined.RadioButtonUnchecked
        "clock.badge.checkmark" -> Icons.Filled.AccessTimeFilled
        "clock.fill" -> Icons.Filled.Schedule
        "cup.and.saucer.fill" -> Icons.Filled.LocalCafe
        "ellipsis" -> Icons.Filled.MoreHoriz
        "ellipsis.circle" -> Icons.Outlined.MoreHoriz
        "envelope.badge.fill" -> Icons.Filled.MarkEmailUnread
        "exclamationmark.bubble" -> Icons.Filled.SmsFailed
        "exclamationmark.triangle" -> Icons.Outlined.Warning
        "exclamationmark.triangle.fill" -> Icons.Filled.Warning
        "figure.run" -> Icons.Filled.DirectionsRun
        "flag.fill" -> Icons.Filled.Flag
        "fork.knife" -> Icons.Filled.Restaurant
        "gamecontroller.fill" -> Icons.Filled.SportsEsports
        "gearshape" -> Icons.Outlined.Settings
        "gearshape.fill" -> Icons.Filled.Settings
        "globe" -> Icons.Filled.Language
        "graduationcap.fill" -> Icons.Filled.School
        "hand.raised.fill" -> Icons.Filled.Block
        "heart.fill" -> Icons.Filled.Favorite
        "house.fill" -> Icons.Filled.Home
        "info.circle" -> Icons.Outlined.Info
        "info.circle.fill" -> Icons.Filled.Info
        "iphone" -> Icons.Filled.PhoneIphone
        "leaf.fill" -> Icons.Filled.Park
        "line.3.horizontal.decrease.circle.fill" -> Icons.Filled.FilterList
        "list.bullet" -> Icons.AutoMirrored.Filled.FormatListBulleted
        "location.fill" -> Icons.Filled.Navigation
        "magnifyingglass" -> Icons.Filled.Search
        "magnifyingglass.circle.fill" -> Icons.Filled.Search
        "map.fill" -> Icons.Filled.Map
        "mappin.and.ellipse" -> Icons.Filled.Place
        "music.mic" -> Icons.Filled.Mic
        "paperplane" -> Icons.AutoMirrored.Outlined.Send
        "paperplane.fill" -> Icons.AutoMirrored.Filled.Send
        "pencil" -> Icons.Filled.Edit
        "person.2.fill" -> Icons.Filled.People
        "person.2.slash" -> Icons.Filled.GroupOff
        "person.3.fill" -> Icons.Filled.Groups
        "person.circle.fill" -> Icons.Filled.AccountCircle
        "person.crop.circle" -> Icons.Outlined.AccountCircle
        "person.crop.circle.badge.xmark" -> Icons.Filled.PersonRemove
        "person.crop.circle.fill" -> Icons.Filled.AccountCircle
        "phone.fill" -> Icons.Filled.Phone
        "photo.on.rectangle.angled" -> Icons.Filled.PhotoLibrary
        "pin.fill" -> Icons.Filled.PushPin
        "pin.slash.fill" -> Icons.Outlined.PushPin
        "plus" -> Icons.Filled.Add
        "plus.circle.fill" -> Icons.Filled.AddCircle
        "rectangle.portrait.and.arrow.right" -> Icons.AutoMirrored.Filled.ExitToApp
        "sparkles" -> Icons.Filled.AutoAwesome
        "sportscourt.fill" -> Icons.Filled.Stadium
        "square.and.arrow.down" -> Icons.Filled.Download
        "square.and.pencil" -> Icons.Filled.EditNote
        "text.quote" -> Icons.Filled.FormatQuote
        "trash" -> Icons.Outlined.Delete
        "trash.fill" -> Icons.Filled.Delete
        "xmark.circle.fill" -> Icons.Filled.Cancel
        "chat" -> Icons.AutoMirrored.Outlined.Chat
        "soccer" -> Icons.Filled.SportsSoccer
        else -> Icons.Filled.Info
    }
}
