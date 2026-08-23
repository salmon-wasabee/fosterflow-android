package org.dogathon.fosterflow.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import org.dogathon.fosterflow.BuildConfig
import org.dogathon.fosterflow.domain.AppSnapshot
import org.dogathon.fosterflow.domain.FosterHome
import org.dogathon.fosterflow.domain.HomeStatus
import org.dogathon.fosterflow.ui.theme.Amber
import org.dogathon.fosterflow.ui.theme.Forest
import org.dogathon.fosterflow.ui.theme.Leaf
import kotlin.math.max

private val MapHeight = 300.dp

/**
 * Displays city/ZIP-centroid coordinates only. FosterFlow intentionally does not collect or
 * expose a foster family's street address.
 */
@Composable
internal fun GoogleFosterMap(
    snapshot: AppSnapshot,
    homes: List<FosterHome>,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color.White,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 1.dp,
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        "Foster service areas",
                        fontWeight = FontWeight.Bold,
                        color = Forest,
                    )
                    Text(
                        if (BuildConfig.MAPS_API_KEY_CONFIGURED) "Interactive Google Map" else "Coverage preview",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("● Open", style = MaterialTheme.typography.labelSmall, color = Leaf)
                    Text("● Paused/full", style = MaterialTheme.typography.labelSmall, color = Amber)
                }
            }
            Spacer(Modifier.height(8.dp))

            if (BuildConfig.MAPS_API_KEY_CONFIGURED) {
                InteractiveFosterMap(snapshot, homes)
            } else {
                CoveragePreview(snapshot, homes)
            }

            Spacer(Modifier.height(9.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                homes.forEachIndexed { index, home ->
                    MiniTag("${index + 1} · ${home.city}")
                }
            }
            Spacer(Modifier.height(7.dp))
            Text(
                "Pins show approximate city/ZIP service areas, never street addresses.",
                modifier = Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
            )
        }
    }
}

@Composable
private fun InteractiveFosterMap(snapshot: AppSnapshot, homes: List<FosterHome>) {
    val target = remember(homes) { cameraTarget(homes) }
    val zoom = remember(homes) { cameraZoom(homes) }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(target, zoom)
    }
    val mapProperties = remember {
        MapProperties(
            isBuildingEnabled = false,
            isIndoorEnabled = false,
            isMyLocationEnabled = false,
            isTrafficEnabled = false,
            mapType = MapType.NORMAL,
        )
    }
    val mapUiSettings = remember {
        MapUiSettings(
            compassEnabled = true,
            indoorLevelPickerEnabled = false,
            mapToolbarEnabled = false,
            myLocationButtonEnabled = false,
            rotationGesturesEnabled = false,
            tiltGesturesEnabled = false,
            zoomControlsEnabled = false,
        )
    }
    var mapLoaded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(MapHeight)
            .clip(RoundedCornerShape(18.dp)),
    ) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = mapProperties,
            uiSettings = mapUiSettings,
            onMapLoaded = { mapLoaded = true },
        ) {
            homes.forEachIndexed { index, home ->
                key(home.id) {
                    val remainingCapacity = snapshot.remainingCapacity(home)
                    val isOpen = home.status == HomeStatus.AVAILABLE && remainingCapacity > 0
                    Marker(
                        state = rememberMarkerState(
                            key = home.id,
                            position = LatLng(home.latitude, home.longitude),
                        ),
                        title = "${index + 1} · ${home.city} foster area",
                        snippet = if (isOpen) {
                            "$remainingCapacity of ${home.maxPets} foster spots open"
                        } else {
                            "Currently paused or at capacity"
                        },
                        icon = BitmapDescriptorFactory.defaultMarker(
                            if (isOpen) BitmapDescriptorFactory.HUE_GREEN else BitmapDescriptorFactory.HUE_ORANGE,
                        ),
                    )
                }
            }
        }

        if (!mapLoaded) {
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                color = Color.White.copy(alpha = .94f),
                shape = RoundedCornerShape(12.dp),
                shadowElevation = 2.dp,
            ) {
                Text(
                    "Loading map…",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = Forest,
                )
            }
        }
    }
}

@Composable
private fun CoveragePreview(snapshot: AppSnapshot, homes: List<FosterHome>) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(MapHeight)
            .clip(RoundedCornerShape(18.dp)),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Color(0xFFEAF3ED))
            drawRect(
                color = Color(0xFFD5EBF4),
                topLeft = Offset(size.width * .48f, 0f),
                size = Size(size.width * .18f, size.height),
            )
            repeat(6) { index ->
                val x = size.width * index / 5f
                val y = size.height * index / 5f
                drawLine(Color.White.copy(alpha = .75f), Offset(x, 0f), Offset(x, size.height), 2f)
                drawLine(Color.White.copy(alpha = .75f), Offset(0f, y), Offset(size.width, y), 2f)
            }
            drawLine(
                color = Color(0xFFF2C879),
                start = Offset(size.width * .08f, size.height * .70f),
                end = Offset(size.width * .90f, size.height * .20f),
                strokeWidth = 6f,
            )
        }

        val coordinateWindow = remember(homes) { CoordinateWindow.from(homes) }
        homes.forEachIndexed { index, home ->
            val xFraction = coordinateWindow.xFraction(home.longitude)
            val yFraction = coordinateWindow.yFraction(home.latitude)
            val isOpen = home.status == HomeStatus.AVAILABLE && snapshot.remainingCapacity(home) > 0
            Surface(
                modifier = Modifier
                    .offset(
                        x = maxWidth * xFraction - 14.dp,
                        y = MapHeight * yFraction - 14.dp,
                    )
                    .size(29.dp),
                color = if (isOpen) Leaf else Amber,
                shape = CircleShape,
                shadowElevation = 4.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "${index + 1}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
            color = Color.White.copy(alpha = .94f),
            shape = RoundedCornerShape(14.dp),
            shadowElevation = 2.dp,
        ) {
            Text(
                "Add MAPS_API_KEY to enable interactive Google map tiles",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelSmall,
                color = Forest,
            )
        }
    }
}

private fun cameraTarget(homes: List<FosterHome>): LatLng {
    if (homes.isEmpty()) return LatLng(37.7749, -122.4194)
    return LatLng(
        (homes.minOf(FosterHome::latitude) + homes.maxOf(FosterHome::latitude)) / 2.0,
        (homes.minOf(FosterHome::longitude) + homes.maxOf(FosterHome::longitude)) / 2.0,
    )
}

private fun cameraZoom(homes: List<FosterHome>): Float {
    if (homes.size <= 1) return 11.5f
    val span = max(
        homes.maxOf(FosterHome::latitude) - homes.minOf(FosterHome::latitude),
        homes.maxOf(FosterHome::longitude) - homes.minOf(FosterHome::longitude),
    )
    return when {
        span > 3.0 -> 5.5f
        span > 1.0 -> 7f
        span > .4 -> 8f
        span > .2 -> 9f
        span > .08 -> 10f
        else -> 11.5f
    }
}

private data class CoordinateWindow(
    val minLatitude: Double,
    val maxLatitude: Double,
    val minLongitude: Double,
    val maxLongitude: Double,
) {
    fun xFraction(longitude: Double): Float =
        ((longitude - minLongitude) / (maxLongitude - minLongitude)).toFloat().coerceIn(.08f, .92f)

    fun yFraction(latitude: Double): Float =
        (1.0 - (latitude - minLatitude) / (maxLatitude - minLatitude)).toFloat().coerceIn(.08f, .84f)

    companion object {
        fun from(homes: List<FosterHome>): CoordinateWindow {
            if (homes.isEmpty()) {
                return CoordinateWindow(37.64, 37.91, -122.53, -122.20)
            }
            val minLatitude = homes.minOf(FosterHome::latitude)
            val maxLatitude = homes.maxOf(FosterHome::latitude)
            val minLongitude = homes.minOf(FosterHome::longitude)
            val maxLongitude = homes.maxOf(FosterHome::longitude)
            val latitudePadding = max((maxLatitude - minLatitude) * .15, .025)
            val longitudePadding = max((maxLongitude - minLongitude) * .15, .025)
            return CoordinateWindow(
                minLatitude - latitudePadding,
                maxLatitude + latitudePadding,
                minLongitude - longitudePadding,
                maxLongitude + longitudePadding,
            )
        }
    }
}
