package com.geno1024.ai.upermime.ime

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import com.geno1024.ai.upermime.R
import com.geno1024.ai.upermime.core.CodePointShortcuts
import com.geno1024.ai.upermime.core.UnicodeInputEngine
import com.geno1024.ai.upermime.settings.AppearanceSettings
import com.geno1024.ai.upermime.shortcuts.CodePointPreferences
import com.geno1024.ai.upermime.ui.AppearanceSettingsActivity
import com.geno1024.ai.upermime.ui.CharacterInfoActivity
import com.geno1024.ai.upermime.ui.FavoritesBackupActivity
import com.geno1024.ai.upermime.ui.NameSearchActivity
import com.geno1024.ai.upermime.ui.UnicodeKeyboardView
import com.geno1024.ai.upermime.ui.UnihanSearchActivity
import com.geno1024.ai.upermime.ui.UnicodeKeyboardView.KeyAction
import com.geno1024.ai.upermime.ui.WheelSettingsActivity
import com.geno1024.ai.upermime.names.NameIndexRepository
import com.geno1024.ai.upermime.unihan.UnihanRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Android's InputMethodService adapter over [UnicodeInputEngine]. It owns only
 * platform concerns: keystrokes, InputConnection, and rendering. Parsing lives
 * in :core so the Windows port can reuse it unchanged.
 */
class UnicodeImeService : InputMethodService(), UnicodeKeyboardView.Listener {
    private val engine = UnicodeInputEngine()
    private var keyboard: UnicodeKeyboardView? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var preferences: CodePointPreferences
    private lateinit var shortcuts: CodePointShortcuts
    private lateinit var appearanceSettings: AppearanceSettings

    override fun onCreate() {
        super.onCreate()
        preferences = CodePointPreferences(this)
        shortcuts = preferences.load()
        appearanceSettings = AppearanceSettings(this)
        // Index loading is disk I/O; do it once off the main thread so the
        // first CJK character never stalls the keyboard.
        scope.launch {
            withContext(Dispatchers.IO) {
                UnihanRepository.preload(this@UnicodeImeService)
                NameIndexRepository.preload(this@UnicodeImeService)
            }
            render()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        val view = UnicodeKeyboardView(this)
        view.listener = this
        keyboard = view
        render()
        return view
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        // A code point started in one field must not leak into another.
        engine.clear()
        // The search page hands its pick over here, once, on the next input view.
        preferences.consumePendingCodePoint()?.let(engine::setCodePoint)
        render()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        engine.clear()
        render()
        super.onFinishInputView(finishingInput)
    }

    /**
     * Hardware keys only belong to us while a code point is being typed. With an
     * empty buffer the app must keep receiving ordinary digits and letters.
     */
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (engine.state().isEmpty) return super.onKeyDown(keyCode, event)
        val action = when (keyCode) {
            in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 ->
                KeyAction.Hex(('0'.code + keyCode - KeyEvent.KEYCODE_0).toChar())

            in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_F ->
                KeyAction.Hex(('A'.code + keyCode - KeyEvent.KEYCODE_A).toChar())

            KeyEvent.KEYCODE_DEL -> KeyAction.Backspace
            KeyEvent.KEYCODE_SPACE -> KeyAction.Commit
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> KeyAction.Enter
            KeyEvent.KEYCODE_ESCAPE -> KeyAction.Clear
            else -> null
        } ?: return super.onKeyDown(keyCode, event)
        onKey(action)
        return true
    }

    override fun onKey(action: KeyAction) {
        when (action) {
            is KeyAction.Hex -> engine.appendHexDigit(action.digit)
            is KeyAction.Prefix -> engine.startPrefix(action.value)
            KeyAction.Clear -> engine.clear()
            is KeyAction.SetCodePoint -> engine.setCodePoint(action.codePoint)
            KeyAction.Backspace -> {
                if (engine.state().isEmpty) sendKey(KeyEvent.KEYCODE_DEL) else engine.backspace()
            }

            KeyAction.Commit -> commitSpaceOrCharacter()
            KeyAction.Enter -> commitBeforeEnter()
            KeyAction.QuickPanel -> keyboard?.toggleQuickPanel()
            KeyAction.ShowActions -> keyboard?.showQuickActions()
            KeyAction.ShowRecent -> keyboard?.showRecent()
            KeyAction.ShowFavorites -> keyboard?.showFavorites()
            KeyAction.Paste -> pasteFromClipboard()
            KeyAction.CopyCodePoint -> copyCodePoint()
            KeyAction.ToggleFavorite -> toggleFavorite()
            KeyAction.SearchUnihan -> openUnihanSearch()
            KeyAction.SearchNames -> openActivity(NameSearchActivity::class.java)
            KeyAction.ShowCharacterInfo -> openCharacterInfo()
            KeyAction.BackupFavorites -> openActivity(FavoritesBackupActivity::class.java)
            KeyAction.WheelSettings -> openActivity(WheelSettingsActivity::class.java)
            KeyAction.AppearanceSettings -> openActivity(AppearanceSettingsActivity::class.java)
            is KeyAction.SelectCodePoint -> {
                engine.setCodePoint(action.codePoint)
                remember(action.codePoint)
                keyboard?.closeQuickPanel()
            }
        }
        render()
    }

    private fun commitSpaceOrCharacter() {
        val state = engine.state()
        val text = when {
            state.canCommit -> state.character!!
            state.isEmpty -> " "
            // Never swallow half-typed input: commit it as plain text plus space.
            else -> state.raw + " "
        }
        commitText(text)
    }

    private fun commitBeforeEnter() {
        val state = engine.state()
        if (state.canCommit) {
            commitText(state.character!!)
        } else if (!state.isEmpty) {
            commitText(state.raw)
        }
        sendKey(KeyEvent.KEYCODE_ENTER)
    }

    private fun commitText(text: String) {
        engine.state().codePoint?.let(::remember)
        currentInputConnection?.commitText(text, 1)
        engine.clear()
    }

    private fun pasteFromClipboard() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = clipboard.primaryClip
            ?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.text
            ?.toString()
            .orEmpty()
        if (text.isEmpty()) {
            toast(R.string.quick_clipboard_empty)
            return
        }
        val codePoint = text.codePointAt(0)
        if (codePoint !in 0..0x10FFFF || codePoint in 0xD800..0xDFFF) {
            toast(R.string.quick_clipboard_invalid)
            return
        }
        engine.setCodePoint(codePoint)
        remember(codePoint)
    }

    private fun copyCodePoint() {
        val state = engine.state()
        if (!state.canCommit) {
            toast(R.string.quick_copy_no_codepoint)
            return
        }
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Unicode code point", state.raw))
        toast(getString(R.string.quick_copied, state.raw))
    }

    private fun toggleFavorite() {
        val codePoint = engine.state().codePoint
        if (codePoint == null) {
            toast(R.string.quick_copy_no_codepoint)
            return
        }
        val added = shortcuts.toggleFavorite(codePoint)
        preferences.save(shortcuts)
        toast(
            getString(
                if (added) R.string.quick_favorite_added else R.string.quick_favorite_removed,
                hex(codePoint),
            ),
        )
    }

    private fun openUnihanSearch() {
        if (UnihanRepository.cachedEntries() == null) {
            toast(R.string.search_no_data)
            return
        }
        startActivity(
            Intent(this, UnihanSearchActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    private fun openCharacterInfo() {
        val intent = Intent(this, CharacterInfoActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        engine.state().codePoint?.let {
            intent.putExtra(CharacterInfoActivity.EXTRA_CODE_POINT, it)
        }
        startActivity(intent)
    }

    private fun openActivity(activity: Class<*>) {
        startActivity(Intent(this, activity).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun remember(codePoint: Int) {
        shortcuts.record(codePoint)
        preferences.save(shortcuts)
    }

    private fun hex(codePoint: Int): String =
        codePoint.toString(16).uppercase().padStart(4, '0')

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun toast(resId: Int) = toast(getString(resId))

    private fun sendKey(keyCode: Int) {
        val connection = currentInputConnection ?: return
        connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    private fun render() {
        keyboard?.applyAppearance(appearanceSettings.load())
        keyboard?.render(engine.state(), UnihanRepository.cachedEntries(), shortcuts)
    }
}
