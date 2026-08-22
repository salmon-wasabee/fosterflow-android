package org.dogathon.fosterflow.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.dogathon.fosterflow.domain.AppSnapshot
import org.dogathon.fosterflow.domain.FosterHome
import org.dogathon.fosterflow.domain.HomeStatus
import org.dogathon.fosterflow.ui.theme.Amber
import org.dogathon.fosterflow.ui.theme.Forest
import org.dogathon.fosterflow.ui.theme.Leaf

private enum class HomeView { LIST, MAP }

@Composable
fun FosterHomesScreen(
    snapshot: AppSnapshot,
    accountId: String,
    canManageAll: Boolean,
    busy: Boolean,
    onToggleAvailability: (String) -> Unit,
) {
    var view by remember { mutableStateOf(HomeView.LIST) }
    val visibleHomes = if (canManageAll) {
        snapshot.fosterHomes
    } else {
        snapshot.fosterHomes.filter { it.ownerAccountId == accountId }
    }

    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeading(
                title = "Foster network",
                subtitle = if (canManageAll) {
                    "${snapshot.availableHomes} homes currently have capacity"
                } else {
                    "Your availability, preferences, and current capacity"
                },
            )
        }
        if (canManageAll) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip("☷  List", view == HomeView.LIST) { view = HomeView.LIST }
                    ChoiceChip("⌖  Area map", view == HomeView.MAP) { view = HomeView.MAP }
                }
            }
        }
        if (view == HomeView.MAP && canManageAll) {
            item { ApproximateMap(snapshot, visibleHomes) }
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("🔒")
                        Text(
                            "Markers represent approximate service areas. Exact home addresses are never shown in this prototype.",
                            modifier = Modifier.padding(start = 10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = Forest,
                        )
                    }
                }
            }
        }

        if (visibleHomes.isEmpty()) {
            item { EmptyState("⌂", "No foster profile", "Create a foster account to add your home and availability.") }
        } else {
            items(visibleHomes.size, key = { visibleHomes[it].id }) { index ->
                val home = visibleHomes[index]
                HomeCard(
                    home = home,
                    remainingCapacity = snapshot.remainingCapacity(home),
                    canEdit = canManageAll || home.ownerAccountId == accountId,
                    busy = busy,
                    onToggle = { onToggleAvailability(home.id) },
                )
            }
        }
    }
}

@Composable
private fun ApproximateMap(snapshot: AppSnapshot, homes: List<FosterHome>) {
    val mapHeight = 260.dp
    Surface(color = Color.White, shape = RoundedCornerShape(24.dp), shadowElevation = 1.dp) {
        Column(Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Bay Area service coverage", fontWeight = FontWeight.Bold, color = Forest)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("● Open", style = MaterialTheme.typography.labelSmall, color = Leaf)
                    Text("● Paused/full", style = MaterialTheme.typography.labelSmall, color = Amber)
                }
            }
            Spacer(Modifier.height(8.dp))
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(mapHeight)
                    .clip(RoundedCornerShape(18.dp)),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(Color(0xFFEAF3ED))
                    drawRect(
                        color = Color(0xFFD5EBF4),
                        topLeft = Offset(size.width * .48f, 0f),
                        size = androidx.compose.ui.geometry.Size(size.width * .18f, size.height),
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

                homes.forEachIndexed { index, home ->
                    val xFraction = ((home.longitude - MIN_LONGITUDE) / (MAX_LONGITUDE - MIN_LONGITUDE))
                        .toFloat().coerceIn(.05f, .95f)
                    val yFraction = (1.0 - (home.latitude - MIN_LATITUDE) / (MAX_LATITUDE - MIN_LATITUDE))
                        .toFloat().coerceIn(.05f, .90f)
                    Surface(
                        modifier = Modifier
                            .offset(
                                x = maxWidth * xFraction - 14.dp,
                                y = mapHeight * yFraction - 14.dp,
                            )
                            .size(29.dp),
                        color = if (
                            home.status == HomeStatus.AVAILABLE && snapshot.remainingCapacity(home) > 0
                        ) Leaf else Amber,
                        shape = CircleShape,
                        shadowElevation = 4.dp,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("${index + 1}", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                homes.forEachIndexed { index, home -> MiniTag("${index + 1} · ${home.city}") }
            }
        }
    }
}

@Composable
private fun HomeCard(
    home: FosterHome,
    remainingCapacity: Int,
    canEdit: Boolean,
    busy: Boolean,
    onToggle: () -> Unit,
) {
    val isFull = remainingCapacity == 0
    val isOpen = home.status == HomeStatus.AVAILABLE && !isFull
    Surface(color = Color.White, shape = RoundedCornerShape(22.dp), shadowElevation = 1.dp) {
        Column(Modifier.padding(17.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = if (isOpen) MaterialTheme.colorScheme.primaryContainer else Color(0xFFFFE9BF),
                    shape = RoundedCornerShape(16.dp),
                ) { Text("⌂", modifier = Modifier.padding(15.dp), style = MaterialTheme.typography.headlineSmall) }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(home.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = Forest)
                    Text(
                        "${home.city}, ${home.postalCode.take(3)}•• · $remainingCapacity of ${home.maxPets} open",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
                StatusPill(
                    when {
                        isFull -> "FULL"
                        isOpen -> "OPEN"
                        else -> "PAUSED"
                    },
                    if (isOpen) Leaf else Amber,
                    darkText = !isOpen,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(home.notes, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                if (home.acceptsSmall) MiniTag("Small")
                if (home.acceptsMedium) MiniTag("Medium")
                if (home.acceptsLarge) MiniTag("Large")
                if (home.acceptsMedicalNeeds) MiniTag("Medical care")
                if (home.hasTransport) MiniTag("Transport")
            }
            if (canEdit) {
                Spacer(Modifier.height(12.dp))
                if (home.status == HomeStatus.AVAILABLE) {
                    OutlinedButton(
                        enabled = !busy,
                        onClick = onToggle,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Pause availability") }
                } else {
                    Button(
                        enabled = !busy,
                        onClick = onToggle,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Mark available") }
                }
            }
        }
    }
}

private const val MIN_LATITUDE = 37.64
private const val MAX_LATITUDE = 37.91
private const val MIN_LONGITUDE = -122.53
private const val MAX_LONGITUDE = -122.20
