package com.emojitube.kids.data

import android.text.Html
import com.emojitube.kids.SearchResult
import com.emojitube.kids.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class SearchException(message: String) : Exception(message)

/**
 * Busca vídeos no YouTube.
 *  - Com chave de API (YouTube Data API v3): modo oficial, com busca segura e só vídeos incorporáveis.
 *  - Sem chave: modo "web" (lê a página de resultados do YouTube). Funciona sem configurar nada,
 *    mas é experimental e pode quebrar se o YouTube mudar o site.
 */
object YouTubeSearch {

    private const val DESKTOP_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/124.0.0.0 Safari/537.36"

    suspend fun search(
        query: String,
        apiKey: String,
        safe: Boolean,
        pageToken: String?,
    ): SearchResult = withContext(Dispatchers.IO) {
        if (apiKey.isNotBlank()) searchApi(query, apiKey.trim(), safe, pageToken)
        else searchWeb(query, safe)
    }

    // ---------------------------------------------------------------- API oficial

    private fun searchApi(query: String, apiKey: String, safe: Boolean, pageToken: String?): SearchResult {
        val sb = StringBuilder("https://www.googleapis.com/youtube/v3/search")
        sb.append("?part=snippet&type=video&maxResults=24")
        sb.append("&videoEmbeddable=true&videoSyndicated=true")
        sb.append("&regionCode=BR&relevanceLanguage=pt")
        sb.append("&safeSearch=").append(if (safe) "strict" else "moderate")
        sb.append("&q=").append(enc(query))
        if (!pageToken.isNullOrBlank()) sb.append("&pageToken=").append(enc(pageToken))
        sb.append("&key=").append(enc(apiKey))

        val (code, body) = httpGet(sb.toString(), emptyMap())
        val root = try {
            JSONObject(body)
        } catch (e: Exception) {
            throw SearchException("Resposta inesperada do YouTube (código $code).")
        }
        if (root.has("error")) {
            val msg = root.optJSONObject("error")?.optString("message").orEmpty()
            throw SearchException(if (msg.isNotBlank()) msg else "Erro da API do YouTube ($code).")
        }

        val videos = ArrayList<VideoItem>()
        val items = root.optJSONArray("items") ?: JSONArray()
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val id = item.optJSONObject("id")?.optString("videoId").orEmpty()
            if (id.isBlank()) continue
            val sn = item.optJSONObject("snippet")
            videos.add(
                VideoItem(
                    id = id,
                    title = decodeHtml(sn?.optString("title").orEmpty()),
                    channel = decodeHtml(sn?.optString("channelTitle").orEmpty()),
                    thumb = thumbUrl(id),
                    duration = null,
                ),
            )
        }
        val next = root.optString("nextPageToken", "").ifBlank { null }
        return SearchResult(videos, next)
    }

    // ---------------------------------------------------------------- Modo web (sem chave)

    private fun searchWeb(query: String, safe: Boolean): SearchResult {
        val url = "https://www.youtube.com/results?search_query=${enc(query)}&hl=pt-BR&gl=BR"
        val pref = if (safe) "PREF=hl=pt-BR&gl=BR&f2=8000000" else "PREF=hl=pt-BR&gl=BR"
        val headers = mapOf(
            "User-Agent" to DESKTOP_UA,
            "Accept-Language" to "pt-BR,pt;q=0.9",
            "Cookie" to "$pref; CONSENT=YES+1",
        )
        val (code, html) = httpGet(url, headers)
        if (code !in 200..299) throw SearchException("O YouTube respondeu com erro ($code).")

        val json = extractInitialData(html)
            ?: throw SearchException(
                "Não consegui ler os resultados do YouTube. " +
                    "Peça a um adulto para configurar a chave de API nas Configurações.",
            )
        val root = try {
            JSONObject(json)
        } catch (e: Exception) {
            throw SearchException("Não consegui ler os resultados do YouTube.")
        }

        val videos = ArrayList<VideoItem>()
        collectVideos(root, videos, HashSet())
        return SearchResult(videos, null)
    }

    private fun extractInitialData(html: String): String? {
        val markers = listOf("var ytInitialData = ", "window[\"ytInitialData\"] = ")
        for (m in markers) {
            val at = html.indexOf(m)
            if (at < 0) continue
            val start = at + m.length
            val end = html.indexOf(";</script>", start)
            if (end > start) return html.substring(start, end)
        }
        return null
    }

    private fun collectVideos(node: Any?, out: MutableList<VideoItem>, seen: MutableSet<String>) {
        when (node) {
            is JSONObject -> {
                val vr = node.optJSONObject("videoRenderer")
                if (vr != null) {
                    parseRenderer(vr)?.let { v -> if (seen.add(v.id)) out.add(v) }
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    if (k == "videoRenderer") continue
                    collectVideos(node.opt(k), out, seen)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) collectVideos(node.opt(i), out, seen)
            }
        }
    }

    private fun parseRenderer(vr: JSONObject): VideoItem? {
        val id = vr.optString("videoId", "")
        if (id.isBlank()) return null
        val duration = vr.optJSONObject("lengthText")?.optString("simpleText", "")
        if (duration.isNullOrBlank()) return null // ignora transmissões ao vivo / estreias
        val title = vr.optJSONObject("title")?.optJSONArray("runs")
            ?.optJSONObject(0)?.optString("text", "").orEmpty()
        val channel = vr.optJSONObject("ownerText")?.optJSONArray("runs")
            ?.optJSONObject(0)?.optString("text", "").orEmpty()
        return VideoItem(id, title, channel, thumbUrl(id), duration)
    }

    // ---------------------------------------------------------------- utilidades

    private fun thumbUrl(id: String) = "https://i.ytimg.com/vi/$id/mqdefault.jpg"

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    @Suppress("DEPRECATION")
    private fun decodeHtml(s: String): String =
        Html.fromHtml(s, Html.FROM_HTML_MODE_LEGACY).toString()

    private fun httpGet(url: String, headers: Map<String, String>): Pair<Int, String> {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15000
            conn.readTimeout = 20000
            conn.instanceFollowRedirects = true
            for ((k, v) in headers) conn.setRequestProperty(k, v)
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            return Pair(code, text)
        } finally {
            conn.disconnect()
        }
    }
}
