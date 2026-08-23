package org.dogathon.fosterflow.ui

import android.widget.Toast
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.dogathon.fosterflow.domain.MedicalRecord
import org.dogathon.fosterflow.domain.MedicalRecordStatus
import org.dogathon.fosterflow.domain.Pet
import org.dogathon.fosterflow.domain.PetStatus
import org.dogathon.fosterflow.ui.theme.Amber
import org.dogathon.fosterflow.ui.theme.Forest
import org.dogathon.fosterflow.ui.theme.Leaf
import java.text.DateFormat
import java.util.Date

@Composable
fun PetDetailScreen(
    pet: Pet?,
    medicalRecords: List<MedicalRecord>,
    canCoordinate: Boolean,
    canReadMedicalRecords: Boolean,
    busy: Boolean,
    onBack: () -> Unit,
    onFindMatch: (Pet) -> Unit,
) {
    val context = LocalContext.current
    if (pet == null) {
        EmptyState("🐾", "Pet not found", "Return to the pet list and choose another profile.")
        return
    }

    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            OutlinedButton(onClick = onBack) { Text("← Back") }
        }
        item {
            Surface(color = Color.White, shape = RoundedCornerShape(26.dp), shadowElevation = 1.dp) {
                Column {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(270.dp)
                            .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)),
                    ) {
                        PetPhoto(pet = pet, modifier = Modifier.fillMaxSize())
                    }
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                pet.name,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black,
                                color = Forest,
                            )
                            StatusPill(
                                if (pet.status == PetStatus.PLACED) "PLACED" else "NEEDS FOSTER",
                                if (pet.status == PetStatus.PLACED) Leaf else Amber,
                                darkText = pet.status != PetStatus.PLACED,
                            )
                        }
                        Text(
                            "${pet.breed} · ${pet.ageMonths / 12} yr ${pet.ageMonths % 12} mo",
                            color = MaterialTheme.colorScheme.outline,
                        )
                        Text(pet.notes)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            MiniTag(pet.size.name.lowercase().replaceFirstChar(Char::uppercase))
                            MiniTag("${pet.medicalLevel.name.lowercase().replaceFirstChar(Char::uppercase)} care")
                            if (pet.dogFriendly) MiniTag("Dog friendly")
                            if (pet.catFriendly) MiniTag("Cat friendly")
                            if (pet.childFriendly) MiniTag("Kid friendly")
                        }
                        if (canCoordinate && pet.status == PetStatus.NEEDS_FOSTER) {
                            Button(
                                enabled = !busy,
                                onClick = { onFindMatch(pet) },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("Find a foster match") }
                        }
                    }
                }
            }
        }

        item {
            SectionHeading(
                title = "Medical records",
                subtitle = "Fictional samples for demonstrating document handoff",
            )
        }
        if (!canReadMedicalRecords) {
            item {
                EmptyState(
                    symbol = "🔒",
                    title = "Placement access required",
                    body = "Fosters can view medical documents only for pets currently placed in their home.",
                )
            }
        } else if (medicalRecords.isEmpty()) {
            item {
                EmptyState("🩺", "No sample records", "No medical attachment is stored for this fictional pet.")
            }
        } else {
            items(medicalRecords.size, key = { medicalRecords[it].id }) { index ->
                val record = medicalRecords[index]
                Surface(color = Color.White, shape = RoundedCornerShape(22.dp), shadowElevation = 1.dp) {
                    Column(
                        modifier = Modifier.padding(17.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                record.title,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = Forest,
                            )
                            StatusPill(
                                record.status.name,
                                if (record.status == MedicalRecordStatus.DUE) Amber else Leaf,
                                darkText = record.status == MedicalRecordStatus.DUE,
                            )
                        }
                        Text(
                            "${record.clinic} · ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(record.occurredAt))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                        )
                        Text(record.summary)
                        if (record.documentName.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    when (openMedicalDocument(context, record.documentName)) {
                                        MedicalDocumentOpenResult.OPENED -> Unit
                                        MedicalDocumentOpenResult.NO_VIEWER -> Toast.makeText(
                                                context,
                                                "Install a PDF viewer to open this sample document.",
                                                Toast.LENGTH_LONG,
                                            ).show()
                                        MedicalDocumentOpenResult.FAILED -> Toast.makeText(
                                                context,
                                                "The sample document could not be prepared.",
                                                Toast.LENGTH_LONG,
                                            ).show()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("Open fictional sample PDF") }
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(2.dp))
            Text(
                "Sample photos and records are generated fictional demo assets. Do not use them for real veterinary care.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
            )
        }
    }
}
