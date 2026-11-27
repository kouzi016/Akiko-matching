package koji.akiko_matching.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import koji.akiko_matching.data.AppStore
import koji.akiko_matching.data.ProfileImageStore
import koji.akiko_matching.model.ChatFilter
import koji.akiko_matching.model.EventGenre
import koji.akiko_matching.model.Faculty
import koji.akiko_matching.model.FreePeriod
import koji.akiko_matching.model.MatchEvent
import koji.akiko_matching.model.Weekday
import koji.akiko_matching.ui.theme.IOSFont
import koji.akiko_matching.ui.theme.LocalPalette
import koji.akiko_matching.ui.theme.Neu
import koji.akiko_matching.ui.theme.iosShadow
import koji.akiko_matching.ui.theme.neumorphicConcave

// MARK: - アバター

/** 任意ユーザーのアバター（画像ファイル or イニシャル） */
@Composable
fun UserAvatarView(imageFilename: String?, name: String, size: Dp = 48.dp, imageBytes: ByteArray? = null) {
    val p = LocalPalette.current
    val bitmap = remember(imageFilename, imageBytes) {
        when {
            imageBytes != null -> android.graphics.BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
            imageFilename != null -> ProfileImageStore.load(imageFilename)
            else -> null
        }
    }
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(size)
                .iosShadow(p.highlight, size * 0.06f, -size * 0.04f, -size * 0.04f, CircleShape)
                .iosShadow(p.shadow, size * 0.06f, size * 0.04f, size * 0.04f, CircleShape)
                .background(p.base, CircleShape)
        )
        if (bitmap != null) {
            Image(
                bitmap.asImageBitmap(), null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size).clip(CircleShape)
            )
        } else {
            val trimmed = name.trim()
            val initial = if (trimmed.isEmpty()) "?" else trimmed.take(1).uppercase()
            androidx.compose.material3.Text(
                initial,
                color = Neu.accent,
                fontSize = (size.value * 0.38f).sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun <T> remember(key1: Any?, key2: Any?, calc: () -> T): T =
    androidx.compose.runtime.remember(key1, key2) { calc() }

/** 自分のアバター */
@Composable
fun ProfileAvatarView(size: Dp = 56.dp, nickname: String? = null, imageFilename: String? = null) {
    UserAvatarView(
        imageFilename = imageFilename ?: AppStore.profile.profileImageFilename,
        name = nickname ?: AppStore.profile.nickname,
        size = size
    )
}

/** 募集イベントの投稿者アバター */
@Composable
fun EventHostAvatarView(event: MatchEvent, size: Dp = 48.dp) {
    UserAvatarView(event.hostProfileImageFilename, event.hostName, size)
}

// MARK: - 空きコマ登録グリッド（行=時限、列=曜日）

@Composable
fun TimetableGrid(
    freePeriods: Set<FreePeriod>,
    isReadOnly: Boolean = false,
    onToggle: ((Weekday, Int) -> Unit)? = null
) {
    val p = LocalPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Spacer(Modifier.size(40.dp, 32.dp))
            Weekday.entries.forEach { weekday ->
                Box(Modifier.weight(1f).height(32.dp), contentAlignment = Alignment.Center) {
                    T(weekday.shortName, IOSFont.CAPTION, p.textSecondary, weight = FontWeight.Bold)
                }
            }
        }
        (1..5).forEach { period ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(40.dp, 48.dp), contentAlignment = Alignment.Center) {
                    T("${period}限", IOSFont.CAPTION, p.textSecondary, weight = FontWeight.Bold)
                }
                Weekday.entries.forEach { weekday ->
                    val isOn = freePeriods.contains(FreePeriod(weekday, period))
                    val shape = RoundedCornerShape(10.dp)
                    Box(
                        Modifier
                            .weight(1f)
                            .height(48.dp)
                            .background(if (isOn) Neu.freeSlot.copy(alpha = 0.10f) else p.surface, shape)
                            .border(
                                if (isOn) 1.5.dp else 1.dp,
                                if (isOn) Neu.freeSlot.copy(alpha = 0.55f) else p.baseDark,
                                shape
                            )
                            .iosClickable(!isReadOnly, pressedAlpha = 0.7f) { onToggle?.invoke(weekday, period) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isOn) SFIcon("checkmark", 12f, Neu.freeSlot)
                    }
                }
            }
        }
    }
}

// MARK: - 学部ピッカー

@Composable
fun FacultyPicker(selection: Faculty?, onSelect: (Faculty?) -> Unit) {
    val p = LocalPalette.current
    val items = listOf(MenuItem("未選択") { onSelect(null) }) +
        Faculty.entries.map { f -> MenuItem(f.rawValue) { onSelect(f) } }
    IOSMenu(items, Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .neumorphicConcave(12.dp)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            T(selection?.rawValue ?: "学部を選択", IOSFont.BODY, if (selection == null) p.textSecondary else p.textPrimary, modifier = Modifier.weight(1f))
            SFIcon("chevron.down", 12f, p.textSecondary)
        }
    }
}

// MARK: - ジャンルフィルター

@Composable
fun GenreFilterBar(selectedGenre: EventGenre?, onSelect: (EventGenre?) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FilterChip("すべて", null, selectedGenre == null) { onSelect(null) }
        EventGenre.entries.forEach { genre ->
            FilterChip(genre.rawValue, genre.icon, selectedGenre == genre) {
                onSelect(if (selectedGenre == genre) null else genre)
            }
        }
    }
}

@Composable
private fun FilterChip(title: String, systemImage: String?, isSelected: Boolean, action: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(50)
    val fg = if (isSelected) Color.White else p.textPrimary
    Row(
        Modifier
            .then(
                if (isSelected) Modifier.background(Neu.accent, shape)
                else Modifier.background(p.surface, shape).border(1.dp, p.baseDark, shape)
            )
            .clip(shape)
            .iosClickable(onClick = action)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (systemImage != null) SFIcon(systemImage, 12f, fg)
        T(title, IOSFont.SUBHEADLINE, fg, weight = FontWeight.Medium)
    }
}

// MARK: - チャットフィルター

@Composable
fun ChatFilterBar(selected: ChatFilter, onSelect: (ChatFilter) -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ChatFilter.entries.forEach { filter ->
            val isSelected = selected == filter
            val shape = RoundedCornerShape(12.dp)
            Box(
                Modifier
                    .weight(1f)
                    .then(
                        if (isSelected) Modifier.background(Neu.chat, shape)
                        else Modifier.background(p.surface, shape).border(1.dp, p.baseDark, shape)
                    )
                    .iosClickable { onSelect(filter) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                T(filter.rawValue, IOSFont.SUBHEADLINE, if (isSelected) Color.White else p.textPrimary, weight = FontWeight.Medium)
            }
        }
    }
}

// MARK: - 地図アプリで開く（iOS の MKMapItem.openInMaps 相当）

fun openInMaps(context: Context, lat: Double, lon: Double, name: String?) {
    val label = Uri.encode(name ?: "")
    val uri = Uri.parse("geo:$lat,$lon?q=$lat,$lon($label)")
    val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        // 地図アプリが無い場合はブラウザで OpenStreetMap を開く
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.openstreetmap.org/?mlat=$lat&mlon=$lon#map=18/$lat/$lon"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

@Composable
fun HSpacer(w: Dp) = Spacer(Modifier.width(w))

@Composable
fun VSpacer(h: Dp) = Spacer(Modifier.height(h))
