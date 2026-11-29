package com.geno1024.ai.upermime.unihan

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.geno1024.ai.upermime.core.UnihanData
import com.geno1024.ai.upermime.core.UnihanEntry
import com.geno1024.ai.upermime.core.UnihanSearchField
import com.geno1024.ai.upermime.shortcuts.CodePointPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UnihanSearchState {
    data object Loading : UnihanSearchState

    data object NoData : UnihanSearchState

    data class Ready(
        val entries: Map<Int, UnihanEntry>,
        val results: List<Int>,
        val query: String,
    ) : UnihanSearchState
}

class UnihanSearchViewModel(app: Application) : AndroidViewModel(app) {
    private val _state = MutableLiveData<UnihanSearchState>(UnihanSearchState.Loading)
    val state: LiveData<UnihanSearchState> = _state

    private var entries: Map<Int, UnihanEntry>? = null
    private var searchIndex: UnihanData.SearchIndex? = null
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            val installed = withContext(Dispatchers.IO) {
                UnihanRepository.status(getApplication()).installed
            }
            if (!installed) {
                _state.value = UnihanSearchState.NoData
                return@launch
            }
            withContext(Dispatchers.IO) { UnihanRepository.preload(getApplication()) }
            val loaded = UnihanRepository.cachedEntries()
            if (loaded == null) {
                _state.value = UnihanSearchState.NoData
            } else {
                entries = loaded
                withContext(Dispatchers.Default) { searchIndex = UnihanData.buildSearchIndex(loaded) }
                _state.value = UnihanSearchState.Ready(loaded, emptyList(), "")
            }
        }
    }

    fun search(query: String, field: UnihanSearchField) {
        val index = searchIndex ?: return
        val loaded = entries ?: return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val results = withContext(Dispatchers.Default) { index.search(query, field) }
            _state.value = UnihanSearchState.Ready(loaded, results, query)
        }
    }

    fun select(codePoint: Int) {
        CodePointPreferences(getApplication()).pendingCodePoint = codePoint
    }
}
