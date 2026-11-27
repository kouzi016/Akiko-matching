package koji.akiko_matching.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import koji.akiko_matching.data.AppStore
import koji.akiko_matching.map.MapController
import koji.akiko_matching.map.MapLibreMapView
import koji.akiko_matching.map.MapMarker
import koji.akiko_matching.map.MapPlace
import koji.akiko_matching.map.MapRegion
import koji.akiko_matching.map.PlaceSearchService
import koji.akiko_matching.model.Campus
import koji.akiko_matching.model.CampusData
import koji.akiko_matching.model.CampusFacility
import koji.akiko_matching.model.CampusFacilityType
import koji.akiko_matching.model.ChatThread
import koji.akiko_matching.model.EventGenre
import koji.akiko_matching.model.FreePeriod
import koji.akiko_matching.model.MatchEvent
import koji.akiko_matching.model.newUUID
import koji.akiko_matching.ui.components.AlertButton
import koji.akiko_matching.ui.components.AlertRole
import koji.akiko_matching.ui.components.BarButton
import koji.akiko_matching.ui.components.IOSAlert
import koji.akiko_matching.ui.components.IOSFullScreenCover
import koji.akiko_matching.ui.components.IOSScreen
import koji.akiko_matching.ui.components.IOSSheet
import koji.akiko_matching.ui.components.IconLabel
import koji.akiko_matching.ui.components.LocalSheetDismiss
import koji.akiko_matching.ui.components.NavStack
import koji.akiko_matching.ui.components.NavigationDestination
import koji.akiko_matching.ui.components.PlainTextField
import koji.akiko_matching.ui.components.SFIcon
import koji.akiko_matching.ui.components.T
import koji.akiko_matching.ui.components.iosClickable
import koji.akiko_matching.ui.theme.IOSFont
import koji.akiko_matching.ui.theme.LocalPalette
import koji.akiko_matching.ui.theme.NeuPalette
import koji.akiko_matching.ui.theme.Neu
import koji.akiko_matching.ui.theme.iosShadow
import kotlinx.coroutines.launch
import kotlin.math.max

// MARK: - 共通ロジック（MapTabView / PlaceSearchView）

private sealed class MapSelection {
    data class Event(val event: MatchEvent) : MapSelection()
    data class Place(val place: MapPlace) : MapSelection()
    data class Facility(val facility: CampusFacility) : MapSelection()
}

private fun normalize(text: String) = text.lowercase()
    .replace(" ", "").replace("　", "")
    .replace("(", "").replace(")", "").replace("（", "").replace("）", "")

private fun iconForFacility(type: CampusFacilityType) = when (type) {
    CampusFacilityType.FACULTY -> "building.2.fill"
    CampusFacilityType.CAFETERIA -> "fork.knife"
    CampusFacilityType.SHOP -> "bag.fill"
    CampusFacilityType.LIBRARY -> "books.vertical.fill"
    CampusFacilityType.GYM -> "figure.run"
    CampusFacilityType.GROUND -> "sportscourt.fill"
    CampusFacilityType.SUPPORT -> "pencil"
    CampusFacilityType.HALL -> "music.mic"
    CampusFacilityType.OTHER -> "mappin.and.ellipse"
}

private fun colorForFacility(type: CampusFacilityType, p: NeuPalette) = when (type) {
    CampusFacilityType.FACULTY -> p.systemBlue
    CampusFacilityType.CAFETERIA -> p.systemOrange
    CampusFacilityType.SHOP -> p.systemPurple
    CampusFacilityType.LIBRARY -> p.systemGreen
    CampusFacilityType.GYM -> p.systemRed
    CampusFacilityType.GROUND -> p.systemMint
    CampusFacilityType.SUPPORT -> p.systemPink
    CampusFacilityType.HALL -> p.systemIndigo
    CampusFacilityType.OTHER -> p.systemGray
}

private fun aliases(facility: CampusFacility): List<String> = when (facility.name) {
    "北1食堂(理食)" -> listOf("理食", "理学部食堂", "北1", "北一", "北一食堂", "北1レストラン")
    "北1レストラン" -> listOf("理食レストラン", "北1", "北一", "北一レストラン")
    "東食堂(工食)" -> listOf("工食", "工学部食堂", "東食", "東食堂")
    "西2食堂(総食)" -> listOf("総食", "総合科学部食堂", "西2", "西二", "西二食堂")
    "北2食堂(教食)" -> listOf("教食", "教育学部食堂", "北2", "北二", "北二食堂")
    "大学会館食堂" -> listOf("大食", "大学会館", "会館食堂")
    "マーメイドカフェ" -> listOf("マメカフェ", "マーメイド")
    "中央図書館" -> listOf("中央", "中図", "図書館")
    "西図書館" -> listOf("西図", "図書館")
    "東図書館" -> listOf("東図", "図書館")
    "MIRAI CREA" -> listOf("ミライ", "ミライクリエ", "mirai", "miraicrea")
    "サタケメモリアルホール" -> listOf("サタケ", "メモリアル", "サタケホール")
    "学生プラザ" -> listOf("学プラ", "プラザ")
    else -> emptyList()
}

private fun localFacilityScore(facility: CampusFacility, normalizedQuery: String): Int {
    var best = 0
    for (name in listOf(facility.name) + aliases(facility)) {
        val n = normalize(name)
        best = max(best, when {
            n == normalizedQuery -> 100
            n.startsWith(normalizedQuery) -> 80
            n.contains(normalizedQuery) -> 60
            else -> 0
        })
    }
    return best
}

private val mapSearchTerms = listOf(
    "カフェ", "cafe", "喫茶店", "レストラン", "restaurant", "食堂", "ご飯", "ごはん", "飯", "食事",
    "コンビニ", "conveniencestore", "本屋", "bookstore", "病院", "hospital", "薬局", "pharmacy"
)

private fun shouldUseMapSearch(normalizedQuery: String) = mapSearchTerms.any { normalize(it) == normalizedQuery }

private fun mapSearchQuery(query: String): String = when (normalize(query)) {
    normalize("カフェ"), normalize("喫茶店") -> "cafe"
    normalize("レストラン"), normalize("ご飯"), normalize("ごはん"), normalize("飯"), normalize("食事"), normalize("食堂") -> "restaurant"
    normalize("コンビニ") -> "convenience store"
    normalize("本屋") -> "bookstore"
    normalize("病院") -> "hospital"
    normalize("薬局") -> "pharmacy"
    else -> query
}

private fun rankMapResults(items: List<MapPlace>, originalQuery: String, mapQuery: String, centerLat: Double, centerLon: Double): List<MapPlace> {
    val no = normalize(originalQuery)
    val nm = normalize(mapQuery)
    fun score(item: MapPlace): Double {
        var s = 0.0
        val name = normalize(item.name ?: "")
        if (no.isNotEmpty()) {
            s += when {
                name == no -> 120.0
                name.startsWith(no) -> 90.0
                name.contains(no) -> 70.0
                else -> 0.0
            }
        }
        if (nm != no && nm.isNotEmpty() && name.contains(nm)) s += 35
        if (item.url != null) s += 6
        if (item.phoneNumber != null) s += 4
        val result = FloatArray(1)
        android.location.Location.distanceBetween(centerLat, centerLon, item.latitude, item.longitude, result)
        s += max(0.0, 50 - result[0] / 60.0)
        return s
    }
    return items.sortedWith(compareByDescending<MapPlace> { score(it) }.thenBy { it.name ?: "" })
}

private fun campusFacilitiesIn(region: MapRegion?): List<CampusFacility> {
    region ?: return CampusData.facilities
    val visible = CampusData.facilities.filter { region.contains(it.latitude, it.longitude) }
    return visible.ifEmpty { CampusData.facilities }
}

private fun campusRegion(campus: Campus) = MapRegion.meters(campus.centerLat, campus.centerLon, campus.defaultMapSpanMeters)

private fun orderedCampuses(): List<Campus> {
    val preferred = AppStore.profile.campus ?: return Campus.entries
    return listOf(preferred) + Campus.entries.filter { it != preferred }
}

private fun defaultRegion(): MapRegion {
    val campus = AppStore.profile.campus
    return if (campus != null) MapRegion.meters(campus.centerLat, campus.centerLon, 2000.0)
    else MapRegion.meters(34.405, 132.715, 2000.0)
}

@SuppressLint("MissingPermission")
private fun moveToUserLocation(context: Context, controller: MapController) {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (!granted) return
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
    val last = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
    if (last != null) {
        controller.setRegion(MapRegion.meters(last.latitude, last.longitude, 1000.0))
    }
    // 最新の位置も取得して移動する
    val provider = providers.firstOrNull { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) } ?: return
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
        lm.getCurrentLocation(provider, null, ContextCompat.getMainExecutor(context)) { loc ->
            if (loc != null) controller.setRegion(MapRegion.meters(loc.latitude, loc.longitude, 1000.0))
        }
    } else {
        @Suppress("DEPRECATION")
        lm.requestSingleUpdate(provider, { loc -> controller.setRegion(MapRegion.meters(loc.latitude, loc.longitude, 1000.0)) }, context.mainLooper)
    }
}

@Composable
private fun rememberLocationAction(controller: MapController): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { it }) moveToUserLocation(context, controller)
    }
    return {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (granted) moveToUserLocation(context, controller)
        else launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
}

// MARK: - 地図上のボタン類（.thickMaterial）

@Composable
private fun MaterialCapsule(
    selected: Boolean,
    onClick: () -> Unit,
    horizontal: Dp,
    vertical: Dp,
    shadow: Boolean = false,
    content: @Composable () -> Unit
) {
    val p = LocalPalette.current
    Box(
        Modifier
            .then(if (shadow) Modifier.iosShadow(Color.Black.copy(alpha = 0.15f), 5.dp, 0.dp, 2.dp, RoundedCornerShape(50)) else Modifier)
            .clip(RoundedCornerShape(50))
            .background(if (selected) Neu.accent else p.material)
            .iosClickable(onClick = onClick)
            .padding(horizontal = horizontal, vertical = vertical)
    ) { content() }
}

@Composable
private fun QuickSearchButton(title: String, icon: String, isSelected: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    MaterialCapsule(isSelected, onClick, 16.dp, 8.dp, shadow = true) {
        IconLabel(title, icon, IOSFont.CAPTION, if (isSelected) Color.White else p.textPrimary, weight = FontWeight.Medium, spacing = 8.dp)
    }
}

@Composable
private fun CampusShortcutBar(selected: Campus?, onSelect: (Campus) -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        orderedCampuses().forEach { campus ->
            val isSelected = selected == campus
            MaterialCapsule(isSelected, { onSelect(campus) }, 12.dp, 7.dp) {
                T(campus.shortName, IOSFont.CAPTION, if (isSelected) Color.White else p.textPrimary, weight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun MapSearchField(query: String, onQueryChange: (String) -> Unit, onSearch: () -> Unit, onClear: () -> Unit) {
    val p = LocalPalette.current
    val focus = LocalFocusManager.current
    Row(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .iosShadow(Color.Black.copy(alpha = 0.15f), 10.dp, 0.dp, 5.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(p.material)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SFIcon("magnifyingglass", 17f, p.textSecondary)
        PlainTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = "場所を検索...",
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                focus.clearFocus()
                onSearch()
            })
        )
        Box(
            Modifier.size(24.dp).background(Neu.accent, CircleShape).iosClickable {
                focus.clearFocus()
                onSearch()
            },
            contentAlignment = Alignment.Center
        ) { SFIcon("magnifyingglass", 12f, Color.White) }
        if (query.isNotEmpty()) {
            Box(Modifier.iosClickable(onClick = onClear)) { SFIcon("xmark.circle.fill", 17f, p.secondaryLabel) }
        }
    }
}

@Composable
private fun CurrentLocationButton(bottomPadding: Dp, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = bottomPadding)
                .iosShadow(Color.Black.copy(alpha = 0.15f), 5.dp, 0.dp, 2.dp, CircleShape)
                .clip(CircleShape)
                .background(p.material)
                .iosClickable(onClick = onClick)
                .padding(12.dp)
        ) { SFIcon("location.fill", 20f, Neu.accent) }
    }
}

@Composable
private fun SearchThisAreaButton(visible: Boolean, topPadding: Dp, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            visible,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier.padding(top = topPadding)
        ) {
            Box(
                Modifier
                    .iosShadow(Color.Black.copy(alpha = 0.15f), 8.dp, 0.dp, 3.dp, RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .background(p.material)
                    .iosClickable(onClick = onClick)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                IconLabel("この範囲で検索", "magnifyingglass", IOSFont.SUBHEADLINE, Neu.accent, weight = FontWeight.SemiBold)
            }
        }
    }
}

// MARK: - マップタブ

@Composable
fun MapTabView() {
    NavStack {
        MapTabContent()
    }
}

@Composable
private fun MapTabContent() {
    val p = LocalPalette.current
    val scope = rememberCoroutineScope()
    val controller = remember { MapController() }
    val locationAction = rememberLocationAction(controller)

    var selectedGroupThread by remember { mutableStateOf<ChatThread?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var activeQuickSearch by remember { mutableStateOf("募集中") }
    var lastSearchQuery by remember { mutableStateOf("募集中") }
    var searchResults by remember { mutableStateOf(listOf<MapPlace>()) }
    var campusSearchResults by remember { mutableStateOf(listOf<CampusFacility>()) }
    var selectedCampusFilter by remember { mutableStateOf<Campus?>(null) }
    var eventGenreFilter by remember { mutableStateOf<EventGenre?>(null) }
    var onlyMatchingFreeSlots by remember { mutableStateOf(false) }
    var selectedItem by remember { mutableStateOf<MapSelection?>(null) }
    var visibleRegion by remember { mutableStateOf<MapRegion?>(null) }
    var showWideAreaAlert by remember { mutableStateOf(false) }
    var hasMovedMapSinceSearch by remember { mutableStateOf(false) }
    var isChangingCampusProgrammatically by remember { mutableStateOf(false) }
    val initialRegion = remember { defaultRegion() }

    fun matchesMyFreeSlots(event: MatchEvent): Boolean {
        if (event.isGuerrilla) return true
        if (AppStore.freePeriods.isEmpty()) return false
        if (event.periods.isNotEmpty()) return event.periods.all { AppStore.freePeriods.contains(FreePeriod(event.weekday, it)) }
        return AppStore.freePeriods.contains(FreePeriod(event.weekday, event.period))
    }

    val eventsWithLocation = AppStore.firestoreEvents.filter { event ->
        event.latitude != null && event.longitude != null &&
            !AppStore.blockedUserIDs.contains(event.hostId) && !AppStore.blockedByIDs.contains(event.hostId) &&
            AppStore.isEventCurrentlyVisible(event) &&
            (eventGenreFilter == null || event.genres.contains(eventGenreFilter)) &&
            (!onlyMatchingFreeSlots || matchesMyFreeSlots(event))
    }.sortedByDescending { it.createdAt }

    val isShowingEventMarkers = activeQuickSearch == "募集中" && campusSearchResults.isEmpty() && searchResults.isEmpty()
    val currentLocationBottomPadding = when {
        selectedItem != null -> 220.dp
        activeQuickSearch == "募集中" -> 330.dp
        else -> 210.dp
    }
    val shouldShowSearchThisAreaButton = selectedItem == null && hasMovedMapSinceSearch &&
        lastSearchQuery != "募集中" && activeQuickSearch != "キャンパス"

    fun showCampus(campus: Campus) {
        campusSearchResults = CampusData.facilities.filter { it.campus == campus }
        isChangingCampusProgrammatically = true
        controller.setRegion(campusRegion(campus))
        hasMovedMapSinceSearch = false
    }

    fun refreshCampusResultsForVisibleRegion() {
        selectedCampusFilter = null
        searchResults = emptyList()
        selectedItem = null
        campusSearchResults = campusFacilitiesIn(visibleRegion)
        hasMovedMapSinceSearch = false
    }

    fun campusFacilities(): List<CampusFacility> {
        if (activeQuickSearch == "キャンパス") {
            selectedCampusFilter?.let { c -> return CampusData.facilities.filter { it.campus == c } }
            return campusFacilitiesIn(visibleRegion)
        }
        val campus = AppStore.profile.campus ?: return CampusData.facilities
        return CampusData.facilities.filter { it.campus == campus }
    }

    fun localCampusSearchResults(query: String): List<CampusFacility>? {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return null
        val nq = normalize(trimmed)
        if (shouldUseMapSearch(nq)) return null
        val matches = campusFacilities()
            .map { it to localFacilityScore(it, nq) }
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<CampusFacility, Int>> { it.second }.thenBy { it.first.name })
            .map { it.first }
        return matches.ifEmpty { null }
    }

    fun performSearch(query: String) {
        val trimmedQuery = query.trim()
        lastSearchQuery = trimmedQuery

        if (query == "募集中") {
            activeQuickSearch = "募集中"
            campusSearchResults = emptyList()
            searchResults = emptyList()
            selectedItem = null
            hasMovedMapSinceSearch = false
            return
        }

        if (query == "キャンパス") {
            activeQuickSearch = "キャンパス"
            searchResults = emptyList()
            selectedItem = null
            selectedCampusFilter = selectedCampusFilter ?: AppStore.profile.campus ?: Campus.HIGASHI_HIROSHIMA
            selectedCampusFilter?.let { showCampus(it) } ?: refreshCampusResultsForVisibleRegion()
            hasMovedMapSinceSearch = false
            return
        }

        val local = localCampusSearchResults(query)
        if (!local.isNullOrEmpty()) {
            activeQuickSearch = query
            campusSearchResults = local
            searchResults = emptyList()
            selectedItem = null
            local.firstOrNull()?.let { controller.setRegion(MapRegion.meters(it.latitude, it.longitude, 900.0)) }
            hasMovedMapSinceSearch = false
            return
        }

        activeQuickSearch = if (query in listOf("カフェ", "レストラン", "公園")) query else ""
        campusSearchResults = emptyList()

        val mapQuery = mapSearchQuery(query)
        // 表示中のマップ範囲があればそこを、なければ現在のキャンパス周辺を検索範囲にする
        val searchRegion = visibleRegion ?: AppStore.profile.campus?.let { MapRegion.meters(it.centerLat, it.centerLon, 3000.0) } ?: return

        // 広すぎる場合は警告
        if (searchRegion.latitudeDelta > 0.1 || searchRegion.longitudeDelta > 0.1) {
            showWideAreaAlert = true
            activeQuickSearch = "募集中"
            lastSearchQuery = "募集中"
            searchResults = emptyList()
            campusSearchResults = emptyList()
            return
        }

        scope.launch {
            val results = PlaceSearchService.search(mapQuery, searchRegion)
            searchResults = rankMapResults(results, query, mapQuery, searchRegion.centerLat, searchRegion.centerLon)
            hasMovedMapSinceSearch = false
        }
    }

    fun rerunSearchInVisibleArea() {
        val trimmed = searchQuery.trim()
        val query = trimmed.ifEmpty { activeQuickSearch }
        if (query.isEmpty()) return
        searchQuery = trimmed
        selectedItem = null
        performSearch(query)
    }

    fun jumpToCampus(campus: Campus) {
        val region = campusRegion(campus)
        selectedCampusFilter = campus
        selectedItem = null
        visibleRegion = region
        controller.setRegion(region)
        if (activeQuickSearch == "キャンパス") {
            showCampus(campus)
        } else if (activeQuickSearch != "募集中") {
            val query = if (searchQuery.isBlank()) activeQuickSearch else searchQuery
            if (query.isNotEmpty()) performSearch(query)
        }
    }

    LaunchedEffect(Unit) {
        selectedCampusFilter = selectedCampusFilter ?: AppStore.profile.campus ?: Campus.HIGASHI_HIROSHIMA
        performSearch(activeQuickSearch)
    }

    // 外部から座標指定で移動
    LaunchedEffect(AppStore.selectedMapLat) {
        val lat = AppStore.selectedMapLat
        val lon = AppStore.selectedMapLon
        if (lat != null && lon != null) {
            controller.setRegion(MapRegion.meters(lat, lon, 300.0))
            AppStore.selectedMapLat = null
            AppStore.selectedMapLon = null
            hasMovedMapSinceSearch = false
        }
    }

    // 選択中の募集が消えたら選択解除
    LaunchedEffect(AppStore.firestoreEvents) {
        val current = selectedItem
        if (current is MapSelection.Event && AppStore.firestoreEvents.none { it.id == current.event.id }) selectedItem = null
    }

    val markers: List<MapMarker> = when {
        campusSearchResults.isNotEmpty() -> campusSearchResults.map {
            MapMarker("facility:${it.id}", it.latitude, it.longitude, it.name, colorForFacility(it.type, p), iconForFacility(it.type))
        }
        isShowingEventMarkers -> eventsWithLocation.map {
            MapMarker("event:${it.id}", it.latitude!!, it.longitude!!, it.hostName + "の募集", Neu.accent)
        }
        else -> searchResults.map { MapMarker("place:${it.id}", it.latitude, it.longitude, it.name ?: "検索結果", p.systemRed) }
    }
    val selectedMarkerId = when (val s = selectedItem) {
        is MapSelection.Event -> "event:${s.event.id}"
        is MapSelection.Place -> "place:${s.place.id}"
        is MapSelection.Facility -> "facility:${s.facility.id}"
        null -> null
    }

    IOSScreen("マップ") {
        Box(Modifier.fillMaxSize()) {
            MapLibreMapView(
                controller = controller,
                markers = markers,
                selectedId = selectedMarkerId,
                initialRegion = initialRegion,
                modifier = Modifier.fillMaxSize(),
                onMarkerTap = { id ->
                    val (kind, key) = id.split(":", limit = 2).let { it[0] to it[1] }
                    selectedItem = when (kind) {
                        "event" -> eventsWithLocation.firstOrNull { it.id == key }?.let { MapSelection.Event(it) }
                        "place" -> searchResults.firstOrNull { it.id == key }?.let { MapSelection.Place(it) }
                        else -> campusSearchResults.firstOrNull { it.id == key }?.let { MapSelection.Facility(it) }
                    }
                },
                onMapTap = { selectedItem = null },
                onCameraIdle = { region ->
                    visibleRegion = region
                    if (activeQuickSearch == "キャンパス") {
                        if (isChangingCampusProgrammatically) isChangingCampusProgrammatically = false
                        else refreshCampusResultsForVisibleRegion()
                    }
                    if (lastSearchQuery != "募集中" && activeQuickSearch != "キャンパス") hasMovedMapSinceSearch = true
                }
            )

            SearchThisAreaButton(shouldShowSearchThisAreaButton, 48.dp) { rerunSearchInVisibleArea() }
            CurrentLocationButton(currentLocationBottomPadding, locationAction)

            // 下部 UI
            Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.BottomCenter) {
                when (val selection = selectedItem) {
                    is MapSelection.Event -> {
                        EventCardView(
                            selection.event,
                            Modifier
                                .padding(16.dp)
                                .padding(bottom = 60.dp)
                                .iosShadow(Color.Black.copy(alpha = 0.15f), 10.dp, 0.dp, 5.dp, RoundedCornerShape(14.dp))
                        ) {
                            AppStore.joinEventChat(selection.event) { thread -> if (thread != null) selectedGroupThread = thread }
                        }
                    }
                    is MapSelection.Place, is MapSelection.Facility -> {}
                    null -> Column(Modifier.padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CampusShortcutBar(selectedCampusFilter) { jumpToCampus(it) }

                        if (activeQuickSearch == "募集中") {
                            // 自分の空きコマに合う募集だけ
                            Row(
                                Modifier
                                    .padding(horizontal = 20.dp)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(p.material)
                                    .iosClickable {
                                        onlyMatchingFreeSlots = !onlyMatchingFreeSlots
                                        selectedItem = null
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SFIcon(
                                    if (onlyMatchingFreeSlots) "checkmark.circle.fill" else "circle", 17f,
                                    if (onlyMatchingFreeSlots) Neu.freeSlot else p.textSecondary
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    T("自分の空きコマに合う募集だけ", IOSFont.CAPTION, p.textPrimary, weight = FontWeight.SemiBold)
                                    T(if (onlyMatchingFreeSlots) "オン" else "オフ", IOSFont.CAPTION2, p.textSecondary)
                                }
                            }
                            // ジャンル
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MaterialCapsule(eventGenreFilter == null, { eventGenreFilter = null; selectedItem = null }, 12.dp, 7.dp) {
                                    IconLabel("すべて", "mappin.and.ellipse", IOSFont.CAPTION, if (eventGenreFilter == null) Color.White else p.textPrimary, weight = FontWeight.SemiBold, spacing = 5.dp)
                                }
                                EventGenre.entries.forEach { genre ->
                                    val sel = eventGenreFilter == genre
                                    MaterialCapsule(sel, { eventGenreFilter = if (sel) null else genre; selectedItem = null }, 12.dp, 7.dp) {
                                        IconLabel(genre.rawValue, genre.icon, IOSFont.CAPTION, if (sel) Color.White else p.textPrimary, weight = FontWeight.SemiBold, spacing = 5.dp)
                                    }
                                }
                            }
                        }

                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            listOf(
                                "募集中" to "person.2.fill", "キャンパス" to "graduationcap.fill", "カフェ" to "cup.and.saucer.fill",
                                "レストラン" to "fork.knife", "公園" to "leaf.fill"
                            ).forEach { (title, icon) ->
                                val isSelected = activeQuickSearch == title
                                QuickSearchButton(title, icon, isSelected) {
                                    if (isSelected) {
                                        activeQuickSearch = "募集中"
                                        searchResults = emptyList()
                                        campusSearchResults = emptyList()
                                        selectedItem = null
                                        performSearch(activeQuickSearch)
                                    } else {
                                        activeQuickSearch = title
                                        performSearch(title)
                                    }
                                }
                            }
                        }

                        MapSearchField(searchQuery, { searchQuery = it }, { rerunSearchInVisibleArea() }, { searchQuery = "" })
                    }
                }
            }
        }
    }

    IOSAlert(showWideAreaAlert, "検索範囲が広すぎます", "もう少し地図をズームしてから検索してください。") { showWideAreaAlert = false }

    val placeSelection = selectedItem
    IOSSheet(placeSelection is MapSelection.Place || placeSelection is MapSelection.Facility, { selectedItem = null }) {
        when (placeSelection) {
            is MapSelection.Place -> PlaceDetailView(mapItem = placeSelection.place)
            is MapSelection.Facility -> PlaceDetailView(campusFacility = placeSelection.facility)
            else -> {}
        }
    }

    NavigationDestination(selectedGroupThread, { selectedGroupThread = null }, tag = "map-chat") { thread ->
        ChatDetailView(threadID = thread.id)
    }
}

// MARK: - 場所を検索（募集投稿の場所選択）

@Composable
fun PlaceSearchView(onSelect: ((String, Double, Double) -> Unit)?) {
    val p = LocalPalette.current
    val dismiss = LocalSheetDismiss.current
    val scope = rememberCoroutineScope()
    val controller = remember { MapController() }
    val locationAction = rememberLocationAction(controller)

    var searchQuery by remember { mutableStateOf("") }
    var activeQuickSearch by remember { mutableStateOf<String?>(null) }
    var searchResults by remember { mutableStateOf(listOf<MapPlace>()) }
    var campusSearchResults by remember { mutableStateOf(listOf<CampusFacility>()) }
    var selectedCampusFilter by remember { mutableStateOf<Campus?>(null) }
    var isChangingCampusProgrammatically by remember { mutableStateOf(false) }
    var hasMovedMapSinceSearch by remember { mutableStateOf(false) }
    var selectedItem by remember { mutableStateOf<MapSelection?>(null) }
    var visibleRegion by remember { mutableStateOf<MapRegion?>(null) }
    var showWideAreaAlert by remember { mutableStateOf(false) }
    val initialRegion = remember { defaultRegion() }

    val currentLocationBottomPadding = if (selectedItem == null) 180.dp else 130.dp
    val shouldShowSearchThisAreaButton = selectedItem == null && hasMovedMapSinceSearch &&
        activeQuickSearch != "キャンパス" && (activeQuickSearch != null || searchQuery.isNotBlank())

    fun showCampus(campus: Campus) {
        campusSearchResults = CampusData.facilities.filter { it.campus == campus }
        isChangingCampusProgrammatically = true
        controller.setRegion(campusRegion(campus))
        hasMovedMapSinceSearch = false
    }

    fun refreshCampusResultsForVisibleRegion() {
        selectedCampusFilter = null
        searchResults = emptyList()
        selectedItem = null
        campusSearchResults = campusFacilitiesIn(visibleRegion)
        hasMovedMapSinceSearch = false
    }

    fun performSearch(query: String) {
        if (query == "キャンパス") {
            activeQuickSearch = "キャンパス"
            selectedCampusFilter = selectedCampusFilter ?: AppStore.profile.campus ?: Campus.HIGASHI_HIROSHIMA
            selectedCampusFilter?.let { showCampus(it) } ?: refreshCampusResultsForVisibleRegion()
            searchResults = emptyList()
            selectedItem = null
            hasMovedMapSinceSearch = false
            return
        }
        activeQuickSearch = if (query in listOf("カフェ", "レストラン", "公園")) query else null
        campusSearchResults = emptyList()

        val searchRegion = visibleRegion ?: AppStore.profile.campus?.let { MapRegion.meters(it.centerLat, it.centerLon, 3000.0) } ?: return
        if (searchRegion.latitudeDelta > 0.1 || searchRegion.longitudeDelta > 0.1) {
            showWideAreaAlert = true
            searchQuery = ""
            return
        }
        scope.launch {
            searchResults = PlaceSearchService.search(query, searchRegion)
            hasMovedMapSinceSearch = false
        }
    }

    fun rerunSearchInVisibleArea() {
        val trimmed = searchQuery.trim()
        val query = trimmed.ifEmpty { activeQuickSearch ?: "" }
        if (query.isEmpty()) return
        searchQuery = trimmed
        selectedItem = null
        performSearch(query)
    }

    fun jumpToCampus(campus: Campus) {
        val region = campusRegion(campus)
        selectedCampusFilter = campus
        selectedItem = null
        visibleRegion = region
        controller.setRegion(region)
        val active = activeQuickSearch
        if (active == "キャンパス") showCampus(campus)
        else if (!active.isNullOrEmpty()) performSearch(if (searchQuery.isBlank()) active else searchQuery)
    }

    LaunchedEffect(Unit) {
        selectedCampusFilter = selectedCampusFilter ?: AppStore.profile.campus ?: Campus.HIGASHI_HIROSHIMA
    }

    val markers = if (campusSearchResults.isNotEmpty()) {
        campusSearchResults.map { MapMarker("facility:${it.id}", it.latitude, it.longitude, it.name, colorForFacility(it.type, p), iconForFacility(it.type)) }
    } else {
        searchResults.map { MapMarker("place:${it.id}", it.latitude, it.longitude, it.name ?: "検索結果", p.systemRed) }
    }
    val selectedMarkerId = when (val s = selectedItem) {
        is MapSelection.Place -> "place:${s.place.id}"
        is MapSelection.Facility -> "facility:${s.facility.id}"
        else -> null
    }

    NavStack {
        IOSScreen("場所を検索", leading = { BarButton("キャンセル") { dismiss() } }) {
            Box(Modifier.fillMaxSize()) {
                MapLibreMapView(
                    controller = controller,
                    markers = markers,
                    selectedId = selectedMarkerId,
                    initialRegion = initialRegion,
                    modifier = Modifier.fillMaxSize(),
                    onMarkerTap = { id ->
                        val (kind, key) = id.split(":", limit = 2).let { it[0] to it[1] }
                        selectedItem = if (kind == "place") searchResults.firstOrNull { it.id == key }?.let { MapSelection.Place(it) }
                        else campusSearchResults.firstOrNull { it.id == key }?.let { MapSelection.Facility(it) }
                    },
                    onMapTap = { selectedItem = null },
                    onCameraIdle = { region ->
                        visibleRegion = region
                        if (activeQuickSearch == "キャンパス") {
                            if (isChangingCampusProgrammatically) isChangingCampusProgrammatically = false
                            else refreshCampusResultsForVisibleRegion()
                        } else if (activeQuickSearch != null || searchQuery.isNotBlank()) {
                            hasMovedMapSinceSearch = true
                        }
                    }
                )

                SearchThisAreaButton(shouldShowSearchThisAreaButton, 12.dp) { rerunSearchInVisibleArea() }
                CurrentLocationButton(currentLocationBottomPadding, locationAction)

                Box(Modifier.fillMaxSize().imePadding().navigationBarsPadding(), contentAlignment = Alignment.BottomCenter) {
                    val selection = selectedItem
                    if (selection != null) {
                        val name = when (selection) {
                            is MapSelection.Place -> selection.place.name ?: "不明な場所"
                            is MapSelection.Facility -> selection.facility.name
                            else -> ""
                        }
                        val title = when (selection) {
                            is MapSelection.Place -> selection.place.address
                            is MapSelection.Facility -> selection.facility.type.rawValue
                            else -> null
                        }
                        val (lat, lon) = when (selection) {
                            is MapSelection.Place -> selection.place.latitude to selection.place.longitude
                            is MapSelection.Facility -> selection.facility.latitude to selection.facility.longitude
                            else -> 0.0 to 0.0
                        }
                        Column(
                            Modifier
                                .padding(16.dp)
                                .padding(bottom = 20.dp)
                                .fillMaxWidth()
                                .iosShadow(Color.Black.copy(alpha = 0.15f), 10.dp, 0.dp, 5.dp, RoundedCornerShape(20.dp))
                                .clip(RoundedCornerShape(20.dp))
                                .background(p.material)
                                .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            T(name, IOSFont.HEADLINE, p.textPrimary)
                            if (title != null) T(title, IOSFont.CAPTION, p.textSecondary)
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Neu.accent)
                                    .iosClickable {
                                        onSelect?.invoke(name, lat, lon)
                                        dismiss()
                                    }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) { T("この場所を選択", IOSFont.BODY, Color.White, weight = FontWeight.Bold) }
                        }
                    } else {
                        Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            CampusShortcutBar(selectedCampusFilter) { jumpToCampus(it) }
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                listOf(
                                    "キャンパス" to "graduationcap.fill", "カフェ" to "cup.and.saucer.fill",
                                    "レストラン" to "fork.knife", "公園" to "leaf.fill"
                                ).forEach { (t, icon) ->
                                    val isSelected = activeQuickSearch == t
                                    QuickSearchButton(t, icon, isSelected) {
                                        if (isSelected) {
                                            activeQuickSearch = null
                                            searchResults = emptyList()
                                            campusSearchResults = emptyList()
                                            selectedItem = null
                                            hasMovedMapSinceSearch = false
                                        } else {
                                            activeQuickSearch = t
                                            performSearch(t)
                                        }
                                    }
                                }
                            }
                            MapSearchField(searchQuery, { searchQuery = it }, { rerunSearchInVisibleArea() }) {
                                searchQuery = ""
                                searchResults = emptyList()
                                selectedItem = null
                            }
                        }
                    }
                }
            }
        }
    }
    IOSAlert(showWideAreaAlert, "検索範囲が広すぎます", "もう少し地図をズームしてから検索してください。") { showWideAreaAlert = false }
}

// MARK: - スポット詳細

@Composable
fun PlaceDetailView(mapItem: MapPlace? = null, campusFacility: CampusFacility? = null) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val dismiss = LocalSheetDismiss.current
    var showingCreateEvent by remember { mutableStateOf(false) }
    val itemName = campusFacility?.name ?: mapItem?.name ?: "不明な場所"
    val lat = campusFacility?.latitude ?: mapItem?.latitude ?: 34.4
    val lon = campusFacility?.longitude ?: mapItem?.longitude ?: 132.7
    val itemTitle = campusFacility?.let { "${it.campus.rawValue} - ${it.type.rawValue}" } ?: mapItem?.address
    val controller = remember { MapController() }
    val region = remember { MapRegion.meters(lat, lon, 500.0) }

    NavStack {
        IOSScreen("スポット詳細", trailing = { BarButton("閉じる") { dismiss() } }) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                MapLibreMapView(
                    controller = controller,
                    markers = listOf(MapMarker("detail", lat, lon, itemName, p.systemRed)),
                    initialRegion = region,
                    showsScale = false,
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .padding(top = 20.dp)
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(16.dp))
                )

                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    T(itemName, IOSFont.TITLE2, p.textPrimary, weight = FontWeight.Bold)
                    if (itemTitle != null) T(itemTitle, IOSFont.SUBHEADLINE, p.textSecondary)
                    if (campusFacility != null) {
                        campusFacility.businessHours?.let {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SFIcon("clock.fill", 15f, Neu.accent)
                                T("営業時間: $it", IOSFont.SUBHEADLINE, p.textPrimary)
                            }
                        }
                        campusFacility.note?.let {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SFIcon("info.circle.fill", 15f, Neu.accent)
                                T(it, IOSFont.SUBHEADLINE, p.textPrimary)
                            }
                        }
                    }
                    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        mapItem?.phoneNumber?.let { phone ->
                            DetailCapsule("phone.fill", phone) {
                                val clean = phone.filter { it.isDigit() || it == '+' }
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")))
                            }
                        }
                        mapItem?.url?.let { url ->
                            DetailCapsule("globe", "Webサイト") {
                                val full = if (url.startsWith("http")) url else "https://$url"
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(full)))
                            }
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                Column(
                    Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp).navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .iosShadow(p.shadow.copy(alpha = p.shadow.alpha * 0.2f), 5.dp, 3.dp, 3.dp, RoundedCornerShape(16.dp))
                            .iosShadow(p.highlight.copy(alpha = 0.5f), 5.dp, (-3).dp, (-3).dp, RoundedCornerShape(16.dp))
                            .background(p.base, RoundedCornerShape(16.dp))
                            .clip(RoundedCornerShape(16.dp))
                            .iosClickable { koji.akiko_matching.ui.components.openInMaps(context, lat, lon, itemName) }
                            .padding(vertical = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SFIcon("map.fill", 17f, Neu.accent)
                        Spacer(Modifier.size(8.dp))
                        T("マップアプリで開く", IOSFont.HEADLINE, Neu.accent, weight = FontWeight.Medium)
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .iosShadow(Neu.accent.copy(alpha = 0.3f), 8.dp, 0.dp, 4.dp, RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(listOf(Neu.accentSoft, Neu.accent)), RoundedCornerShape(16.dp))
                            .clip(RoundedCornerShape(16.dp))
                            .iosClickable { showingCreateEvent = true }
                            .padding(vertical = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SFIcon("plus.circle.fill", 17f, Color.White)
                        Spacer(Modifier.size(8.dp))
                        T("ここで募集する", IOSFont.HEADLINE, Color.White, weight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    IOSFullScreenCover(showingCreateEvent, { showingCreateEvent = false }) {
        CreateEventView(initialLocationName = itemName, initialLatitude = lat, initialLongitude = lon)
    }
}

@Composable
private fun DetailCapsule(icon: String, title: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier
            .iosShadow(p.shadow.copy(alpha = p.shadow.alpha * 0.1f), 3.dp, 2.dp, 2.dp, RoundedCornerShape(50))
            .background(p.base, RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .iosClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SFIcon(icon, 15f, Neu.accent)
        T(title, IOSFont.SUBHEADLINE, Neu.accent, weight = FontWeight.Medium)
    }
}

@Suppress("unused")
private val keep = listOf(AlertButton("OK", AlertRole.CANCEL), newUUID())
