package com.etzitomx.app.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

/**
 * Opens Android's system photo picker without requesting broad media-library access.
 * The caller receives a content URI and decides when to read/upload it.
 */
@Composable
fun ProfilePhotoPickerButton(
    enabled: Boolean = true,
    onPhotoSelected: (Uri) -> Unit
) {
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPhotoSelected(uri)
    }

    Button(
        enabled = enabled,
        onClick = {
            picker.launch(
                PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        }
    ) {
        Text("Seleccionar fotografía")
    }
}
