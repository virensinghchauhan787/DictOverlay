package com.dictoverlay.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.dictoverlay.app.api.DictionaryEntry
import com.dictoverlay.app.api.RetrofitClient
import com.dictoverlay.app.databinding.OverlayBubbleBinding
import com.dictoverlay.app.databinding.OverlayPopupBinding
import com.dictoverlay.app.db.AppDatabase
import com.dictoverlay.app.db.CachedWordEntity
import com.google.gson.Gson
import kotlinx.coroutines.*

class DictionaryOverlayService : Service() {

    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP  = "ACTION_STOP"
        const val ACTION_SHOW  = "ACTION_SHOW"
        const val EXTRA_WORD   = "EXTRA_WORD"
        const val CHANNEL_ID   = "dict_channel"
    }

    private lateinit var wm: WindowManager
    private var popupView: View? = null
    private var bubbleView: View? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var currentJob: Job? = null
    private var currentBinding: OverlayPopupBinding? = null
    private lateinit var db: AppDatabase
    private val gson = Gson()

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        db = AppDatabase.getInstance(this)
        createChannel()
        startForeground(1, buildNotification())
        showBubble()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopSelf()
            ACTION_SHOW -> {
                val word = intent.getStringExtra(EXTRA_WORD)?.trim() ?: return START_STICKY
                if (word.length >= 2) lookup(word)
            }
        }
        return START_STICKY
    }

    // ── Floating Bubble ──────────────────────────────────────────────────────

    private fun showBubble() {
        val inflater = getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater
        val binding = OverlayBubbleBinding.inflate(inflater)
        bubbleView = binding.root

        val p = WindowManager.LayoutParams(
            dp(52), dp(52),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).also { it.gravity = Gravity.TOP or Gravity.END; it.y = dp(200) }

        wm.addView(bubbleView, p)

        var ix = 0; var iy = 0; var tx = 0f; var ty = 0f
        binding.root.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { ix = p.x; iy = p.y; tx = e.rawX; ty = e.rawY; true }
                MotionEvent.ACTION_MOVE -> {
                    p.x = ix - (e.rawX - tx).toInt()
                    p.y = iy + (e.rawY - ty).toInt()
                    runCatching { wm.updateViewLayout(bubbleView, p) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (Math.abs(e.rawX - tx) < 14f && Math.abs(e.rawY - ty) < 14f) onBubbleTapped()
                    true
                }
                else -> false
            }
        }
    }

    private fun onBubbleTapped() {
        val clip = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        val text = clip.primaryClip?.getItemAt(0)?.text?.toString()?.trim() ?: return
        val word = text.split(Regex("\\s+")).firstOrNull()
            ?.filter { it.isLetter() || it == '\'' } ?: return
        if (word.length >= 2) lookup(word)
    }

    // ── Dictionary Lookup ────────────────────────────────────────────────────

    private fun lookup(word: String) {
        currentJob?.cancel()
        val binding = openPopup(word)

        currentJob = scope.launch {
            try {
                val lang = LanguageDetector.detect(word)
                var entry = fetchApi(word, lang)
                if (entry == null && lang != "en") entry = fetchApi(word, "en")

                if (entry != null) {
                    cacheEntry(word, lang, entry)
                    showResult(binding, word, entry)
                } else {
                    val cached = fetchCache(word)
                    if (cached != null) showResult(binding, word, cached, offline = true)
                    else showError(binding, word)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                val cached = fetchCache(word)
                if (cached != null) showResult(binding, word, cached, offline = true)
                else showError(binding, word)
            }
        }
    }

    // ── Popup Window ─────────────────────────────────────────────────────────

    private fun openPopup(word: String): OverlayPopupBinding {
        dismissPopup()
        val inflater = getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater
        val binding = OverlayPopupBinding.inflate(inflater)
        currentBinding = binding
        popupView = binding.root

        val p = WindowManager.LayoutParams(
            dp(295), WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).also { it.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; it.y = dp(110) }

        wm.addView(popupView, p)

        binding.tvWord.text = word
        binding.tvWordType.visibility = View.GONE
        binding.tvDefinition.text = "Looking up\u2026"
        binding.tvSynonyms.visibility = View.GONE
        binding.tvOffline.visibility = View.GONE
        binding.btnClose.setOnClickListener { dismissPopup() }

        // Drag support
        var ix = 0; var iy = 0; var tx = 0f; var ty = 0f
        binding.root.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { ix = p.x; iy = p.y; tx = e.rawX; ty = e.rawY; true }
                MotionEvent.ACTION_MOVE -> {
                    p.x = ix + (e.rawX - tx).toInt()
                    p.y = iy + (e.rawY - ty).toInt()
                    runCatching { wm.updateViewLayout(popupView, p) }
                    true
                }
                else -> false
            }
        }

        return binding
    }

    private fun showResult(
        binding: OverlayPopupBinding,
        word: String,
        entry: DictionaryEntry,
        offline: Boolean = false
    ) {
        if (binding !== currentBinding) return
        val meaning = entry.meanings?.firstOrNull()
        val def  = meaning?.definitions?.firstOrNull()?.definition ?: "No definition found"
        val type = meaning?.partOfSpeech ?: ""
        val syns = (meaning?.synonyms?.takeIf { it.isNotEmpty() }
            ?: meaning?.definitions?.flatMap { it.synonyms ?: emptyList() })
            ?.take(5) ?: emptyList()

        binding.tvWord.text = word
        if (type.isNotEmpty()) {
            binding.tvWordType.text = type
            binding.tvWordType.visibility = View.VISIBLE
        }
        binding.tvDefinition.text = def
        if (syns.isNotEmpty()) {
            binding.tvSynonyms.text = "\u2248  ${syns.joinToString("  \u00B7  ")}"
            binding.tvSynonyms.visibility = View.VISIBLE
        }
        if (offline) binding.tvOffline.visibility = View.VISIBLE
    }

    private fun showError(binding: OverlayPopupBinding, word: String) {
        if (binding !== currentBinding) return
        binding.tvDefinition.text = "\"$word\" not found"
        binding.tvOffline.text = "\u25CF  offline \u00B7 not cached"
        binding.tvOffline.visibility = View.VISIBLE
    }

    private fun dismissPopup() {
        currentJob?.cancel()
        popupView?.let { runCatching { wm.removeView(it) } }
        popupView = null
        currentBinding = null
    }

    // ── Network / Cache ──────────────────────────────────────────────────────

    private suspend fun fetchApi(word: String, lang: String): DictionaryEntry? =
        withContext(Dispatchers.IO) {
            runCatching { RetrofitClient.api.getDefinition(lang, word).firstOrNull() }.getOrNull()
        }

    private suspend fun fetchCache(word: String): DictionaryEntry? =
        withContext(Dispatchers.IO) {
            db.wordDao().get(word.lowercase())?.let {
                runCatching { gson.fromJson(it.json, DictionaryEntry::class.java) }.getOrNull()
            }
        }

    private suspend fun cacheEntry(word: String, lang: String, entry: DictionaryEntry) =
        withContext(Dispatchers.IO) {
            runCatching {
                db.wordDao().insert(CachedWordEntity(word.lowercase(), lang, gson.toJson(entry)))
            }
        }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun createChannel() {
        val ch = NotificationChannel(CHANNEL_ID, "Dictionary Overlay", NotificationManager.IMPORTANCE_MIN)
        ch.description = "Keeps overlay running in background"
        getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Dict Overlay")
            .setContentText("Active \u2014 select any word to define it")
            .setSmallIcon(R.drawable.ic_dict)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
        dismissPopup()
        bubbleView?.let { runCatching { wm.removeView(it) } }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
