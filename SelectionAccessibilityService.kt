package com.dictoverlay.app

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

class SelectionAccessibilityService : AccessibilityService() {

    private var lastWord = ""

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED) return
        val node = event.source ?: return
        val text  = node.text?.toString() ?: run { node.recycle(); return }
        val start = node.textSelectionStart
        val end   = node.textSelectionEnd
        node.recycle()

        if (start < 0 || end <= start || end - start > 80) return

        val selected = text.substring(start, end).trim()
        val word = selected.split(Regex("\\s+")).firstOrNull()
            ?.filter { it.isLetter() || it == '\'' } ?: return

        if (word.length < 2 || word == lastWord) return
        lastWord = word

        startForegroundService(
            Intent(this, DictionaryOverlayService::class.java).apply {
                action = DictionaryOverlayService.ACTION_SHOW
                putExtra(DictionaryOverlayService.EXTRA_WORD, word)
            }
        )
    }

    override fun onInterrupt() {}
}
