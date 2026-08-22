package org.dogathon.fosterflow.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.dogathon.fosterflow.domain.AppSnapshot
import org.dogathon.fosterflow.domain.Placement
import org.dogathon.fosterflow.domain.PlacementStatus
import org.dogathon.fosterflow.ui.theme.Forest
import org.dogathon.fosterflow.ui.theme.Leaf
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PlacementsScreen(
    snapshot: AppSnapshot,
    accountId: String,
    canComplete: Boolean,
    busy: Boolean,
    onComplete: (String) -> Unit,
) {
    val visiblePlacements = if (canComplete) {
        snapshot.placements
    } else {
        snapshot.placements.filter { placement ->
            snapshot.fosterHomes.firstOrNull { it.id == placement.fosterHomeId }?.ownerAccountId == accountId
        }
    }
    val active = visiblePlacements.filter { it.status == PlacementStatus.ACTIVE }
    val history = visiblePlacements.filter { it.status == PlacementStatus.COMPLETED }

    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeading(
                title = "Active placements",
                subtitle = "${active.size} pets are currently in foster care",
            )
        }
        if (active.isEmpty()) {
            item {
                EmptyState(
                    symbol = "🏡",
                    title = "No active placements",
                    body = if (canComplete) {
                        "Find a match from the Pets tab to complete the demo workflow."
                    } else {
                        "No pets are currently placed with your foster home."
                    },
                )
            }
        } else {
            items(active.size, key = { active[it].id }) { index ->
                PlacementCard(
                    active[index],
                    snapshot,
                    active = true,
                    canComplete = canComplete && !busy,
                    onComplete = { onComplete(active[index].id) },
                )
            }
        }

        if (history.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeading("Placement history", "Completed demo placements")
            }
            items(history.size, key = { history[it].id }) { index ->
                PlacementCard(history[index], snapshot, active = false, canComplete = false, onComplete = {})
            }
        }
    }
}

@Composable
private fun PlacementCard(
    placement: Placement,
    snapshot: AppSnapshot,
    active: Boolean,
    canComplete: Boolean,
    onComplete: () -> Unit,
) {
    val pet = snapshot.pets.firstOrNull { it.id == placement.petId }
    val home = snapshot.fosterHomes.firstOrNull { it.id == placement.fosterHomeId }

    Surface(color = Color.White, shape = RoundedCornerShape(22.dp), shadowElevation = 1.dp) {
        Column(Modifier.padding(17.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(16.dp),
                ) { Text("🏡", modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.headlineSmall) }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(
                        "${pet?.name ?: "Pet"} → ${home?.displayName ?: "Foster home"}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = Forest,
                    )
                    Text(
                        "Started ${formatDate(placement.startedAt)} · ${home?.city.orEmpty()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
                StatusPill(if (active) "ACTIVE" else "DONE", Leaf)
            }
            if (active) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "Placement is using one of ${home?.maxPets ?: 1} foster spots. Ending it returns the pet to the matching queue for this demo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
                if (canComplete) {
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onComplete, modifier = Modifier.fillMaxWidth()) { Text("End placement") }
                }
            }
        }
    }
}

private fun formatDate(timestamp: Long): String =
    SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(timestamp))
