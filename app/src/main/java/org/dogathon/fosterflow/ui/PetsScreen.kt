package org.dogathon.fosterflow.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.dogathon.fosterflow.domain.AppSnapshot
import org.dogathon.fosterflow.domain.MedicalLevel
import org.dogathon.fosterflow.domain.NewPetRequest
import org.dogathon.fosterflow.domain.Pet
import org.dogathon.fosterflow.domain.PetSize
import org.dogathon.fosterflow.domain.PetStatus
import org.dogathon.fosterflow.ui.theme.Cream
import org.dogathon.fosterflow.ui.theme.Forest

private enum class PetFilter { WAITING, ALL, PLACED }

@Composable
fun PetsScreen(
    snapshot: AppSnapshot,
    onFindMatch: (Pet) -> Unit,
    onViewPet: (Pet) -> Unit,
    onAddPet: (NewPetRequest) -> Unit,
    canCoordinate: Boolean,
    busy: Boolean,
) {
    var filter by remember { mutableStateOf(PetFilter.WAITING) }
    var showAddDialog by remember { mutableStateOf(false) }
    val pets = snapshot.pets.filter {
        when (filter) {
            PetFilter.WAITING -> it.status == PetStatus.NEEDS_FOSTER
            PetFilter.PLACED -> it.status == PetStatus.PLACED
            PetFilter.ALL -> true
        }
    }

    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeading(
                title = "Rescue pets",
                subtitle = "Fictional demo data · ${snapshot.waitingPets} need foster care",
                action = if (canCoordinate) "+ Add pet" else null,
                onAction = if (canCoordinate) ({ showAddDialog = true }) else null,
            )
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ChoiceChip("Waiting", filter == PetFilter.WAITING) { filter = PetFilter.WAITING }
                ChoiceChip("All pets", filter == PetFilter.ALL) { filter = PetFilter.ALL }
                ChoiceChip("Placed", filter == PetFilter.PLACED) { filter = PetFilter.PLACED }
            }
        }
        if (pets.isEmpty()) {
            item { EmptyState("🐾", "Nothing here yet", "Try a different filter or add a rescue pet.") }
        } else {
            items(pets.size, key = { pets[it].id }) { index ->
                PetCard(
                    pet = pets[index],
                    onFindMatch = if (canCoordinate && !busy) ({ onFindMatch(pets[index]) }) else null,
                    onViewDetails = { onViewPet(pets[index]) },
                )
            }
        }
    }

    if (showAddDialog && canCoordinate) {
        AddPetDialog(
            onDismiss = { showAddDialog = false },
            onAdd = {
                onAddPet(it)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun AddPetDialog(onDismiss: () -> Unit, onAdd: (NewPetRequest) -> Unit) {
    var name by remember { mutableStateOf("") }
    var breed by remember { mutableStateOf("") }
    var ageMonths by remember { mutableStateOf("24") }
    var size by remember { mutableStateOf(PetSize.MEDIUM) }
    var medical by remember { mutableStateOf(MedicalLevel.NONE) }
    var dogFriendly by remember { mutableStateOf(true) }
    var catFriendly by remember { mutableStateOf(true) }
    var childFriendly by remember { mutableStateOf(true) }
    var urgent by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().padding(16.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth().heightIn(max = 760.dp),
                color = Cream,
                shape = RoundedCornerShape(26.dp),
                shadowElevation = 10.dp,
            ) {
                androidx.compose.foundation.lazy.LazyColumn(
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item { SectionHeading("Add a rescue pet", "Create a fictional record for the demo") }
                    item {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Pet name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = breed,
                            onValueChange = { breed = it },
                            label = { Text("Breed or mix") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = ageMonths,
                            onValueChange = { ageMonths = it.filter { character -> character.isDigit() }.take(3) },
                            label = { Text("Age in months") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    item {
                        Text("Size", fontWeight = FontWeight.Bold, color = Forest)
                        Row(
                            modifier = Modifier.padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PetSize.entries.forEach { option ->
                                ChoiceChip(option.name.lowercase().replaceFirstChar(Char::uppercase), size == option) {
                                    size = option
                                }
                            }
                        }
                    }
                    item {
                        Text("Care needs", fontWeight = FontWeight.Bold, color = Forest)
                        Row(
                            modifier = Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MedicalLevel.entries.forEach { option ->
                                ChoiceChip(
                                    option.name.lowercase().replace('_', ' ').replaceFirstChar(Char::uppercase),
                                    medical == option,
                                ) { medical = option }
                            }
                        }
                    }
                    item {
                        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.padding(12.dp)) {
                                LabeledCheckbox("Dog friendly", dogFriendly) { dogFriendly = it }
                                LabeledCheckbox("Cat friendly", catFriendly) { catFriendly = it }
                                LabeledCheckbox("Child friendly", childFriendly) { childFriendly = it }
                                LabeledCheckbox("Urgent placement", urgent) { urgent = it }
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Notes") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                            Button(
                                enabled = name.isNotBlank() && breed.isNotBlank(),
                                onClick = {
                                    onAdd(
                                        NewPetRequest(
                                            name = name,
                                            breed = breed,
                                            ageMonths = ageMonths.toIntOrNull() ?: 0,
                                            size = size,
                                            medicalLevel = medical,
                                            dogFriendly = dogFriendly,
                                            catFriendly = catFriendly,
                                            childFriendly = childFriendly,
                                            urgent = urgent,
                                            notes = notes,
                                        ),
                                    )
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text("Add pet") }
                        }
                    }
                    item { Spacer(Modifier.height(6.dp)) }
                }
            }
        }
    }
}
