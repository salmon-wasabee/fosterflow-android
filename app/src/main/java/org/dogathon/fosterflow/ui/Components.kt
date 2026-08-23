package org.dogathon.fosterflow.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.dogathon.fosterflow.domain.MedicalLevel
import org.dogathon.fosterflow.domain.Pet
import org.dogathon.fosterflow.domain.PetSize
import org.dogathon.fosterflow.domain.PetStatus
import org.dogathon.fosterflow.ui.theme.Amber
import org.dogathon.fosterflow.ui.theme.Coral
import org.dogathon.fosterflow.ui.theme.Forest
import org.dogathon.fosterflow.ui.theme.Leaf

@Composable
fun StatusPill(text: String, color: Color, darkText: Boolean = false) {
    Surface(color = color, shape = RoundedCornerShape(50)) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Black,
            color = if (darkText) Forest else Color.White,
        )
    }
}

@Composable
fun SectionHeading(
    title: String,
    subtitle: String? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = Forest)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
        }
        if (action != null && onAction != null) TextButton(onClick = onAction) { Text(action) }
    }
}

@Composable
fun PetCard(
    pet: Pet,
    onFindMatch: (() -> Unit)? = null,
    onViewDetails: (() -> Unit)? = null,
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 1.dp,
    ) {
        Column(Modifier.padding(17.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = when (pet.size) {
                        PetSize.SMALL -> Color(0xFFFFE8B5)
                        PetSize.MEDIUM -> Color(0xFFDDF1E6)
                        PetSize.LARGE -> Color(0xFFDDE9F8)
                    },
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    PetPhoto(pet = pet, modifier = Modifier.fillMaxWidth())
                }
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            pet.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = Forest,
                        )
                        if (pet.urgent && pet.status == PetStatus.NEEDS_FOSTER) {
                            StatusPill("URGENT", Coral)
                        }
                    }
                    Text(
                        "${pet.breed} · ${ageLabel(pet.ageMonths)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                StatusPill(
                    text = if (pet.status == PetStatus.PLACED) "PLACED" else "OPEN",
                    color = if (pet.status == PetStatus.PLACED) Leaf else Amber,
                    darkText = pet.status != PetStatus.PLACED,
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(pet.notes, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                MiniTag(pet.size.name.lowercase().replaceFirstChar(Char::uppercase))
                if (pet.medicalLevel == MedicalLevel.SPECIAL) MiniTag("Medical care")
                if (pet.dogFriendly) MiniTag("Dog friendly")
                if (pet.catFriendly) MiniTag("Cat friendly")
                if (pet.childFriendly) MiniTag("Kid friendly")
            }
            if (onViewDetails != null) {
                Spacer(Modifier.height(14.dp))
                OutlinedButton(onClick = onViewDetails, modifier = Modifier.fillMaxWidth()) {
                    Text("View profile & records")
                }
            }
            if (pet.status == PetStatus.NEEDS_FOSTER && onFindMatch != null) {
                Spacer(Modifier.height(if (onViewDetails == null) 14.dp else 8.dp))
                Button(onClick = onFindMatch, modifier = Modifier.fillMaxWidth()) {
                    Text("Find a foster match")
                }
            }
        }
    }
}

@Composable
fun MiniTag(text: String, color: Color = Color(0xFFF1F5F2)) {
    Surface(color = color, shape = RoundedCornerShape(50)) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelSmall,
            color = Forest,
        )
    }
}

@Composable
fun EmptyState(symbol: String, title: String, body: String) {
    Surface(color = Color.White, shape = RoundedCornerShape(22.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(symbol, style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Forest)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.White,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, if (selected) Forest else Color(0xFFD6DED9)),
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = Forest,
        )
    }
}

@Composable
fun LabeledCheckbox(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun PrimaryOrOutlineButton(
    primary: Boolean,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (primary) Button(onClick = onClick, modifier = modifier) { Text(text) }
    else OutlinedButton(onClick = onClick, modifier = modifier) { Text(text) }
}

private fun ageLabel(months: Int): String = when {
    months < 12 -> "$months mo"
    months % 12 == 0 -> "${months / 12} yr"
    else -> "${months / 12} yr ${months % 12} mo"
}
