package com.example.data

import com.example.core.ResearchResultItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class ResearchSearchService {

    suspend fun search(
        query: String,
        limit: Int = 5,
        customSearxngUrl: String = ""
    ): Result<List<ResearchResultItem>> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.length < 3) {
            return@withContext Result.failure(IllegalArgumentException("Enter at least 3 characters to research."))
        }
        val cappedLimit = limit.coerceIn(1, 10)
        val trimmedBase = customSearxngUrl.trim().trimEnd('/')

        return@withContext try {
            if (trimmedBase.isNotEmpty()) {
                if (!trimmedBase.startsWith("https://")) {
                    Result.failure(IllegalArgumentException("Custom SearXNG endpoint must use HTTPS."))
                } else {
                    searchSearxng(trimmedBase, cleanQuery, cappedLimit)
                }
            } else {
                searchWikipedia(cleanQuery, cappedLimit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun searchSearxng(baseUrl: String, query: String, limit: Int): Result<List<ResearchResultItem>> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = URL("$baseUrl/search?q=$encoded&format=json&safesearch=1")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 12000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "NOVA-AI-Android/1.0")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                Result.failure(IllegalStateException("Search endpoint returned HTTP $code."))
            } else {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val arr = json.optJSONArray("results")
                if (arr == null) {
                    Result.success(emptyList())
                } else {
                    val items = mutableListOf<ResearchResultItem>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val title = obj.optString("title").trim()
                        val link = obj.optString("url").trim()
                        if (title.isBlank() || !(link.startsWith("https://") || link.startsWith("http://"))) continue
                        items.add(
                            ResearchResultItem(
                                title = title.take(300),
                                url = link.take(2000),
                                snippet = obj.optString("content").trim().take(1200),
                                source = obj.optString("engine", "SearXNG").ifBlank { "SearXNG" }.take(80)
                            )
                        )
                        if (items.size >= limit) break
                    }
                    Result.success(items)
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun searchWikipedia(query: String, limit: Int): Result<List<ResearchResultItem>> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val apiUrl = URL(
            "https://en.wikipedia.org/w/api.php?action=query&list=search&format=json&utf8=1&srlimit=$limit&srsearch=$encoded"
        )
        val conn = (apiUrl.openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 12000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "NOVA-AI-Android/1.0")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                Result.failure(IllegalStateException("Wikipedia search returned HTTP $code."))
            } else {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(body)
                val queryObj = root.optJSONObject("query")
                val arr = queryObj?.optJSONArray("search")
                if (arr == null) {
                    Result.success(emptyList())
                } else {
                    val items = mutableListOf<ResearchResultItem>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val title = obj.optString("title").trim()
                        if (title.isBlank()) continue
                        val pageSlug = URLEncoder.encode(title.replace(' ', '_'), "UTF-8")
                        val rawSnippet = obj.optString("snippet")
                            .replace(Regex("<[^>]*>"), "")
                            .replace("&quot;", "\"")
                            .replace("&amp;", "&")
                            .replace("&#039;", "'")
                            .trim()
                        items.add(
                            ResearchResultItem(
                                title = title.take(300),
                                url = "https://en.wikipedia.org/wiki/$pageSlug",
                                snippet = rawSnippet.ifBlank { "Encyclopedia reference entry for $title." }.take(1200),
                                source = "Wikipedia"
                            )
                        )
                    }
                    Result.success(items)
                }
            }
        } finally {
            conn.disconnect()
        }
    }
}
