package com.example.epg

import android.util.Xml
import com.example.data.local.db.EpgProgramEntity
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Streaming XMLTV parser using XmlPullParser for low memory usage on large EPG files.
 */
@Singleton
class XmlTvParser @Inject constructor() {

    private val dateFormats = listOf(
        SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US),
        SimpleDateFormat("yyyyMMddHHmmss z", Locale.US),
        SimpleDateFormat("yyyyMMddHHmmss", Locale.US)
    )

    fun parse(
        inputStream: InputStream,
        onBatch: (List<EpgProgramEntity>) -> Unit
    ): Int {
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            setInput(inputStream, "UTF-8")
        }

        val batch = mutableListOf<EpgProgramEntity>()
        var total = 0

        var inProgramme = false
        var channelId = ""
        var startMs = 0L
        var endMs = 0L
        var title = ""
        var desc: String? = null
        var category: String? = null
        var currentTag: String? = null

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name?.lowercase()
                    if (currentTag == "programme") {
                        inProgramme = true
                        channelId = parser.getAttributeValue(null, "channel")?.trim().orEmpty()
                        startMs = parseXmlTvDate(parser.getAttributeValue(null, "start"))
                        endMs = parseXmlTvDate(parser.getAttributeValue(null, "stop"))
                        title = ""
                        desc = null
                        category = null
                    }
                }

                XmlPullParser.TEXT -> {
                    if (inProgramme) {
                        val text = parser.text?.trim().orEmpty()
                        if (text.isNotEmpty()) {
                            when (currentTag) {
                                "title" -> if (title.isEmpty()) title = text
                                "desc" -> if (desc == null) desc = text
                                "category" -> if (category == null) category = text
                            }
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    val tag = parser.name?.lowercase()
                    if (tag == "programme" && inProgramme) {
                        inProgramme = false
                        if (channelId.isNotEmpty() && title.isNotEmpty() && startMs > 0L && endMs > startMs) {
                            batch.add(
                                EpgProgramEntity(
                                    channelId = channelId,
                                    title = title,
                                    description = desc,
                                    category = category,
                                    startTimeMs = startMs,
                                    endTimeMs = endMs
                                )
                            )
                            total++
                            if (batch.size >= 500) {
                                onBatch(batch.toList())
                                batch.clear()
                            }
                        }
                    }
                    currentTag = null
                }
            }
            eventType = parser.next()
        }

        if (batch.isNotEmpty()) {
            onBatch(batch.toList())
        }
        return total
    }

    private fun parseXmlTvDate(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val cleaned = raw.trim()
        for (fmt in dateFormats) {
            try {
                val parsed = synchronized(fmt) { fmt.parse(cleaned) }
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // Try next format
            }
        }
        return 0L
    }
}
