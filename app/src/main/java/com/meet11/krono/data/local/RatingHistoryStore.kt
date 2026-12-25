package com.meet11.krono.data.local

import android.content.Context
import com.meet11.krono.domain.model.Platform
import com.meet11.krono.domain.model.RatingPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/** Rating histories kept on the device, keyed by judge and handle. */
interface RatingHistoryStore {
    /** null until a history has been fetched at least once. */
    fun observe(platform: Platform, username: String): Flow<List<RatingPoint>?>
    suspend fun has(platform: Platform, username: String): Boolean
    suspend fun save(platform: Platform, username: String, points: List<RatingPoint>)
}

/**
 * Rating histories of everyone the user tracks, one small JSON file per person, so charts draw instantly and
 * offline. It's a cache of public data: losing a file only costs a refresh, which is why it isn't in Room.
 */
@Singleton
class FileRatingHistoryStore @Inject constructor(@ApplicationContext context: Context) : RatingHistoryStore {

    @Serializable
    private data class Stored(val t: Long, val r: Int, val n: String? = null, val c: String? = null, val p: Int? = null)

    private val dir = File(context.filesDir, "rating_history")
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    private val flows = ConcurrentHashMap<String, MutableStateFlow<List<RatingPoint>?>>()

    override fun observe(platform: Platform, username: String): Flow<List<RatingPoint>?> = flow {
        emitAll(load(key(platform, username)))
    }

    override suspend fun has(platform: Platform, username: String): Boolean = load(key(platform, username)).value != null

    override suspend fun save(platform: Platform, username: String, points: List<RatingPoint>) {
        val key = key(platform, username)
        val sorted = points.sortedBy { it.timestamp }
        load(key).value = sorted
        withContext(Dispatchers.IO) {
            runCatching {
                dir.mkdirs()
                // Write-then-rename: a process death mid-write must not leave half a file behind.
                val tmp = File(dir, "$key.tmp")
                tmp.writeText(json.encodeToString(sorted.map { Stored(it.timestamp, it.rating, it.contestName, it.contestId, it.place) }))
                tmp.renameTo(File(dir, "$key.json"))
            }
        }
    }

    private suspend fun load(key: String): MutableStateFlow<List<RatingPoint>?> {
        flows[key]?.let { return it }
        val points = withContext(Dispatchers.IO) {
            runCatching {
                json.decodeFromString<List<Stored>>(File(dir, "$key.json").readText())
                    .map { RatingPoint(it.t, it.r, it.n, it.c, it.p) }
            }.getOrNull()
        }
        return flows.getOrPut(key) { MutableStateFlow(points) }
    }

    private fun key(platform: Platform, username: String) =
        "${platform.id}-${URLEncoder.encode(username.lowercase(), "UTF-8")}"
}
