package org.dogathon.fosterflow.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.dogathon.fosterflow.domain.AppSnapshot
import org.dogathon.fosterflow.domain.FosterHome
import org.dogathon.fosterflow.domain.MatchResult
import org.dogathon.fosterflow.domain.Pet
import org.dogathon.fosterflow.ui.theme.Amber
import org.dogathon.fosterflow.ui.theme.Forest
import org.dogathon.fosterflow.ui.theme.Leaf

@Composable
fun MatchesScreen(
    pet: Pet?,
    matches: List<MatchResult>,
    snapshot: AppSnapshot,
    busy: Boolean,
    onBack: () -> Unit,
    onPlace: (String) -> Unit,
) {
    var confirmHome by remember { mutableStateOf<FosterHome?>(null) }

    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onBack) { Text("← Back") }
                Column(Modifier.padding(start = 12.dp)) {
                    Text("Foster matches", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = Forest)
                    Text(
                        if (pet == null) "No pet selected" else "Ranked, explainable matches for ${pet.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
            }
        }

        if (pet != null) {
            item {
                Surface(color = Forest, shape = RoundedCornerShape(24.dp)) {
                    Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("🐕", style = MaterialTheme.typography.displaySmall)
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text(pet.name, color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                            Text(
                                "${pet.breed} · ${pet.size.name.lowercase()} · ${pet.medicalLevel.name.lowercase()} care",
                                color = Color.White.copy(alpha = .8f),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        if (pet.urgent) StatusPill("URGENT", Amber, darkText = true)
                    }
                }
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(Modifier.padding(15.dp)) {
                    Text("How ranking works", fontWeight = FontWeight.Bold, color = Forest)
                    Text(
                        "Hard safety constraints are checked first. Compatible homes are then ranked by distance, capacity, care skills, and transport.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Forest,
                    )
                }
            }
        }

        if (matches.isEmpty()) {
            item {
                EmptyState(
                    symbol = "🔎",
                    title = "No safe match yet",
                    body = "Try adding or reopening a foster home with compatible capacity and household needs.",
                )
            }
        } else {
            item { SectionHeading("${matches.size} compatible homes", "Rescue staff make the final placement decision") }
            items(matches.size, key = { matches[it].home.id }) { index ->
                val match = matches[index]
                MatchCard(
                    result = match,
                    rank = index + 1,
                    remainingCapacity = snapshot.remainingCapacity(match.home),
                    onPlace = { confirmHome = match.home },
                )
            }
        }
    }

    val home = confirmHome
    if (home != null && pet != null) {
        AlertDialog(
            onDismissRequest = { confirmHome = null },
            title = { Text("Confirm foster placement") },
            text = {
                Text(
                    "Place ${pet.name} with ${home.displayName}? This will mark the pet as placed and use one foster spot.",
                )
            },
            dismissButton = { TextButton(onClick = { confirmHome = null }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    enabled = !busy,
                    onClick = {
                        onPlace(home.id)
                        confirmHome = null
                    },
                ) { Text("Confirm placement") }
            },
        )
    }
}

@Composable
private fun MatchCard(
    result: MatchResult,
    rank: Int,
    remainingCapacity: Int,
    onPlace: () -> Unit,
) {
    Surface(color = Color.White, shape = RoundedCornerShape(22.dp), shadowElevation = 1.dp) {
        Column(Modifier.padding(17.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = if (rank == 1) Amber else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("#$rank", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                        Text("${result.score}/100", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = Forest)
                    }
                }
                Column(Modifier.weight(1f).padding(start = 13.dp)) {
                    Text(result.home.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = Forest)
                    Text(
                        "${result.home.city}, ${result.home.postalCode.take(3)}•• · %.1f mi".format(result.distanceMiles),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
                StatusPill("$remainingCapacity OPEN", Leaf)
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                result.reasons.forEach { MiniTag(it) }
            }
            Spacer(Modifier.height(14.dp))
            Button(onClick = onPlace, modifier = Modifier.fillMaxWidth()) { Text("Place with this home") }
        }
    }
}
