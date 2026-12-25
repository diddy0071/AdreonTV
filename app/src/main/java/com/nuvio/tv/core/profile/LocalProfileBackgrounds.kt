package com.nuvio.tv.core.profile

import android.content.Context
import android.content.SharedPreferences
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import java.io.File

/** Device-local, owner-supplied images; never sent to remote profile/catalog services. */
object LocalProfileBackgrounds {
    private const val PREFS = "adreon_local_profile_backgrounds"
    private const val MAX_BYTES = 24L * 1024 * 1024
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun directory(context: Context) = File(context.filesDir, "adreon_profile_backgrounds")
    private fun key(id: Int) = "profile_$id"

    fun get(context: Context, id: Int?): String? {
        if (id == null) return null
        val name = prefs(context).getString(key(id), null) ?: return null
        val file = File(directory(context), name)
        return if (file.isFile) Uri.fromFile(file).toString() else null
    }

    /** Call on an I/O dispatcher. A failed import leaves the old image intact. */
    @Synchronized
    fun importImage(context: Context, id: Int, source: Uri) {
        val dir = directory(context)
        check(dir.exists() || dir.mkdirs())
        val file = File.createTempFile("profile_${id}_", ".image", dir)
        try {
            val stream = context.contentResolver.openInputStream(source)
                ?: error("Cannot open image")
            stream.use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= MAX_BYTES) { "Image is too large" }
                        output.write(buffer, 0, count)
                    }
                }
            }
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, options)
            require(options.outWidth in 1..8192 && options.outHeight in 1..8192 &&
                options.outWidth.toLong() * options.outHeight <= 32_000_000L) { "Invalid or oversized image" }
            val preferences = prefs(context)
            val previous = preferences.getString(key(id), null)
            check(preferences.edit().putString(key(id), file.name).commit())
            previous?.let { File(dir, it).delete() }
        } catch (failure: Exception) {
            file.delete()
            throw failure
        }
    }

    @Synchronized
    fun clear(context: Context, id: Int) {
        val preferences = prefs(context)
        val previous = preferences.getString(key(id), null)
        check(preferences.edit().remove(key(id)).commit())
        previous?.let { File(directory(context), it).delete() }
    }

    @Composable
    fun observe(context: Context, id: Int?): String? {
        val state = remember(context, id) { mutableStateOf(get(context, id)) }
        DisposableEffect(context, id) {
            val preferences = prefs(context)
            val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, changed ->
                if (id != null && changed == key(id)) state.value = get(context, id)
            }
            preferences.registerOnSharedPreferenceChangeListener(listener)
            state.value = get(context, id)
            onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
        }
        return state.value
    }
}
