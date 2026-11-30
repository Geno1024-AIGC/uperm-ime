package com.geno1024.ai.upermime.names

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.geno1024.ai.upermime.core.NameIndex
import com.geno1024.ai.upermime.core.UnicodeNameHit
import com.geno1024.ai.upermime.shortcuts.CodePointPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface NameSearchState {
    data object Loading : NameSearchState

    data object NotInstalled : NameSearchState

    data class Downloading(val percent: Int) : NameSearchState

    data class Failed(val error: NameIndexRepository.Error) : NameSearchState

    data class Ready(
        val status: NameIndexRepository.Status,
        val index: NameIndex,
        val results: List<UnicodeNameHit>,
        val query: String,
    ) : NameSearchState
}

/** Owns both the optional local data and the searches over it. */
class NameIndexViewModel(app: Application) : AndroidViewModel(app) {
    private val _state = MutableLiveData<NameSearchState>(NameSearchState.Loading)
    val state: LiveData<NameSearchState> = _state

    private var searchJob: Job? = null

    init {
        refresh()
    }

    private fun refresh() {
        _state.value = NameSearchState.Loading
        viewModelScope.launch {
            val status = withContext(Dispatchers.IO) { NameIndexRepository.status(getApplication()) }
            if (!status.installed) {
                _state.value = NameSearchState.NotInstalled
                return@launch
            }
            withContext(Dispatchers.IO) { NameIndexRepository.preload(getApplication()) }
            val index = NameIndexRepository.cachedIndex()
            if (index == null) {
                _state.value = NameSearchState.NotInstalled
            } else {
                _state.value = NameSearchState.Ready(status, index, emptyList(), "")
            }
        }
    }

    fun download() {
        if (busy()) return
        searchJob?.cancel()
        _state.value = NameSearchState.Downloading(0)
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    NameIndexRepository.download(getApplication()) { percent ->
                        _state.postValue(NameSearchState.Downloading(percent))
                    }
                }
                val status = withContext(Dispatchers.IO) { NameIndexRepository.status(getApplication()) }
                withContext(Dispatchers.IO) { NameIndexRepository.preload(getApplication()) }
                val index = NameIndexRepository.cachedIndex()
                if (index == null) {
                    _state.value = NameSearchState.Failed(NameIndexRepository.Error.READ)
                } else {
                    _state.value = NameSearchState.Ready(status, index, emptyList(), "")
                }
            } catch (e: NameIndexRepository.NameIndexException) {
                _state.value = NameSearchState.Failed(e.error)
            } catch (_: Exception) {
                _state.value = NameSearchState.Failed(NameIndexRepository.Error.READ)
            }
        }
    }

    fun delete() {
        if (busy()) return
        searchJob?.cancel()
        viewModelScope.launch {
            withContext(Dispatchers.IO) { NameIndexRepository.delete(getApplication()) }
            _state.value = NameSearchState.NotInstalled
        }
    }

    fun search(query: String) {
        val ready = _state.value as? NameSearchState.Ready ?: return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val results = withContext(Dispatchers.Default) { ready.index.search(query) }
            _state.value = ready.copy(results = results, query = query)
        }
    }

    fun select(codePoint: Int) {
        CodePointPreferences(getApplication()).pendingCodePoint = codePoint
    }

    private fun busy(): Boolean =
        _state.value is NameSearchState.Loading || _state.value is NameSearchState.Downloading
}
