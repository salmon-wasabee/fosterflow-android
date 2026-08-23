package org.dogathon.fosterflow.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.FileProvider
import org.dogathon.fosterflow.R
import org.dogathon.fosterflow.domain.Pet
import java.io.File

@DrawableRes
fun petPhotoResource(photoResourceName: String): Int? = when (photoResourceName) {
    "pet_milo" -> R.drawable.pet_milo
    "pet_luna" -> R.drawable.pet_luna
    "pet_pepper" -> R.drawable.pet_pepper
    "pet_teddy" -> R.drawable.pet_teddy
    "pet_daisy" -> R.drawable.pet_daisy
    else -> null
}

@Composable
fun PetPhoto(
    pet: Pet,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val resource = petPhotoResource(pet.photoResourceName)
    if (resource == null) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = "🐕",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Black,
            )
        }
    } else {
        Image(
            painter = painterResource(resource),
            contentDescription = "Fictional sample photo of ${pet.name}",
            modifier = modifier.fillMaxSize(),
            contentScale = contentScale,
        )
    }
}

enum class MedicalDocumentOpenResult { OPENED, NO_VIEWER, FAILED }

fun openMedicalDocument(context: Context, documentName: String): MedicalDocumentOpenResult {
    val safeName = when (documentName) {
        "luna_medication_plan.pdf",
        "pepper_wellness_summary.pdf",
        "milo_intake_exam.pdf",
        -> documentName
        else -> return MedicalDocumentOpenResult.FAILED
    }

    return try {
        val directory = File(context.cacheDir, "medical_documents").apply { mkdirs() }
        val output = File(directory, safeName)
        context.assets.open("medical/$safeName").use { input ->
            output.outputStream().use(input::copyTo)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.files",
            output,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
        MedicalDocumentOpenResult.OPENED
    } catch (_: ActivityNotFoundException) {
        MedicalDocumentOpenResult.NO_VIEWER
    } catch (_: Exception) {
        MedicalDocumentOpenResult.FAILED
    }
}
