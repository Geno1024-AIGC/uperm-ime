package com.geno1024.ai.upermime.character

import android.app.Application
import android.icu.lang.UCharacter
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.geno1024.ai.upermime.core.UnicodeMetadata
import com.geno1024.ai.upermime.core.UnicodeParseError
import com.geno1024.ai.upermime.core.UnicodeParseResult
import com.geno1024.ai.upermime.core.UnicodeParser
import com.geno1024.ai.upermime.core.UnicodeReleaseDates
import com.geno1024.ai.upermime.core.UnihanFieldValue
import com.geno1024.ai.upermime.core.UnihanVariants
import com.geno1024.ai.upermime.core.VariantLink
import com.geno1024.ai.upermime.unihan.UnihanRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface CharacterInfoState {
    data object Loading : CharacterInfoState

    data class Ready(
        val parseError: UnicodeParseError? = null,
        val codePoint: Int? = null,
        val character: String? = null,
        val block: String? = null,
        val name: String? = null,
        val age: String? = null,
        val fields: List<UnihanFieldValue> = emptyList(),
        val variants: List<VariantLink> = emptyList(),
        val unihanInstalled: Boolean = false,
        val canGoBack: Boolean = false,
        val canGoForward: Boolean = false,
    ) : CharacterInfoState
}

class CharacterInfoViewModel(app: Application) : AndroidViewModel(app) {
    private val _state = MutableLiveData<CharacterInfoState>(CharacterInfoState.Loading)
    val state: LiveData<CharacterInfoState> = _state

    private var unihanInstalled = false
    private var pendingInput: String? = null
    private val history = ArrayList<String>()
    private var historyCursor = -1

    init {
        viewModelScope.launch {
            val installed = withContext(Dispatchers.IO) {
                UnihanRepository.status(getApplication()).installed
            }
            unihanInstalled = installed
            if (installed) {
                withContext(Dispatchers.IO) { UnihanRepository.preload(getApplication()) }
            }
            _state.value = CharacterInfoState.Ready(unihanInstalled = installed)
            pendingInput?.let { input ->
                pendingInput = null
                lookup(input)
            }
        }
    }

    /** Records an explicit navigation (initial hand-off or a variant link). */
    fun navigate(input: String) = lookup(input, remember = true)

    fun back(): String? = moveHistory(-1)

    fun forward(): String? = moveHistory(1)

    private fun moveHistory(delta: Int): String? {
        val target = historyCursor + delta
        if (target !in history.indices) return null
        historyCursor = target
        val input = history[historyCursor]
        lookup(input)
        return input
    }

    fun lookup(input: String, remember: Boolean = false) {
        val value = input.trim()
        if (remember && value.isNotEmpty() && history.getOrNull(historyCursor) != value) {
            if (historyCursor < history.lastIndex) {
                history.subList(historyCursor + 1, history.size).clear()
            }
            history.add(value)
            historyCursor = history.lastIndex
        }
        val current = _state.value as? CharacterInfoState.Ready ?: run {
            pendingInput = input
            return
        }
        when (val parsed = UnicodeParser.parseAny(input)) {
            is UnicodeParseResult.Failure -> _state.value = current.copy(
                parseError = parsed.error,
                codePoint = null,
                character = null,
                block = null,
                name = null,
                age = null,
                fields = emptyList(),
                variants = emptyList(),
                canGoBack = canGoBack(),
                canGoForward = canGoForward(),
            )

            is UnicodeParseResult.Success -> {
                val codePoint = parsed.codePoint
                val metadata = UnicodeMetadata.of(codePoint)
                val fields = UnihanRepository.cachedIndex()?.fieldsFor(codePoint).orEmpty()
                _state.value = CharacterInfoState.Ready(
                    codePoint = codePoint,
                    character = parsed.character,
                    block = metadata.block?.let { block ->
                        metadata.blockRange?.let { range ->
                            "$block (${hex(range.first)}..${hex(range.last)})"
                        } ?: block
                    },
                    name = metadata.name,
                    age = ageOf(codePoint),
                    fields = fields,
                    variants = UnihanVariants.from(fields),
                    unihanInstalled = unihanInstalled,
                    canGoBack = canGoBack(),
                    canGoForward = canGoForward(),
                )
            }
        }
    }

    private fun canGoBack(): Boolean = historyCursor > 0

    private fun canGoForward(): Boolean = historyCursor in 0 until history.lastIndex

    private fun ageOf(codePoint: Int): String? =
        runCatching { UCharacter.getAge(codePoint)?.toString() }
            .getOrNull()
            ?.takeIf(String::isNotBlank)
            ?.let { version ->
                UnicodeReleaseDates.dateOf(version)?.let { date -> "$version ($date)" } ?: version
            }

    private fun hex(codePoint: Int): String =
        codePoint.toString(16).uppercase().padStart(4, '0')
}
