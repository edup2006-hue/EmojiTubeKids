package com.emojitube.kids

import android.app.Application
import android.os.SystemClock
import android.webkit.CookieManager
import android.webkit.ValueCallback
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.emojitube.kids.data.EmojiRepository
import com.emojitube.kids.data.Prefs
import com.emojitube.kids.data.SearchException
import com.emojitube.kids.data.Speaker
import com.emojitube.kids.data.YouTubeSearch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.SocketTimeoutException

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = Prefs(app)
    private val speaker = Speaker(app)

    // ---------------------------------------------------------------- navegação

    // Na primeira abertura depois de instalar, o guia aparece por cima da tela inicial.
    var stack by mutableStateOf<List<Screen>>(
        if (prefs.guideSeen) listOf(Screen.Home) else listOf(Screen.Home, Screen.About(first = true)),
    )
        private set
    val screen: Screen get() = stack.last()
    val canGoBack: Boolean get() = stack.size > 1

    fun push(s: Screen) {
        stack = stack + s
    }

    fun openAbout() = push(Screen.About(first = false))

    fun pop() {
        if (screen is Screen.About) prefs.guideSeen = true
        if (stack.size > 1) stack = stack.dropLast(1)
    }

    // ---------------------------------------------------------------- emojis / teclado

    var categories by mutableStateOf<List<EmojiCategory>>(emptyList())
        private set
    var topUsed by mutableStateOf<List<EmojiItem>>(emptyList())
        private set
    private var labels: Map<String, String> = emptyMap()

    val queryEmojis = mutableStateListOf<String>()
    val queryText: String get() = queryEmojis.joinToString("")
    val history = mutableStateListOf<String>()

    init {
        history.addAll(prefs.history())
        viewModelScope.launch {
            val cats = withContext(Dispatchers.Default) { EmojiRepository.load(getApplication()) }
            val map = HashMap<String, String>()
            for (c in cats) {
                for (item in c.items) {
                    map[item.emoji] = item.label
                    val base = item.label
                    for (s in item.skins) map[s] = base
                }
            }
            labels = map
            categories = cats
            refreshTopUsed()
        }
    }

    private fun refreshTopUsed() {
        val ordered = LinkedHashSet<String>()
        for (e in prefs.topUsed(60)) if (labels.containsKey(e)) ordered.add(e)
        for (d in DEFAULT_EMOJIS) {
            if (ordered.size >= 60) break
            if (labels.containsKey(d)) ordered.add(d)
        }
        topUsed = ordered.map { EmojiItem(it, labels[it] ?: "") }
    }

    fun addEmoji(e: String) {
        if (queryEmojis.size >= MAX_QUERY) return
        queryEmojis.add(e)
        prefs.incrementUsage(e)
        if (speakEmoji) {
            val toSpeak = when (e) {
                " " -> "espaço"
                else -> labels[e] ?: e
            }
            speaker.speak(toSpeak)
        }
    }

    fun backspace() {
        if (queryEmojis.isNotEmpty()) queryEmojis.removeAt(queryEmojis.lastIndex)
    }

    fun clearQuery() {
        queryEmojis.clear()
    }

    // ---------------------------------------------------------------- busca

    var currentQuery by mutableStateOf("")
        private set
    var results by mutableStateOf<List<VideoItem>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var nextToken by mutableStateOf<String?>(null)
        private set
    private var searchSeq = 0

    fun search(q: String = queryText) {
        val text = q.trim()
        if (text.isEmpty()) return
        history.remove(text)
        history.add(0, text)
        while (history.size > MAX_HISTORY) history.removeAt(history.lastIndex)
        prefs.saveHistory(history.toList())
        refreshTopUsed()
        runSearch(text)
        if (screen !is Screen.Results) push(Screen.Results)
    }

    fun retry() = runSearch(currentQuery)

    private fun runSearch(q: String) {
        val seq = ++searchSeq
        currentQuery = q
        results = emptyList()
        error = null
        nextToken = null
        loading = true
        loadingMore = false
        viewModelScope.launch {
            try {
                val r = YouTubeSearch.search(q, prefs.apiKey, prefs.safeSearch, null)
                if (seq == searchSeq) {
                    results = r.videos
                    nextToken = r.nextPageToken
                    if (r.videos.isEmpty()) error = "Nenhum vídeo encontrado."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (seq == searchSeq) error = friendly(e)
            } finally {
                if (seq == searchSeq) loading = false
            }
        }
    }

    fun loadMore() {
        val token = nextToken ?: return
        if (loading || loadingMore) return
        val seq = searchSeq
        val q = currentQuery
        loadingMore = true
        viewModelScope.launch {
            try {
                val r = YouTubeSearch.search(q, prefs.apiKey, prefs.safeSearch, token)
                if (seq == searchSeq) {
                    results = (results + r.videos).distinctBy { it.id }
                    nextToken = r.nextPageToken
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (seq == searchSeq) nextToken = null
            } finally {
                loadingMore = false
            }
        }
    }

    private fun friendly(e: Throwable): String = when (e) {
        is SearchException -> e.message ?: "Erro na busca."
        is SocketTimeoutException -> "A conexão demorou demais. Tente de novo."
        is IOException -> "Sem internet. Verifique a conexão."
        else -> "Não foi possível buscar agora."
    }

    fun openVideo(v: VideoItem) = push(Screen.Player(v))

    // ---------------------------------------------------------------- PIN

    var hasPin by mutableStateOf(prefs.hasPin())
        private set
    var showPinDialog by mutableStateOf(false)
        private set
    var pinError by mutableStateOf<String?>(null)
        private set
    private var failedAttempts = 0
    private var lockedUntil = 0L

    fun openSettings() {
        if (prefs.hasPin()) {
            pinError = null
            showPinDialog = true
        } else {
            refreshLogin()
            push(Screen.Settings)
        }
    }

    fun dismissPin() {
        showPinDialog = false
        pinError = null
    }

    fun submitPin(pin: String) {
        val now = SystemClock.elapsedRealtime()
        if (now < lockedUntil) {
            pinError = "Muitas tentativas. Aguarde ${(lockedUntil - now) / 1000 + 1}s."
            return
        }
        if (prefs.verifyPin(pin)) {
            failedAttempts = 0
            showPinDialog = false
            pinError = null
            refreshLogin()
            push(Screen.Settings)
        } else {
            failedAttempts++
            if (failedAttempts >= 5) {
                failedAttempts = 0
                lockedUntil = now + 60_000L
                pinError = "Muitas tentativas. Aguarde 60s."
            } else {
                pinError = "PIN incorreto."
            }
        }
    }

    fun savePin(pin: String) {
        prefs.setPin(pin)
        hasPin = true
    }

    fun removePin() {
        prefs.clearPin()
        hasPin = false
    }

    // ---------------------------------------------------------------- configurações

    var apiKey by mutableStateOf(prefs.apiKey)
        private set
    var safeSearch by mutableStateOf(prefs.safeSearch)
        private set
    var speakEmoji by mutableStateOf(prefs.speakEmoji)
        private set
    var compatPlayer by mutableStateOf(prefs.compatPlayer)
        private set

    fun updateApiKey(v: String) {
        apiKey = v
        prefs.apiKey = v
    }

    fun updateSafeSearch(v: Boolean) {
        safeSearch = v
        prefs.safeSearch = v
    }

    fun updateSpeakEmoji(v: Boolean) {
        speakEmoji = v
        prefs.speakEmoji = v
    }

    fun updateCompatPlayer(v: Boolean) {
        compatPlayer = v
        prefs.compatPlayer = v
    }

    fun clearHistory() {
        history.clear()
        prefs.saveHistory(emptyList())
    }

    fun resetUsage() {
        prefs.resetUsage()
        refreshTopUsed()
    }

    fun testVoice() = speaker.speak("cachorro")

    // ---------------------------------------------------------------- conta Google

    var loggedIn by mutableStateOf(false)
        private set

    fun refreshLogin() {
        loggedIn = try {
            val c = CookieManager.getInstance().getCookie("https://www.youtube.com") ?: ""
            c.contains("SAPISID") || c.contains("__Secure-3PSID")
        } catch (e: Exception) {
            false
        }
    }

    fun openLogin() = push(Screen.Login)

    fun finishLogin() {
        try {
            CookieManager.getInstance().flush()
        } catch (e: Exception) {
            // ignora
        }
        refreshLogin()
        if (screen is Screen.Login) pop()
    }

    fun logout() {
        try {
            val cm = CookieManager.getInstance()
            cm.removeAllCookies(ValueCallback<Boolean> { refreshLogin() })
            cm.flush()
        } catch (e: Exception) {
            // ignora
        }
        loggedIn = false
    }

    override fun onCleared() {
        speaker.shutdown()
        super.onCleared()
    }

    private companion object {
        const val MAX_QUERY = 12
        const val MAX_HISTORY = 40

        val DEFAULT_EMOJIS = listOf(
            "🐶", "🐱", "🐭", "🐰", "🦁", "🐯", "🐻", "🐼", "🐸", "🐵", "🐔", "🐧", "🐘", "🦄", "🐴", "🐄", "🐷", "🐢", "🦆", "🐟",
            "🚗", "🚌", "🚒", "🚓", "🚜", "✈️", "🚀", "🚂", "🚲", "🚁", "🚢",
            "⚽", "🏀", "🎈", "🎁", "🎂", "🎵", "🎬", "📺", "🎮", "🧸",
            "🍎", "🍌", "🍓", "🍕", "🍔", "🍦", "🍪", "🥛",
            "🌈", "☀️", "⭐", "🌙", "❤️", "😀", "😂", "😍", "😴", "👶",
        )
    }
}
