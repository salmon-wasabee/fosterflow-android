package org.dogathon.fosterflow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.dogathon.fosterflow.domain.PetStatus
import org.dogathon.fosterflow.domain.UserRole
import androidx.activity.compose.BackHandler
import org.dogathon.fosterflow.ui.theme.Amber
import org.dogathon.fosterflow.ui.theme.Cream
import org.dogathon.fosterflow.ui.theme.Forest
import org.dogathon.fosterflow.ui.theme.Leaf

@Composable
fun FosterFlowApp(viewModel: AppViewModel) {
    val state = viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.error, state.message) {
        val feedback = state.error ?: state.message
        if (feedback != null) {
            snackbarHostState.showSnackbar(feedback)
            viewModel.dismissFeedback()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream),
    ) {
        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Forest)
            }
            state.account == null -> AuthScreen(
                busy = state.actionInProgress,
                onLogin = viewModel::login,
                onSignUp = viewModel::signUp,
            )
            else -> AppShell(state = state, viewModel = viewModel)
        }

        if (state.actionInProgress) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                color = Leaf,
            )
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
        )
    }
}

@Composable
private fun AppShell(state: AppUiState, viewModel: AppViewModel) {
    val isCoordinator = state.account?.role == UserRole.COORDINATOR
    BackHandler(enabled = state.screen == AppScreen.MATCHES) {
        viewModel.navigate(AppScreen.PETS)
    }
    Scaffold(
        containerColor = Cream,
        topBar = {
            AppHeader(
                name = state.account?.name.orEmpty(),
                role = state.account?.role?.name.orEmpty(),
                onLogout = viewModel::logout,
            )
        },
        bottomBar = {
            if (state.screen != AppScreen.MATCHES) {
                AppNavigation(
                    current = state.screen,
                    isCoordinator = isCoordinator,
                    onNavigate = viewModel::navigate,
                )
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (state.screen) {
                AppScreen.DASHBOARD -> DashboardScreen(
                    state = state,
                    onFindMatch = viewModel::findMatches,
                    onNavigate = viewModel::navigate,
                    canCoordinate = isCoordinator,
                    busy = state.actionInProgress,
                    onResetDemo = viewModel::resetDemo,
                )
                AppScreen.PETS -> PetsScreen(
                    snapshot = state.snapshot,
                    onFindMatch = viewModel::findMatches,
                    onAddPet = viewModel::addPet,
                    canCoordinate = isCoordinator,
                    busy = state.actionInProgress,
                )
                AppScreen.HOMES -> FosterHomesScreen(
                    snapshot = state.snapshot,
                    accountId = state.account?.id.orEmpty(),
                    canManageAll = isCoordinator,
                    busy = state.actionInProgress,
                    onToggleAvailability = viewModel::toggleHomeAvailability,
                )
                AppScreen.PLACEMENTS -> PlacementsScreen(
                    snapshot = state.snapshot,
                    accountId = state.account?.id.orEmpty(),
                    canComplete = isCoordinator,
                    busy = state.actionInProgress,
                    onComplete = viewModel::completePlacement,
                )
                AppScreen.MATCHES -> if (isCoordinator) {
                    MatchesScreen(
                        pet = state.selectedPet,
                        matches = state.matches,
                        snapshot = state.snapshot,
                        busy = state.actionInProgress,
                        onBack = { viewModel.navigate(AppScreen.PETS) },
                        onPlace = viewModel::placePet,
                    )
                } else {
                    DashboardScreen(
                        state = state,
                        onFindMatch = viewModel::findMatches,
                        onNavigate = viewModel::navigate,
                        canCoordinate = false,
                        busy = state.actionInProgress,
                        onResetDemo = viewModel::resetDemo,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppHeader(name: String, role: String, onLogout: () -> Unit) {
    Surface(color = Color.White, shadowElevation = 1.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = Forest,
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("🐾", modifier = Modifier.padding(9.dp))
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp),
                ) {
                    Text(
                        "FosterFlow",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = Forest,
                    )
                    Text(
                        "${name.substringBefore(' ')} · ${role.lowercase().replaceFirstChar(Char::uppercase)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
                TextButton(onClick = onLogout) { Text("Sign out") }
            }
            HorizontalDivider(color = Color(0xFFF0E8DC))
        }
    }
}

@Composable
private fun AppNavigation(
    current: AppScreen,
    isCoordinator: Boolean,
    onNavigate: (AppScreen) -> Unit,
) {
    val items = listOf(
        Triple(AppScreen.DASHBOARD, "⌂", "Home"),
        Triple(AppScreen.PETS, "🐕", "Pets"),
        Triple(AppScreen.HOMES, "⌖", if (isCoordinator) "Homes" else "My home"),
        Triple(AppScreen.PLACEMENTS, "↔", if (isCoordinator) "Placed" else "My care"),
    )
    NavigationBar(containerColor = Color.White, tonalElevation = 4.dp) {
        items.forEach { (screen, symbol, label) ->
            NavigationBarItem(
                selected = current == screen,
                onClick = { onNavigate(screen) },
                icon = { Text(symbol, style = MaterialTheme.typography.titleMedium) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun DashboardScreen(
    state: AppUiState,
    onFindMatch: (org.dogathon.fosterflow.domain.Pet) -> Unit,
    onNavigate: (AppScreen) -> Unit,
    canCoordinate: Boolean,
    busy: Boolean,
    onResetDemo: () -> Unit,
) {
    var confirmReset by remember { mutableStateOf(false) }
    val snapshot = state.snapshot
    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Surface(
                color = Forest,
                shape = RoundedCornerShape(26.dp),
            ) {
                Column(Modifier.padding(22.dp)) {
                    StatusPill(text = "CURRENT RECORDED CAPACITY", color = Amber, darkText = true)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "Every open home can change a dog's next chapter.",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Match rescue needs with recorded availability—without collecting street addresses.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = .8f),
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashboardStat("${snapshot.waitingPets}", "waiting", "🐕", Modifier.weight(1f))
                DashboardStat("${snapshot.availableHomes}", "homes", "⌂", Modifier.weight(1f))
                DashboardStat("${snapshot.activePlacements}", "active", "✓", Modifier.weight(1f))
            }
        }

        if (canCoordinate) {
            item {
                TextButton(
                    enabled = !busy,
                    onClick = { confirmReset = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("↺ Reset demo data") }
            }
        }

        item {
            SectionHeading(
                title = "Needs attention",
                subtitle = "Urgent pets ready for a foster match",
                action = "View all",
                onAction = { onNavigate(AppScreen.PETS) },
            )
        }

        val urgentPets = snapshot.pets.filter {
            it.urgent && it.status == PetStatus.NEEDS_FOSTER
        }.take(2)
        if (urgentPets.isEmpty()) {
            item { EmptyState("🎉", "No urgent pets", "All urgent cases currently have a placement.") }
        } else {
            items(urgentPets.size) { index ->
                PetCard(
                    pet = urgentPets[index],
                    onFindMatch = if (canCoordinate && !busy) {
                        { onFindMatch(urgentPets[index]) }
                    } else {
                        null
                    },
                )
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(22.dp),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("🔒", style = MaterialTheme.typography.headlineSmall)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text("Privacy-conscious location display", fontWeight = FontWeight.Bold, color = Forest)
                        Text(
                            "This demo shows city, masked ZIP code, and approximate distance—not street addresses.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Button(onClick = { onNavigate(AppScreen.HOMES) }) { Text("Map") }
                }
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset demo data?") },
            text = { Text("This restores the fictional pets and foster homes and removes locally created demo accounts. The coordinator login is kept.") },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        confirmReset = false
                        onResetDemo()
                    },
                ) { Text("Reset") }
            },
        )
    }
}

@Composable
private fun DashboardStat(value: String, label: String, symbol: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = Color.White,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 1.dp,
    ) {
        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(symbol)
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = Forest)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
        }
    }
}
