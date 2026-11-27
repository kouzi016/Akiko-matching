package koji.akiko_matching.ui.screens

import android.location.Location
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import koji.akiko_matching.data.AppStore
import koji.akiko_matching.data.FirestoreManager
import koji.akiko_matching.model.Campus
import koji.akiko_matching.model.DateUtil
import koji.akiko_matching.model.EventGenre
import koji.akiko_matching.model.MatchEvent
import koji.akiko_matching.model.Weekday
import koji.akiko_matching.ui.components.AlertButton
import koji.akiko_matching.ui.components.BarButton
import koji.akiko_matching.ui.components.IOSAlert
import koji.akiko_matching.ui.components.IOSCompactDatePicker
import koji.akiko_matching.ui.components.IOSScreen
import koji.akiko_matching.ui.components.IOSSheet
import koji.akiko_matching.ui.components.IOSStepper
import koji.akiko_matching.ui.components.IOSSwitch
import koji.akiko_matching.ui.components.IconLabel
import koji.akiko_matching.ui.components.LocalSheetDismiss
import koji.akiko_matching.ui.components.NavStack
import koji.akiko_matching.ui.components.NeumorphicButton
import koji.akiko_matching.ui.components.NeumorphicSectionHeader
import koji.akiko_matching.ui.components.NeumorphicTextField
import koji.akiko_matching.ui.components.SFIcon
import koji.akiko_matching.ui.components.T
import koji.akiko_matching.ui.components.iosClickable
import koji.akiko_matching.ui.theme.IOSFont
import koji.akiko_matching.ui.theme.LocalPalette
import koji.akiko_matching.ui.theme.Neu
import koji.akiko_matching.ui.theme.neumorphicConcave
import koji.akiko_matching.ui.theme.neumorphicConvex
import java.util.Date
import kotlin.math.abs

@Composable
fun CreateEventView(
    editEvent: MatchEvent? = null,
    initialLocationName: String? = null,
    initialLatitude: Double? = null,
    initialLongitude: Double? = null
) {
    val p = LocalPalette.current
    val dismiss = LocalSheetDismiss.current

    var isToday by remember { mutableStateOf(true) }
    var selectedDate by remember { mutableStateOf(Date()) }
    var selectedWeekday by remember { mutableStateOf(Weekday.from() ?: Weekday.MONDAY) }
    var selectedPeriods by remember { mutableStateOf(setOf<Int>()) }
    var selectedGenres by remember { mutableStateOf(setOf<EventGenre>()) }
    var descriptionText by remember { mutableStateOf("") }
    var maxParticipants by remember { mutableStateOf(2) }
    var isGuerrilla by remember { mutableStateOf(false) }
    var didPost by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // 場所
    var locationName by remember { mutableStateOf<String?>(null) }
    var latitude by remember { mutableStateOf<Double?>(null) }
    var longitude by remember { mutableStateOf<Double?>(null) }
    var eventCampus by remember { mutableStateOf(Campus.HIGASHI_HIROSHIMA) }
    var eventCampuses by remember { mutableStateOf(setOf(Campus.HIGASHI_HIROSHIMA)) }
    var showingPlaceSearch by remember { mutableStateOf(false) }

    fun syncPeriodToFreeSlot(weekday: Weekday) {
        val free = AppStore.freePeriods(weekday)
        if (selectedPeriods.intersect(free.toSet()).isNotEmpty()) return
        selectedPeriods = free.firstOrNull()?.let { setOf(it) } ?: emptySet()
    }

    fun updateWeekdayFromDate() {
        Weekday.from(selectedDate)?.let {
            selectedWeekday = it
            syncPeriodToFreeSlot(it)
        }
    }

    val primaryEventCampus = when {
        eventCampuses.contains(Campus.HIGASHI_HIROSHIMA) -> Campus.HIGASHI_HIROSHIMA
        eventCampuses.contains(Campus.KASUMI) -> Campus.KASUMI
        else -> Campus.HIGASHI_SENDA
    }
    val sortedEventCampuses = eventCampuses.sortedBy { it.ordinal }

    fun toggleEventCampus(campus: Campus) {
        if (campus == Campus.HIGASHI_HIROSHIMA) {
            eventCampuses = setOf(Campus.HIGASHI_HIROSHIMA)
            eventCampus = Campus.HIGASHI_HIROSHIMA
            return
        }
        var set = eventCampuses - Campus.HIGASHI_HIROSHIMA
        set = if (set.contains(campus)) set - campus else set + campus
        if (set.isEmpty()) set = setOf(campus)
        eventCampuses = set
        eventCampus = when {
            set.contains(Campus.KASUMI) -> Campus.KASUMI
            else -> Campus.HIGASHI_SENDA
        }
    }

    fun normalizeEventCampuses() {
        if (eventCampuses.isEmpty()) eventCampuses = setOf(eventCampus)
        if (eventCampuses.contains(Campus.HIGASHI_HIROSHIMA)) eventCampuses = setOf(Campus.HIGASHI_HIROSHIMA)
        if (!eventCampuses.contains(eventCampus)) eventCampus = eventCampuses.firstOrNull() ?: Campus.HIGASHI_HIROSHIMA
    }

    LaunchedEffect(Unit) {
        if (editEvent != null) {
            isGuerrilla = editEvent.isGuerrilla
            editEvent.eventDate?.let {
                isToday = DateUtil.isToday(it)
                selectedDate = it
            }
            selectedWeekday = editEvent.weekday
            selectedPeriods = (editEvent.periods.ifEmpty { listOf(editEvent.period) }).toSet()
            selectedGenres = editEvent.genres.toSet()
            descriptionText = editEvent.description
            maxParticipants = editEvent.maxParticipants
            locationName = editEvent.locationName
            latitude = editEvent.latitude
            longitude = editEvent.longitude
            eventCampus = editEvent.campus
            eventCampuses = (editEvent.campuses ?: listOf(editEvent.campus)).toSet()
        } else {
            eventCampus = AppStore.profile.campus ?: Campus.HIGASHI_HIROSHIMA
            eventCampuses = setOf(eventCampus)
            if (initialLocationName != null) {
                locationName = initialLocationName
                latitude = initialLatitude
                longitude = initialLongitude
                if (initialLatitude != null && initialLongitude != null) {
                    eventCampus = nearestCampus(initialLatitude, initialLongitude)
                    eventCampuses = setOf(eventCampus)
                }
            }
            Weekday.from()?.let { selectedWeekday = it }
            syncPeriodToFreeSlot(selectedWeekday)
        }
    }

    val canPost = (isGuerrilla || selectedPeriods.isNotEmpty()) && selectedGenres.isNotEmpty() && descriptionText.isNotBlank()
    val submitButtonTitle = when {
        isSubmitting -> if (editEvent != null) "更新中..." else "投稿中..."
        else -> if (editEvent != null) "更新する" else "投稿する"
    }

    fun postEvent() {
        if (isSubmitting) return
        if (!isGuerrilla && DateUtil.startOfDay(selectedDate) < DateUtil.startOfDay(Date())) {
            errorMessage = "今日以降の日付を選択してください。"
            return
        }
        normalizeEventCampuses()
        isSubmitting = true
        errorMessage = null

        if (editEvent != null) {
            val sortedPeriods = selectedPeriods.sorted()
            val eventDate = if (isGuerrilla) Date() else selectedDate
            val updated = editEvent.copy(
                isGuerrilla = isGuerrilla,
                eventDate = eventDate,
                weekday = selectedWeekday,
                period = if (isGuerrilla) 1 else (sortedPeriods.firstOrNull() ?: 1),
                periods = if (isGuerrilla) emptyList() else sortedPeriods,
                genres = selectedGenres.toList(),
                description = descriptionText.trim(),
                maxParticipants = maxParticipants,
                currentParticipants = minOf(editEvent.currentParticipants, maxParticipants),
                expireAt = if (isGuerrilla) Date(System.currentTimeMillis() + 3_600_000) else DateUtil.endOfDay(eventDate),
                locationName = locationName,
                latitude = latitude,
                longitude = longitude,
                campus = primaryEventCampus,
                campuses = sortedEventCampuses,
                hostCampus = AppStore.profile.campus
            )
            FirestoreManager.updateEvent(updated) { error ->
                isSubmitting = false
                if (error != null) {
                    errorMessage = error.localizedMessage
                    return@updateEvent
                }
                didPost = true
            }
        } else {
            AppStore.postEvent(
                eventDate = if (isGuerrilla) Date() else selectedDate,
                weekday = selectedWeekday,
                periods = if (isGuerrilla) emptyList() else selectedPeriods.sorted(),
                genres = selectedGenres.toList(),
                description = descriptionText.trim(),
                maxParticipants = maxParticipants,
                isGuerrilla = isGuerrilla,
                eventCampus = primaryEventCampus,
                eventCampuses = sortedEventCampuses,
                locationName = locationName,
                latitude = latitude,
                longitude = longitude
            ) { error ->
                isSubmitting = false
                if (error != null) {
                    errorMessage = error.localizedMessage
                    return@postEvent
                }
                didPost = true
            }
        }
    }

    NavStack {
        IOSScreen(
            if (editEvent != null) "募集を編集" else "募集を投稿",
            leading = { BarButton("キャンセル", Neu.accent) { dismiss() } }
        ) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // MARK: いつ空いてる？
                Column(
                    Modifier.fillMaxWidth().neumorphicConvex(20.dp, 0.dp).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NeumorphicSectionHeader("いつ空いてる？", modifier = Modifier.weight(1f))
                        T("ゲリラ投稿", IOSFont.SUBHEADLINE, p.textPrimary, weight = FontWeight.SemiBold)
                        Box(Modifier.padding(start = 8.dp)) { IOSSwitch(isGuerrilla, { isGuerrilla = it }) }
                    }

                    if (isGuerrilla) {
                        T("今から1時間だけ表示されます。", IOSFont.CAPTION, Neu.warning, modifier = Modifier.padding(bottom = 4.dp))
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            T("日付", IOSFont.CAPTION, p.textSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DayButton("今日", isToday, Modifier.weight(1f)) {
                                    isToday = true
                                    selectedDate = Date()
                                    updateWeekdayFromDate()
                                }
                                DayButton("日付を指定", !isToday, Modifier.weight(1f)) { isToday = false }
                            }
                            if (!isToday) {
                                IOSCompactDatePicker("日付を選択", selectedDate, Date()) {
                                    selectedDate = it
                                    updateWeekdayFromDate()
                                }
                            }
                            T("曜日: ${selectedWeekday.fullName}", IOSFont.CAPTION, Neu.accent)
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            T("時限", IOSFont.CAPTION, p.textSecondary)
                            PeriodPickerRow(
                                selectedPeriods = selectedPeriods,
                                onChange = { selectedPeriods = it },
                                isFreePeriod = { AppStore.isFree(selectedWeekday, it) }
                            )
                            if (AppStore.freePeriods(selectedWeekday).isEmpty()) {
                                T("この曜日の空きコマは未登録（マイページで設定）", IOSFont.CAPTION, p.textSecondary)
                            } else {
                                IconLabel("緑色 = 登録済みの空きコマ", "checkmark.circle.fill", IOSFont.CAPTION, Neu.freeSlot)
                            }
                        }
                    }
                }

                // MARK: 何をする？
                Column(
                    Modifier.fillMaxWidth().neumorphicConvex(20.dp, 0.dp).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeumorphicSectionHeader("何をする？", "募集の内容を自分の言葉で書きます")
                    NeumorphicTextField("例：〇〇カフェに一緒に行ける人", descriptionText, { descriptionText = it }, vertical = true, lineLimit = 3..6)
                }

                // MARK: 場所
                Column(
                    Modifier.fillMaxWidth().neumorphicConvex(20.dp, 0.dp).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NeumorphicSectionHeader("場所", "任意", Modifier.weight(1f))
                        if (locationName != null) {
                            Box(Modifier.iosClickable {
                                locationName = null
                                latitude = null
                                longitude = null
                                eventCampus = AppStore.profile.campus ?: Campus.HIGASHI_HIROSHIMA
                                eventCampuses = setOf(eventCampus)
                            }) { SFIcon("xmark.circle.fill", 17f, p.secondaryLabel) }
                        }
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .neumorphicConcave(16.dp, isActive = false)
                            .iosClickable { showingPlaceSearch = true }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SFIcon("mappin.and.ellipse", 17f, Neu.accent)
                        T(locationName ?: "場所を追加する...", IOSFont.BODY, if (locationName != null) p.textPrimary else p.textSecondary, modifier = Modifier.weight(1f))
                        SFIcon("chevron.right", 17f, p.textSecondary)
                    }
                }

                // MARK: 開催キャンパス
                Column(
                    Modifier.fillMaxWidth().neumorphicConvex(20.dp, 0.dp).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    NeumorphicSectionHeader("開催キャンパス", "場所を追加すると自動で推定されます")
                    val myCampus = AppStore.profile.campus
                    val ordered = if (myCampus == null) Campus.entries else listOf(myCampus) + Campus.entries.filter { it != myCampus }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ordered.forEach { campus ->
                            val isSelected = eventCampuses.contains(campus)
                            Box(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) Neu.accent else p.base)
                                    .iosClickable { toggleEventCampus(campus) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                T(campus.shortName, IOSFont.CAPTION, if (isSelected) Color.White else p.textPrimary, weight = FontWeight.SemiBold)
                            }
                        }
                    }
                    T("この募集は${sortedEventCampuses.joinToString("・") { it.rawValue }}の募集として表示されます。", IOSFont.CAPTION, p.textSecondary)
                }

                // MARK: ジャンル
                Column(
                    Modifier.fillMaxWidth().neumorphicConvex(20.dp, 0.dp).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    NeumorphicSectionHeader("ジャンル", "複数選択できます")
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        EventGenre.entries.forEach { genre ->
                            val isOn = selectedGenres.contains(genre)
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .neumorphicConcave(12.dp, isActive = isOn)
                                    .iosClickable { selectedGenres = if (isOn) selectedGenres - genre else selectedGenres + genre }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconLabel(genre.rawValue, genre.icon, IOSFont.BODY, p.textPrimary, modifier = Modifier.weight(1f))
                                SFIcon(if (isOn) "checkmark.circle.fill" else "circle", 17f, if (isOn) Neu.accent else p.textSecondary)
                            }
                        }
                    }
                }

                // MARK: 人数
                Column(
                    Modifier.fillMaxWidth().neumorphicConvex(20.dp, 0.dp).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    NeumorphicSectionHeader("人数", "自分を含めた最大人数")
                    Box(Modifier.padding(horizontal = 8.dp)) {
                        IOSStepper(maxParticipants, 2..10, { maxParticipants = it }) {
                            T("最大 $maxParticipants 人", IOSFont.BODY, p.textPrimary, weight = FontWeight.Medium)
                        }
                    }
                }

                NeumorphicButton(submitButtonTitle, systemImage = "paperplane.fill", isDisabled = !canPost || isSubmitting) { postEvent() }
            }
        }
    }

    val postedMessage = if (isGuerrilla) {
        "ゲリラ募集（今から1時間）を公開しました！"
    } else {
        "${selectedWeekday.fullName} ${selectedPeriods.sorted().joinToString("・") { "${it}限" }}の募集を公開しました。"
    }
    IOSAlert(didPost, "投稿しました", postedMessage, listOf(AlertButton("OK") {
        descriptionText = ""
        selectedGenres = emptySet()
        dismiss()
    })) { didPost = false }
    IOSAlert(errorMessage != null, "保存できませんでした", errorMessage ?: "時間をおいてもう一度お試しください。") { errorMessage = null }

    IOSSheet(showingPlaceSearch, { showingPlaceSearch = false }) {
        PlaceSearchView(onSelect = { name, lat, lon ->
            locationName = name
            latitude = lat
            longitude = lon
            eventCampus = nearestCampus(lat, lon)
            eventCampuses = setOf(eventCampus)
        })
    }
}

@Composable
private fun DayButton(title: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Neu.accent else p.base)
            .iosClickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        T(title, IOSFont.SUBHEADLINE, if (selected) Color.White else p.textPrimary, weight = FontWeight.Bold)
    }
}

// MARK: - 時限選択（連続する最大2コマ）

@Composable
private fun PeriodPickerRow(selectedPeriods: Set<Int>, onChange: (Set<Int>) -> Unit, isFreePeriod: (Int) -> Boolean) {
    val p = LocalPalette.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        (1..5).forEach { period ->
            val isFree = isFreePeriod(period)
            val isSelected = selectedPeriods.contains(period)
            val shape = RoundedCornerShape(10.dp)
            Box(
                Modifier
                    .weight(1f)
                    .clip(shape)
                    .then(
                        when {
                            isSelected -> Modifier.background(if (isFree) Neu.freeSlot else Neu.accent, shape)
                            isFree -> Modifier.background(Neu.freeSlot.copy(alpha = 0.08f), shape).border(1.5.dp, Neu.freeSlot.copy(alpha = 0.6f), shape)
                            else -> Modifier.background(p.surface, shape).border(1.dp, p.baseDark, shape)
                        }
                    )
                    .iosClickable {
                        val new = when {
                            isSelected -> selectedPeriods - period
                            selectedPeriods.isEmpty() -> setOf(period)
                            selectedPeriods.size == 1 -> {
                                val current = selectedPeriods.first()
                                // 連続していない場合は、新しく選んだ1コマのみにする
                                if (abs(current - period) == 1) selectedPeriods + period else setOf(period)
                            }
                            // 既に2コマ選択されている場合は、新しく選んだ1コマのみにする
                            else -> setOf(period)
                        }
                        onChange(new)
                    }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                T(
                    "${period}限", IOSFont.SUBHEADLINE,
                    when {
                        isSelected -> Color.White
                        isFree -> Neu.freeSlot
                        else -> p.textPrimary
                    },
                    weight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

fun nearestCampus(latitude: Double, longitude: Double): Campus = Campus.entries.minBy { campus ->
    val result = FloatArray(1)
    Location.distanceBetween(latitude, longitude, campus.centerLat, campus.centerLon, result)
    result[0]
}
