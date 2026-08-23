package org.dogathon.fosterflow.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.dogathon.fosterflow.domain.ContactPreference
import org.dogathon.fosterflow.domain.ProfileUpdateRequest
import org.dogathon.fosterflow.ui.theme.Forest
import org.dogathon.fosterflow.ui.theme.Mint

/**
 * Editable foster profile form.
 *
 * [profile] is deliberately the same request object accepted by the repository so the screen
 * remains stateless from the ViewModel's point of view. Persisting or validating ownership stays
 * outside this UI layer.
 */
@Composable
fun ProfileScreen(
    email: String,
    profile: ProfileUpdateRequest,
    busy: Boolean,
    onSave: (ProfileUpdateRequest) -> Unit,
) {
    var draft by rememberSaveable(profile, stateSaver = ProfileUpdateRequestSaver) {
        mutableStateOf(profile)
    }

    val selectedAtLeastOneSize = draft.acceptsSmall || draft.acceptsMedium || draft.acceptsLarge
    val phoneRequired = draft.preferredContact == ContactPreference.PHONE ||
        draft.preferredContact == ContactPreference.TEXT
    val validPhone = !phoneRequired || draft.phone.count(Char::isDigit) >= 7
    val canSave = !busy && draft.displayName.isNotBlank() && selectedAtLeastOneSize && validPhone

    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeading(
                title = "My profile",
                subtitle = "Tell the shelter what kind of support works for your household",
            )
        }

        item {
            Surface(color = Forest, shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        "Your foster preferences",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        "These details improve future matches. If a change affects a pet already in your care, FosterFlow adds a review note to your shelter thread. Only the rescue team sees your contact information.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = .82f),
                    )
                }
            }
        }

        item {
            ProfileSectionCard("Contact") {
                OutlinedTextField(
                    value = draft.displayName,
                    onValueChange = { draft = draft.copy(displayName = it.take(80)) },
                    label = { Text("Display name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Account email") },
                    supportingText = { Text("Change of email requires shelter support") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = draft.phone,
                    onValueChange = { value ->
                        draft = draft.copy(phone = value.filter { it.isDigit() || it in "+-() " }.take(24))
                    },
                    label = { Text("Phone (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    isError = !validPhone,
                    supportingText = if (!validPhone) {
                        { Text("Add a valid phone number for calls or texts") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Preferred contact", fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ContactPreference.entries.forEach { preference ->
                        ChoiceChip(
                            label = preference.displayLabel(),
                            selected = draft.preferredContact == preference,
                            onClick = { draft = draft.copy(preferredContact = preference) },
                        )
                    }
                }
            }
        }

        item {
            ProfileSectionCard("About your fostering") {
                OutlinedTextField(
                    value = draft.bio,
                    onValueChange = { draft = draft.copy(bio = it.take(500)) },
                    label = { Text("Short bio") },
                    placeholder = { Text("Your routine, home environment, and what makes fostering a good fit") },
                    supportingText = { Text("${draft.bio.length}/500") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Fostering experience", fontWeight = FontWeight.Bold)
                        Text(
                            "Years caring for foster or rescue pets",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                    TextButton(
                        onClick = {
                            draft = draft.copy(experienceYears = (draft.experienceYears - 1).coerceAtLeast(0))
                        },
                    ) { Text("−") }
                    Surface(color = Mint, shape = RoundedCornerShape(12.dp)) {
                        Text(
                            draft.experienceYears.toString(),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            color = Forest,
                            fontWeight = FontWeight.Black,
                        )
                    }
                    TextButton(
                        onClick = {
                            draft = draft.copy(experienceYears = (draft.experienceYears + 1).coerceAtMost(60))
                        },
                    ) { Text("+") }
                }
                HorizontalDivider(color = Color(0xFFE8ECE9))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Emergency availability", fontWeight = FontWeight.Bold)
                        Text(
                            "The shelter may contact you about urgent, short-notice care",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                    Switch(
                        checked = draft.emergencyAvailability,
                        onCheckedChange = { draft = draft.copy(emergencyAvailability = it) },
                    )
                }
            }
        }

        item {
            ProfileSectionCard("Capacity and care") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Foster capacity", fontWeight = FontWeight.Bold)
                        Text(
                            "Maximum pets at one time",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                    TextButton(
                        onClick = { draft = draft.copy(maxPets = (draft.maxPets - 1).coerceAtLeast(1)) },
                    ) { Text("−") }
                    Surface(color = Mint, shape = RoundedCornerShape(12.dp)) {
                        Text(
                            draft.maxPets.toString(),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            color = Forest,
                            fontWeight = FontWeight.Black,
                        )
                    }
                    TextButton(
                        onClick = { draft = draft.copy(maxPets = (draft.maxPets + 1).coerceAtMost(5)) },
                    ) { Text("+") }
                }
                Text("Dog sizes", fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ChoiceChip("Small", draft.acceptsSmall) {
                        draft = draft.copy(acceptsSmall = !draft.acceptsSmall)
                    }
                    ChoiceChip("Medium", draft.acceptsMedium) {
                        draft = draft.copy(acceptsMedium = !draft.acceptsMedium)
                    }
                    ChoiceChip("Large", draft.acceptsLarge) {
                        draft = draft.copy(acceptsLarge = !draft.acceptsLarge)
                    }
                }
                if (!selectedAtLeastOneSize) {
                    Text(
                        "Choose at least one size.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Surface(color = Color(0xFFF7F9F7), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(10.dp)) {
                        LabeledCheckbox("I can support medical needs", draft.acceptsMedicalNeeds) {
                            draft = draft.copy(acceptsMedicalNeeds = it)
                        }
                        LabeledCheckbox("Resident dog(s)", draft.hasResidentDogs) {
                            draft = draft.copy(hasResidentDogs = it)
                        }
                        LabeledCheckbox("Resident cat(s)", draft.hasResidentCats) {
                            draft = draft.copy(hasResidentCats = it)
                        }
                        LabeledCheckbox("Children in household", draft.hasChildren) {
                            draft = draft.copy(hasChildren = it)
                        }
                        LabeledCheckbox("I have transport", draft.hasTransport) {
                            draft = draft.copy(hasTransport = it)
                        }
                    }
                }
            }
        }

        item {
            Button(
                enabled = canSave,
                onClick = { onSave(draft.copy(displayName = draft.displayName.trim(), bio = draft.bio.trim())) },
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 15.dp),
            ) {
                Text(if (busy) "Saving…" else "Save profile", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private val ProfileUpdateRequestSaver = listSaver<ProfileUpdateRequest, Any>(
    save = { profile ->
        listOf(
            profile.displayName,
            profile.phone,
            profile.preferredContact.name,
            profile.bio,
            profile.experienceYears,
            profile.emergencyAvailability,
            profile.maxPets,
            profile.acceptsSmall,
            profile.acceptsMedium,
            profile.acceptsLarge,
            profile.acceptsMedicalNeeds,
            profile.hasResidentDogs,
            profile.hasResidentCats,
            profile.hasChildren,
            profile.hasTransport,
        )
    },
    restore = { saved ->
        ProfileUpdateRequest(
            displayName = saved[0] as String,
            phone = saved[1] as String,
            preferredContact = ContactPreference.valueOf(saved[2] as String),
            bio = saved[3] as String,
            experienceYears = saved[4] as Int,
            emergencyAvailability = saved[5] as Boolean,
            maxPets = saved[6] as Int,
            acceptsSmall = saved[7] as Boolean,
            acceptsMedium = saved[8] as Boolean,
            acceptsLarge = saved[9] as Boolean,
            acceptsMedicalNeeds = saved[10] as Boolean,
            hasResidentDogs = saved[11] as Boolean,
            hasResidentCats = saved[12] as Boolean,
            hasChildren = saved[13] as Boolean,
            hasTransport = saved[14] as Boolean,
        )
    },
)

@Composable
private fun ProfileSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(color = Color.White, shape = RoundedCornerShape(22.dp), shadowElevation = 1.dp) {
        Column(
            modifier = Modifier.padding(17.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = Forest)
            content()
        }
    }
}

private fun ContactPreference.displayLabel(): String = when (this) {
    ContactPreference.IN_APP -> "In app"
    ContactPreference.PHONE -> "Phone call"
    ContactPreference.TEXT -> "Text"
    ContactPreference.EMAIL -> "Email"
}
