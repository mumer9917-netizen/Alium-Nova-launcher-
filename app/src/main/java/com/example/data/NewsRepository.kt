package com.example.data

import com.example.model.NewsHeadline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.util.concurrent.TimeUnit

class NewsRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    suspend fun fetchTopHeadlines(): List<NewsHeadline> = withContext(Dispatchers.IO) {
        val feeds = listOf(
            "BBC World" to "https://feeds.bbci.co.uk/news/world/rss.xml",
            "BBC Tech" to "https://feeds.bbci.co.uk/news/technology/rss.xml",
        )
        val collected = mutableListOf<NewsHeadline>()
        for ((source, url) in feeds) {
            try {
                val req = Request.Builder().url(url).build()
                val body = client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) null else resp.body?.string()
                }
                if (!body.isNullOrBlank()) {
                    collected.addAll(parseRss(body, source).take(4))
                }
            } catch (_: Exception) {
            }
        }
        if (collected.isNotEmpty()) collected.take(8) else fallbackHeadlines()
    }

    private fun parseRss(xml: String, source: String): List<NewsHeadline> {
        val items = mutableListOf<NewsHeadline>()
        try {
            val factory = XmlPullParserFactory.newInstance()
            val parser = factory.newPullParser()
            parser.setInput(StringReader(xml))

            var insideItem = false
            var title = ""
            var link = ""
            var pubDate = ""
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        when (parser.name.lowercase()) {
                            "item" -> {
                                insideItem = true
                                title = ""
                                link = ""
                                pubDate = ""
                            }
                            "title" -> if (insideItem) title = parser.nextText().trim()
                            "link" -> if (insideItem) link = parser.nextText().trim()
                            "pubdate" -> if (insideItem) pubDate = parser.nextText().trim()
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name.equals("item", ignoreCase = true) && insideItem) {
                            if (title.isNotBlank() && link.isNotBlank()) {
                                items.add(
                                    NewsHeadline(
                                        title = title,
                                        source = source,
                                        url = link,
                                        publishedAt = pubDate.take(16),
                                    ),
                                )
                            }
                            insideItem = false
                        }
                    }
                }
                event = parser.next()
            }
        } catch (_: Exception) {
        }
        return items
    }

    private fun fallbackHeadlines(): List<NewsHeadline> = listOf(
        NewsHeadline(
            title = "Tap refresh to load live BBC World & Tech headlines",
            source = "Alium News Feed",
            url = "https://www.bbc.com/news",
            publishedAt = "Offline",
        ),
    )
}
