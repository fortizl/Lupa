package com.lupa.search

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import java.text.Normalizer

data class Result(
    val title: String,
    val subtitle: String,
    val icon: Drawable?,
    val open: () -> Unit
)

class Searcher(private val ctx: Context) {

    private class AppEntry(val label: String, val pkg: String, val icon: Drawable)

    private val apps: List<AppEntry> by lazy {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(intent, 0)
            .map { AppEntry(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm)) }
            .filter { it.pkg != ctx.packageName }
            .sortedBy { it.label.lowercase() }
    }

    private val settingsList = listOf(
        "Wi-Fi" to Settings.ACTION_WIFI_SETTINGS,
        "Bluetooth" to Settings.ACTION_BLUETOOTH_SETTINGS,
        "Pantalla" to Settings.ACTION_DISPLAY_SETTINGS,
        "Sonido y volumen" to Settings.ACTION_SOUND_SETTINGS,
        "Batería" to Settings.ACTION_BATTERY_SAVER_SETTINGS,
        "Almacenamiento" to Settings.ACTION_INTERNAL_STORAGE_SETTINGS,
        "Aplicaciones" to Settings.ACTION_APPLICATION_SETTINGS,
        "Ubicación" to Settings.ACTION_LOCATION_SOURCE_SETTINGS,
        "Modo avión" to Settings.ACTION_AIRPLANE_MODE_SETTINGS,
        "Idioma" to Settings.ACTION_LOCALE_SETTINGS,
        "Accesibilidad" to Settings.ACTION_ACCESSIBILITY_SETTINGS,
        "Ajustes" to Settings.ACTION_SETTINGS
    )

    private fun norm(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

    private fun start(intent: Intent) {
        try {
            ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
    }

    private fun has(p: String) = ctx.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    fun search(raw: String): List<Result> {
        val q = raw.trim()
        if (q.isEmpty()) return emptyList()
        val n = norm(q)
        val out = mutableListOf<Result>()

        // Aplicaciones
        apps.filter { norm(it.label).contains(n) }
            .sortedByDescending { norm(it.label).startsWith(n) }
            .take(6)
            .forEach { a ->
                out += Result(a.label, "Aplicación", a.icon) {
                    ctx.packageManager.getLaunchIntentForPackage(a.pkg)?.let { start(it) }
                }
            }

        // Contactos
        if (has(Manifest.permission.READ_CONTACTS)) {
            try {
                val uri = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_FILTER_URI, Uri.encode(q))
                ctx.contentResolver.query(
                    uri,
                    arrayOf(
                        ContactsContract.Contacts._ID,
                        ContactsContract.Contacts.LOOKUP_KEY,
                        ContactsContract.Contacts.DISPLAY_NAME_PRIMARY
                    ),
                    null, null, null
                )?.use { c ->
                    var count = 0
                    while (c.moveToNext() && count < 5) {
                        val id = c.getLong(0)
                        val key = c.getString(1)
                        val name = c.getString(2) ?: continue
                        val lookup = ContactsContract.Contacts.getLookupUri(id, key)
                        out += Result(name, "Contacto", null) {
                            start(Intent(Intent.ACTION_VIEW, lookup))
                        }
                        count++
                    }
                }
            } catch (_: Exception) {
            }
        }

        // Ajustes del sistema
        settingsList.filter { norm(it.first).contains(n) }.take(3).forEach { (name, action) ->
            out += Result(name, "Ajustes", null) { start(Intent(action)) }
        }

        // Archivos multimedia (imágenes, vídeos, audio y documentos accesibles)
        try {
            val base = MediaStore.Files.getContentUri("external")
            ctx.contentResolver.query(
                base,
                arrayOf(
                    MediaStore.Files.FileColumns._ID,
                    MediaStore.Files.FileColumns.DISPLAY_NAME,
                    MediaStore.Files.FileColumns.MIME_TYPE
                ),
                "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ?",
                arrayOf("%$q%"),
                "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
            )?.use { c ->
                var count = 0
                while (c.moveToNext() && count < 6) {
                    val id = c.getLong(0)
                    val name = c.getString(1) ?: continue
                    val mime = c.getString(2) ?: "*/*"
                    val fileUri = ContentUris.withAppendedId(base, id)
                    out += Result(name, "Archivo", null) {
                        start(
                            Intent(Intent.ACTION_VIEW)
                                .setDataAndType(fileUri, mime)
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        )
                    }
                    count++
                }
            }
        } catch (_: Exception) {
        }

        // Búsqueda web
        out += Result("Buscar en la web: $q", "Google", null) {
            start(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(q))))
        }
        return out
    }
}
