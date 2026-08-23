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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.dogathon.fosterflow.domain.AppSnapshot
import org.dogathon.fosterflow.domain.ContactPreference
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
            item { GoogleFosterMap(snapshot, visibleHomes) }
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
            Text(home.bio.ifBlank { home.notes }, style = MaterialTheme.typography.bodyMedium)
            if (home.bio.isNotBlank() && home.notes.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    home.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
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
                if (home.experienceYears > 0) MiniTag("${home.experienceYears} yrs experience")
                if (home.emergencyAvailability) MiniTag("Urgent availability")
            }
            if (home.preferredContact != ContactPreference.IN_APP || home.phone.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    buildString {
                        append("Preferred contact: ")
                        append(
                            when (home.preferredContact) {
                                ContactPreference.IN_APP -> "in-app message"
                                ContactPreference.PHONE -> "phone call"
                                ContactPreference.TEXT -> "text message"
                                ContactPreference.EMAIL -> "account email"
                            },
                        )
                        if (home.phone.isNotBlank()) append(" · ${home.phone}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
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
