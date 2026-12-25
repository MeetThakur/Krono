package com.meet11.krono.core.designsystem

import android.content.ClipData
import android.content.Context
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import com.meet11.krono.domain.model.Contest

/** Returns false when nothing on the device can open the link, so the caller can say so. */
fun openUrl(context: Context, url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    return runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess
}

fun addToCalendar(context: Context, contest: Contest): Boolean = runCatching {
    context.startActivity(
        Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, contest.name)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, contest.startTime)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, contest.effectiveEndTime)
            putExtra(CalendarContract.Events.EVENT_LOCATION, contest.url ?: contest.platform.displayName)
            putExtra(CalendarContract.Events.DESCRIPTION, "${contest.platform.displayName} contest\n${contest.url.orEmpty()}")
        }
    )
}.isSuccess

/** Saves the picture where only the app the user picks can read it, then opens the share sheet. False if that failed. */
suspend fun shareImage(context: Context, image: Bitmap, name: String, text: String): Boolean = try {
    val uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        // Older pictures have long been handed over.
        dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 24 * 60 * 60 * 1000L }?.forEach { it.delete() }
        val file = File(dir, name.lowercase().replace(Regex("[^a-z0-9_-]+"), "-") + ".png")
        file.outputStream().use { check(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        FileProvider.getUriForFile(context, "${context.packageName}.share", file)
    }
    val send = Intent(Intent.ACTION_SEND).setType("image/png")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .putExtra(Intent.EXTRA_TEXT, text)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    // The clip carries the read permission through the chooser, and gives it a preview.
    send.clipData = ClipData.newRawUri(null, uri)
    context.startActivity(Intent.createChooser(send, null))
    true
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    false
}

fun shareContest(context: Context, contest: Contest, whenText: String) {
    val text = listOfNotNull(contest.name, "${contest.platform.displayName}, $whenText", contest.url).joinToString("\n")
    runCatching {
        context.startActivity(
            Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null)
        )
    }
}
