package com.idderatask.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.idderatask.domain.AppSettings
import com.idderatask.domain.WaterEntry
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Date

object WaterExport {
    private val timestampFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    fun exportCsv(
        context: Context,
        entries: List<WaterEntry>,
        settings: AppSettings,
    ): Uri {
        val file = File(context.cacheDir, "water-intake-export.csv")
        val header = "id,volume,unit,occurred_at,note"
        val rows = entries.sortedByDescending { it.occurredAt }.joinToString("\n") { entry ->
            val occurredAt = timestampFormatter.format(Date(entry.occurredAt.toEpochMilliseconds()))
            listOf(
                entry.id,
                String.format(Locale.getDefault(), "%.2f", entry.volume),
                settings.unit.shortLabel,
                occurredAt,
                escape(entry.note.orEmpty()),
            ).joinToString(",")
        }
        file.writeText("$header\n$rows")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun escape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
