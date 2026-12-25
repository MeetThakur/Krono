package com.meet11.krono.presentation.common

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.meet11.krono.core.designsystem.KButton
import com.meet11.krono.core.designsystem.shareImage
import com.meet11.krono.core.icons.KronoIcons
import com.meet11.krono.core.theme.Krono
import com.meet11.krono.core.theme.KronoShape
import com.meet11.krono.core.theme.KronoType
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

/** Shows [card] exactly as it will be sent, then sends it as a picture. */
@Composable
fun ShareCardSheet(name: String, text: String, onDismiss: () -> Unit, card: @Composable () -> Unit) {
    val c = Krono.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picture = rememberGraphicsLayer()
    var working by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    KronoSheet(onDismiss) {
        Text("Share this card", style = KronoType.heading, color = c.ink, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier
                .fillMaxWidth()
                // Rounded here only: the picture itself keeps square corners.
                .clip(KronoShape.box)
                .drawWithContent {
                    picture.record { this@drawWithContent.drawContent() }
                    drawLayer(picture)
                }
                .background(c.background)
                .padding(top = 20.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            card()
            // Clear of the card's shadow.
            Text("Krono", style = KronoType.label, color = c.inkSoft, modifier = Modifier.padding(top = 30.dp))
        }
        if (failed) Text(
            "Couldn\u2019t share the picture. Try again.", style = KronoType.meta, color = c.bad,
            modifier = Modifier.padding(top = 12.dp).semantics { liveRegion = LiveRegionMode.Polite }
        )
        Spacer(Modifier.height(16.dp))
        KButton(
            "Share", icon = KronoIcons.Share, loading = working, modifier = Modifier.fillMaxWidth(),
            onClick = {
                working = true
                failed = false
                scope.launch {
                    val image = try {
                        // PNG can't be written from the GPU-only bitmap this returns on newer phones.
                        picture.toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        null
                    }
                    failed = image == null || !shareImage(context, image, name, text)
                    working = false
                }
            }
        )
    }
}
