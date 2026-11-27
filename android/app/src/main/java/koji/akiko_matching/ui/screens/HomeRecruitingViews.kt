package koji.akiko_matching.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import koji.akiko_matching.model.Campus
import koji.akiko_matching.model.EventAvailabilityFilter
import koji.akiko_matching.model.EventCampusFilter
import koji.akiko_matching.model.EventDateFilter
import koji.akiko_matching.model.EventGenre
import koji.akiko_matching.model.Weekday
import koji.akiko_matching.ui.components.BoldBarButton
import koji.akiko_matching.ui.components.IOSCompactDatePicker
import koji.akiko_matching.ui.components.IOSScreen
import koji.akiko_matching.ui.components.IOSSheet
import koji.akiko_matching.ui.components.IconLabel
import koji.akiko_matching.ui.components.LocalSheetDismiss
import koji.akiko_matching.ui.components.NavStack
import koji.akiko_matching.ui.components.SFIcon
import koji.akiko_matching.ui.components.SheetDetent
import koji.akiko_matching.ui.components.T
import koji.akiko_matching.ui.components.iosClickable
import koji.akiko_matching.ui.theme.IOSFont
import koji.akiko_matching.ui.theme.LocalPalette
import koji.akiko_matching.ui.theme.Neu
import koji.akiko_matching.ui.theme.neumorphicConvex
import java.util.Date

// MARK: - ホーム

@Composable
fun HomeView() {
    NavStack {
        var genreFilter by remember { mutableStateOf<EventGenre?>(null) }
        val events = AppStore.eventsMatchingTodayFreeSlots(genreFilter)
        IOSScreen("今日") {
            EventFeedView(
                events = events,
                genreFilter = genreFilter,
                onGenreFilterChange = { genreFilter = it },
                banner = { HomeBanner() },
                scrollToTopTrigger = AppStore.homeScrollToTopTrigger
            )
        }
    }
}

@Composable
private fun HomeBanner() {
    val today = Weekday.from()
    if (today != null) {
        val periods = AppStore.freePeriods(today)
        if (periods.isEmpty()) {
            BannerText("calendar.badge.plus", "${today.fullName}の空きコマ", "未登録")
        } else {
            BannerText("clock.badge.checkmark", "${today.fullName}の空きコマ", periods.joinToString("・") { "${it}限" })
        }
    } else {
        BannerText("calendar.badge.exclamationmark", "週末", "平日の空きコマを登録しておきましょう")
    }
}

@Composable
private fun BannerText(icon: String, title: String, message: String) {
    val p = LocalPalette.current
    Row(
        Modifier
            .padding(horizontal = 20.dp)
            .padding(bottom = 8.dp)
            .fillMaxWidth()
            .neumorphicConvex(14.dp, 0.dp)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.size(36.dp).background(Neu.freeSlot.copy(alpha = 0.10f), CircleShape),
            contentAlignment = Alignment.Center
        ) { SFIcon(icon, 16f, Neu.freeSlot) }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            T(title, IOSFont.CAPTION, p.textSecondary, weight = FontWeight.SemiBold)
            T(message, IOSFont.HEADLINE, p.textPrimary)
        }
    }
}

// MARK: - 探す

@Composable
fun RecruitingView() {
    NavStack {
        val p = LocalPalette.current
        var genreFilter by remember { mutableStateOf<EventGenre?>(null) }
        var dateFilter by remember { mutableStateOf<EventDateFilter>(EventDateFilter.All) }
        var selectedDate by remember { mutableStateOf(Date()) }
        var availabilityFilter by remember { mutableStateOf(EventAvailabilityFilter.ALL) }
        var campusFilter by remember { mutableStateOf<EventCampusFilter>(EventCampusFilter.MyCampus) }
        var didApplyDefaultCampusFilter by remember { mutableStateOf(false) }
        var showFilterSheet by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            if (!didApplyDefaultCampusFilter) {
                didApplyDefaultCampusFilter = true
                campusFilter = AppStore.profile.campus?.let { EventCampusFilter.ForCampus(it) } ?: EventCampusFilter.All
            }
        }

        val displayedEvents = AppStore.filteredEvents(genreFilter, dateFilter, availabilityFilter, campusFilter)
        val filterDescription = buildString {
            append("${campusFilter.label()} · ${dateFilter.label} · ${availabilityFilter.rawValue}")
            genreFilter?.let { append(" · ${it.rawValue}") }
        }

        IOSScreen("探す") {
            Column(Modifier.fillMaxSize()) {
                // 絞り込みヘッダー
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        T("絞り込み", IOSFont.SUBHEADLINE, p.textPrimary, weight = FontWeight.SemiBold)
                        T(filterDescription, IOSFont.CAPTION, p.textSecondary, maxLines = 1)
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Neu.accent.copy(alpha = 0.10f))
                            .iosClickable { showFilterSheet = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        IconLabel("絞り込み", "line.3.horizontal.decrease.circle.fill", IOSFont.CAPTION, Neu.accent, weight = FontWeight.SemiBold)
                    }
                }

                EventFeedView(
                    events = displayedEvents,
                    genreFilter = genreFilter,
                    onGenreFilterChange = { genreFilter = it },
                    banner = {
                        Row(
                            Modifier
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 8.dp)
                                .fillMaxWidth()
                                .neumorphicConvex(14.dp, 0.dp)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SFIcon("list.bullet", 12f, Neu.freeSlot)
                            T("$filterDescription · ${displayedEvents.size}件", IOSFont.CAPTION, p.textSecondary, weight = FontWeight.SemiBold, maxLines = 2)
                        }
                    },
                    showOpenChatButton = true,
                    scrollToTopTrigger = AppStore.recruitingScrollToTopTrigger
                )
            }
        }

        IOSSheet(
            showFilterSheet, { showFilterSheet = false },
            detents = listOf(SheetDetent.MEDIUM, SheetDetent.LARGE),
            showDragIndicator = true
        ) {
            val dismiss = LocalSheetDismiss.current
            val isSpecific = dateFilter is EventDateFilter.Specific
            NavStack {
                IOSScreen("絞り込み", trailing = { BoldBarButton("完了") { dismiss() } }) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(22.dp)
                    ) {
                        FilterSection("日付") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChipButton("本日", dateFilter == EventDateFilter.Today) { dateFilter = EventDateFilter.Today }
                                FilterChipButton("日付を指定", isSpecific) { dateFilter = EventDateFilter.Specific(selectedDate) }
                                FilterChipButton("すべて", dateFilter == EventDateFilter.All) { dateFilter = EventDateFilter.All }
                            }
                            if (isSpecific) {
                                IOSCompactDatePicker("日付", selectedDate, Date()) {
                                    selectedDate = it
                                    dateFilter = EventDateFilter.Specific(it)
                                }
                            }
                        }
                        FilterSection("空きコマ") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EventAvailabilityFilter.entries.forEach { f ->
                                    FilterChipButton(f.rawValue, availabilityFilter == f) { availabilityFilter = f }
                                }
                            }
                        }
                        FilterSection("キャンパス") {
                            val campus = AppStore.profile.campus
                            val ordered = if (campus == null) Campus.entries else listOf(campus) + Campus.entries.filter { it != campus }
                            val filters = ordered.map { EventCampusFilter.ForCampus(it) } + EventCampusFilter.All
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                filters.forEach { f ->
                                    FilterChipButton(f.label(), campusFilter == f) { campusFilter = f }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterSection(title: String, content: @Composable () -> Unit) {
    val p = LocalPalette.current
    Column(
        Modifier.fillMaxWidth().neumorphicConvex(16.dp, 0.dp).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        T(title, IOSFont.CAPTION, p.textSecondary, weight = FontWeight.SemiBold)
        content()
    }
}

@Composable
fun FilterChipButton(title: String, isSelected: Boolean, action: () -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (isSelected) Neu.accent else p.base)
            .iosClickable(onClick = action)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        T(title, IOSFont.CAPTION, if (isSelected) Color.White else p.textPrimary, weight = FontWeight.SemiBold)
    }
}
