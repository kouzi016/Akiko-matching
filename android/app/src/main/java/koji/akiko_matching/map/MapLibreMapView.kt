package koji.akiko_matching.map

import android.graphics.Bitmap
import android.graphics.PointF
import android.view.Gravity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.VectorPainter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import koji.akiko_matching.ui.components.T
import koji.akiko_matching.ui.theme.IOSFont
import koji.akiko_matching.ui.theme.LocalPalette
import koji.akiko_matching.ui.theme.SFIcons
import kotlinx.coroutines.delay
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import kotlin.math.pow
import kotlin.math.roundToInt

/** SwiftUI の Marker 相当 */
data class MapMarker(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val title: String,
    val color: Color,
    val icon: String? = null
)

private const val SOURCE_ID = "app-markers"
private const val LAYER_ID = "app-markers-layer"
private const val STYLE_LIGHT = "https://tiles.openfreemap.org/styles/liberty"
private const val STYLE_DARK = "https://tiles.openfreemap.org/styles/dark"

/** 地図の操作用（MapCameraPosition を書き換える代わり） */
@Stable
class MapController {
    internal var map: MapLibreMap? = null
    internal var pendingRegion: MapRegion? = null

    fun setRegion(region: MapRegion, animated: Boolean = true) {
        val m = map
        if (m == null) {
            pendingRegion = region
            return
        }
        val bounds = LatLngBounds.from(region.north, region.east, region.south, region.west)
        val update = CameraUpdateFactory.newLatLngBounds(bounds, 0)
        if (animated) m.animateCamera(update, 600) else m.moveCamera(update)
    }

    fun visibleRegion(): MapRegion? {
        val b = map?.projection?.visibleRegion?.latLngBounds ?: return null
        return MapRegion(
            (b.latitudeNorth + b.latitudeSouth) / 2,
            (b.longitudeEast + b.longitudeWest) / 2,
            b.latitudeNorth - b.latitudeSouth,
            b.longitudeEast - b.longitudeWest
        )
    }
}

@Composable
fun MapLibreMapView(
    controller: MapController,
    markers: List<MapMarker>,
    modifier: Modifier = Modifier,
    selectedId: String? = null,
    initialRegion: MapRegion,
    interactive: Boolean = true,
    showsScale: Boolean = true,
    compassTopMarginDp: Int = 12,
    onMarkerTap: (String) -> Unit = {},
    onMapTap: () -> Unit = {},
    onCameraIdle: (MapRegion) -> Unit = {}
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val dark = LocalPalette.current.isDark
    val labelColor = LocalPalette.current.textPrimary

    // マーカーのグリフ（SF Symbols → Material アイコン）
    val iconNames = listOf(
        "mappin", "building.2.fill", "fork.knife", "bag.fill", "books.vertical.fill",
        "figure.run", "sportscourt.fill", "pencil", "music.mic", "mappin.and.ellipse"
    )
    val painters: Map<String, VectorPainter> = iconNames.associateWith { name ->
        rememberVectorPainter(if (name == "mappin") SFIcons.of("mappin.and.ellipse") else SFIcons.of(name))
    }

    val currentMarkers by rememberUpdatedState(markers)
    val currentSelected by rememberUpdatedState(selectedId)
    val onTap by rememberUpdatedState(onMarkerTap)
    val onEmptyTap by rememberUpdatedState(onMapTap)
    val onIdle by rememberUpdatedState(onCameraIdle)

    var styleReady by remember { mutableStateOf<Style?>(null) }
    var lastMove by remember { mutableLongStateOf(0L) }
    var metersPerPixel by remember { mutableStateOf(0.0) }

    val mapView = remember {
        MapView(context).apply { onCreate(null) }
    }

    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> {}
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) mapView.onStart()
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onResume()
        onDispose {
            lifecycle.removeObserver(observer)
            controller.map = null
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    LaunchedEffect(Unit) {
        mapView.getMapAsync { map ->
            controller.map = map
            map.uiSettings.apply {
                isLogoEnabled = false
                isAttributionEnabled = true
                attributionGravity = Gravity.TOP or Gravity.START
                setAttributionMargins(8, (8 * density.density).roundToInt(), 0, 0)
                isCompassEnabled = interactive
                compassGravity = Gravity.TOP or Gravity.END
                setCompassMargins(0, (compassTopMarginDp * density.density).roundToInt(), (12 * density.density).roundToInt(), 0)
                setAllGesturesEnabled(interactive)
            }
            val region = controller.pendingRegion ?: initialRegion
            controller.pendingRegion = null
            map.moveCamera(
                CameraUpdateFactory.newLatLngBounds(LatLngBounds.from(region.north, region.east, region.south, region.west), 0)
            )
            map.addOnCameraMoveListener {
                lastMove = System.currentTimeMillis()
                metersPerPixel = map.projection.getMetersPerPixelAtLatitude(map.cameraPosition.target?.latitude ?: 34.4)
            }
            map.addOnCameraIdleListener {
                controller.visibleRegion()?.let { onIdle(it) }
            }
            map.addOnMapClickListener { latLng ->
                val point: PointF = map.projection.toScreenLocation(latLng)
                val hit = map.queryRenderedFeatures(point, LAYER_ID).firstOrNull()
                    ?: run {
                        // 指でのタップは多少ずれるので周囲も探す
                        val r = 18 * density.density
                        map.queryRenderedFeatures(android.graphics.RectF(point.x - r, point.y - r * 2, point.x + r, point.y + r), LAYER_ID).firstOrNull()
                    }
                val id = hit?.getStringProperty("id")
                if (id != null) onTap(id) else onEmptyTap()
                true
            }
        }
    }

    // テーマ（ライト・ダーク）に合わせてスタイルを切り替える
    LaunchedEffect(dark) {
        mapView.getMapAsync { map ->
            styleReady = null
            map.setStyle(Style.Builder().fromUri(if (dark) STYLE_DARK else STYLE_LIGHT)) { style ->
                localizeLabels(style)
                style.addSource(GeoJsonSource(SOURCE_ID))
                style.addLayer(
                    SymbolLayer(LAYER_ID, SOURCE_ID).withProperties(
                        PropertyFactory.iconImage(Expression.get("icon")),
                        PropertyFactory.iconAnchor("bottom"),
                        PropertyFactory.iconAllowOverlap(true),
                        PropertyFactory.iconIgnorePlacement(true),
                        PropertyFactory.textField(Expression.get("title")),
                        PropertyFactory.textFont(arrayOf("Noto Sans Regular")),
                        PropertyFactory.textAnchor("top"),
                        PropertyFactory.textSize(Expression.switchCase(Expression.eq(Expression.get("selected"), true), Expression.literal(13f), Expression.literal(11f))),
                        PropertyFactory.textColor(labelColor.toArgb()),
                        PropertyFactory.textHaloColor(if (dark) android.graphics.Color.BLACK else android.graphics.Color.WHITE),
                        PropertyFactory.textHaloWidth(1.4f),
                        PropertyFactory.textOptional(true),
                        PropertyFactory.textMaxWidth(8f),
                        PropertyFactory.symbolSortKey(Expression.switchCase(Expression.eq(Expression.get("selected"), true), Expression.literal(1f), Expression.literal(0f)))
                    )
                )
                styleReady = style
            }
        }
    }

    // マーカーの更新
    LaunchedEffect(styleReady, markers, selectedId) {
        val style = styleReady ?: return@LaunchedEffect
        val features = currentMarkers.map { m ->
            val selected = m.id == currentSelected
            val key = markerImageKey(m, selected)
            if (style.getImage(key) == null) {
                style.addImage(key, drawMarker(m.color, painters[m.icon ?: "mappin"] ?: painters.getValue("mappin"), selected, density))
            }
            Feature.fromGeometry(Point.fromLngLat(m.longitude, m.latitude)).apply {
                addStringProperty("id", m.id)
                addStringProperty("title", m.title)
                addStringProperty("icon", key)
                addBooleanProperty("selected", selected)
            }
        }
        val src = style.getSource(SOURCE_ID) as? GeoJsonSource
        src?.setGeoJson(FeatureCollection.fromFeatures(features))
    }

    Box(modifier) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
        if (showsScale) ScaleBar(lastMove, metersPerPixel)
    }
}

private fun markerImageKey(m: MapMarker, selected: Boolean) = "marker-${m.color.toArgb()}-${m.icon ?: "mappin"}-$selected"

/** iOS の Marker のようなバルーン型のピンを描画する */
private fun drawMarker(color: Color, glyph: VectorPainter, selected: Boolean, density: Density): Bitmap {
    val scale = if (selected) 1.45f else 1f
    val d = density.density
    val w = (30 * scale * d)
    val h = (38 * scale * d)
    val image = ImageBitmap(w.roundToInt(), h.roundToInt())
    val canvas = androidx.compose.ui.graphics.Canvas(image)
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, canvas, Size(w, h)) {
        val r = w / 2
        // 影
        drawCircle(Color.Black.copy(alpha = 0.18f), r * 0.92f, Offset(r, r + 1.5f * d))
        // ピンの先端
        val path = Path().apply {
            moveTo(r - r * 0.45f, r * 1.55f)
            lineTo(r, h)
            lineTo(r + r * 0.45f, r * 1.55f)
            close()
        }
        drawPath(path, color)
        drawCircle(color, r * 0.92f, Offset(r, r))
        drawCircle(Color.White, r * 0.92f, Offset(r, r), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f * d))
        val g = r * 1.0f
        translate(r - g / 2, r - g / 2) {
            with(glyph) { draw(Size(g, g), colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White)) }
        }
    }
    return image.asAndroidBitmap()
}

/** ベースマップのラベルを日本語優先にする */
private fun localizeLabels(style: Style) {
    val nameExpr = Expression.coalesce(Expression.get("name:ja"), Expression.get("name"))
    style.layers.forEach { layer ->
        if (layer is SymbolLayer) {
            val field = layer.textField.expression?.toString() ?: layer.textField.value?.toString() ?: return@forEach
            if (field.contains("name")) {
                layer.setProperties(PropertyFactory.textField(nameExpr))
            }
        }
    }
}

/** MapScaleView 相当（移動中のみ表示） */
@Composable
private fun ScaleBar(lastMove: Long, metersPerPixel: Double) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(lastMove) {
        if (lastMove == 0L) return@LaunchedEffect
        visible = true
        delay(1500)
        visible = false
    }
    val p = LocalPalette.current
    val density = LocalDensity.current
    AnimatedVisibility(visible && metersPerPixel > 0, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.padding(start = 16.dp, top = 40.dp)) {
        val maxPx = with(density) { 100.dp.toPx() }
        val maxMeters = metersPerPixel * maxPx
        val exp = 10.0.pow(kotlin.math.floor(kotlin.math.log10(maxMeters)))
        val nice = listOf(5.0, 2.0, 1.0).map { it * exp }.first { it <= maxMeters }
        val barPx = (nice / metersPerPixel).toFloat()
        val label = if (nice >= 1000) "${(nice / 1000).let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }} km" else "${nice.toInt()} m"
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            T(label, IOSFont.CAPTION2, p.textPrimary, weight = FontWeight.SemiBold)
            Box(
                Modifier
                    .width(with(density) { barPx.toDp() })
                    .height(4.dp)
                    .background(p.textPrimary)
            )
        }
    }
}

@Suppress("unused")
private val unusedAlign = Alignment.TopStart
