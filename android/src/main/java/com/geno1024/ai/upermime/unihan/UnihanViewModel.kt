package com.geno1024.ai.upermime.unihan

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UnihanState {
    data object Loading : UnihanState

    data object NotInstalled : UnihanState

    data class Installed(val status: UnihanRepository.Status) : UnihanState

    data class Downloading(val percent: Int) : UnihanState

    data class Failed(val error: UnihanRepository.Error) : UnihanState
}

class UnihanViewModel(app: Application) : AndroidViewModel(app) {
    private val _state = MutableLiveData<UnihanState>(UnihanState.Loading)
    val state: LiveData<UnihanState> = _state

    init {
        refresh()
    }

    private fun refresh() {
        _state.value = UnihanState.Loading
        viewModelScope.launch {
            val status = withContext(Dispatchers.IO) { UnihanRepository.status(getApplication()) }
            _state.value = if (status.installed) {
                UnihanState.Installed(status)
            } else {
                UnihanState.NotInstalled
            }
        }
    }

    fun download() {
        if (busy()) return
        _state.value = UnihanState.Downloading(0)
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    UnihanRepository.download(getApplication()) { percent ->
                        _state.postValue(UnihanState.Downloading(percent))
                    }
                }
                val status = withContext(Dispatchers.IO) { UnihanRepository.status(getApplication()) }
                _state.value = UnihanState.Installed(status)
            } catch (e: UnihanRepository.UnihanException) {
                _state.value = UnihanState.Failed(e.error)
            } catch (_: Exception) {
                _state.value = UnihanState.Failed(UnihanRepository.Error.READ)
            }
        }
    }

    fun delete() {
        if (busy()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { UnihanRepository.delete(getApplication()) }
            _state.value = UnihanState.NotInstalled
        }
    }

    fun dismissError() {
        if (_state.value is UnihanState.Failed) refresh()
    }

    private fun busy(): Boolean =
        _state.value is UnihanState.Loading || _state.value is UnihanState.Downloading
}
