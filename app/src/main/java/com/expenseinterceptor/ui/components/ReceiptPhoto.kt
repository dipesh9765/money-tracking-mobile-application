package com.expenseinterceptor.ui.components

import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.expenseinterceptor.data.receipts.Receipts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * A photo of the bill or a screenshot of the split: taken with the camera app or picked with the
 * system photo picker, shown, and removed.
 */
@Composable
fun ReceiptPhoto(photoPath: String?, onChange: (String?) -> Unit) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var pending by rememberSaveable { mutableStateOf<String?>(null) }
  val camera =
    rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
      val name = pending
      if (taken && name != null) onChange(name)
      pending = null
    }
  val gallery =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { picked ->
      if (picked != null) {
        scope.launch {
          val name = withContext(Dispatchers.IO) { Receipts.copyIn(context, picked) }
          if (name != null) onChange(name)
          else Toast.makeText(context, "Could not add that picture", Toast.LENGTH_SHORT).show()
        }
      }
    }
  val picture by
    produceState<Bitmap?>(null, photoPath) {
      value = photoPath?.let { withContext(Dispatchers.IO) { Receipts.thumbnail(context, it) } }
    }

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    val shown = picture
    if (shown != null && photoPath != null) {
      Image(
        bitmap = shown.asImageBitmap(),
        contentDescription = "Receipt photo, tap to open",
        contentScale = ContentScale.Crop,
        modifier =
          Modifier.fillMaxWidth().heightIn(max = 180.dp).clip(RoundedCornerShape(16.dp)).clickable {
            Receipts.view(context, photoPath)
          }
      )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(
        modifier = Modifier.weight(1f),
        onClick = {
          val name = Receipts.newName()
          pending = name
          try {
            camera.launch(Receipts.uri(context, name))
          } catch (_: ActivityNotFoundException) {
            pending = null
            Toast.makeText(context, "No camera app found", Toast.LENGTH_SHORT).show()
          }
        }
      ) {
        Text("Take photo")
      }
      OutlinedButton(
        modifier = Modifier.weight(1f),
        onClick = {
          gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
      ) {
        Text("From gallery")
      }
    }
    if (photoPath != null) {
      TextButton(onClick = { onChange(null) }) { Text("Remove photo") }
    }
  }
}
