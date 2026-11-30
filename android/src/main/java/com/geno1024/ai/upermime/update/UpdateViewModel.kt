package com.geno1024.ai.upermime.update

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.geno1024.ai.upermime.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * Channel A per the org rules: metadata comes only from GitHub's API, and the
 * installed version only from PackageManager. `check()` runs in init; opening
 * the page again uses [recheckIfStale] so it cannot poll every second.
 */
class UpdateViewModel(app: Application) : AndroidViewModel(app) {
    private val settings = UpdateSettings(app)
    private val checker = UpdateChecker()
    private val downloader = UpdateDownloader()
    private val updatesDir = File(app.cacheDir, "updates")

    private val _state = MutableLiveData<UpdateState>(UpdateState.Idle)
    val state: LiveData<UpdateState> = _state

    val mirrorPrefix: String get() = settings.mirrorPrefix

    val channel: UpdateChannel get() = settings.channel

    init {
        check()
    }

    fun recheckIfStale(nowMillis: Long = System.currentTimeMillis()) {
        if (busy()) return
        if (nowMillis - settings.lastCheckAt < REVISIT_AFTER_MILLIS) return
        check()
    }

    fun check() {
        if (busy()) return
        settings.lastCheckAt = System.currentTimeMillis()
        _state.value = UpdateState.Checking
        viewModelScope.launch {
            try {
                val release = withContext(Dispatchers.IO) { checker.latest(channel) }
                val current = installedVersion()
                if (current == null) {
                    _state.value = UpdateState.Failed(UpdateError.VERSION)
                    return@launch
                }
                _state.value = if (release.version > current) {
                    UpdateState.Available(
                        release,
                        dismissed = settings.isDismissed(channel, release.version.base),
                    )
                } else {
                    UpdateState.UpToDate(release.version)
                }
            } catch (e: UpdateException) {
                _state.value = UpdateState.Failed(e.error)
            } catch (_: IOException) {
                _state.value = UpdateState.Failed(UpdateError.NETWORK)
            } catch (_: Exception) {
                _state.value = UpdateState.Failed(UpdateError.UNREADABLE)
            }
        }
    }

    fun download() {
        val available = _state.value as? UpdateState.Available ?: return
        if (busy()) return
        _state.value = UpdateState.Downloading(available.release, 0)
        viewModelScope.launch {
            try {
                val apk = withContext(Dispatchers.IO) {
                    downloader.download(
                        available.release.asset,
                        updatesDir,
                        Mirrors.candidates(settings.mirrorPrefix),
                    ) { percent ->
                        _state.postValue(UpdateState.Downloading(available.release, percent))
                    }
                }
                _state.value = UpdateState.Ready(available.release, apk)
            } catch (e: UpdateException) {
                _state.value = UpdateState.Failed(e.error)
            } catch (_: IOException) {
                _state.value = UpdateState.Failed(UpdateError.DOWNLOAD)
            } catch (_: Exception) {
                _state.value = UpdateState.Failed(UpdateError.DOWNLOAD)
            }
        }
    }

    fun install(activity: Activity) {
        val ready = _state.value as? UpdateState.Ready ?: return
        when (UpdateInstaller.install(activity, ready.apk)) {
            InstallOutcome.LAUNCHED -> _state.value = ready.copy(
                message = getApplication<Application>().getString(R.string.update_install_launched),
            )

            InstallOutcome.NEEDS_PERMISSION -> _state.value = ready.copy(needsPermission = true)

            InstallOutcome.UNAVAILABLE -> _state.value = UpdateState.Failed(UpdateError.INSTALL)
        }
    }

    fun dismiss() {
        val available = _state.value as? UpdateState.Available ?: return
        settings.setDismissed(channel, available.release.version.base)
        _state.value = available.copy(dismissed = true)
    }

    fun setMirrorPrefix(prefix: String) {
        settings.mirrorPrefix = prefix
    }

    /** Switching stream is an explicit request, so it checks again right away. */
    fun setChannel(value: UpdateChannel) {
        if (value == channel || busy()) return
        settings.channel = value
        _state.value = UpdateState.Idle
        check()
    }

    fun dismissError() {
        if (_state.value is UpdateState.Failed) _state.value = UpdateState.Idle
    }

    private fun busy(): Boolean =
        _state.value is UpdateState.Checking || _state.value is UpdateState.Downloading

    private fun installedVersion(): AppVersion? = runCatching {
        val app = getApplication<Application>()
        val info = app.packageManager.getPackageInfo(app.packageName, 0)
        // Never a second copy of the version: PackageManager is authoritative.
        AppVersion.parse(info.versionName.orEmpty())
    }.getOrNull()

    private companion object {
        const val REVISIT_AFTER_MILLIS = 30 * 60 * 1000L
    }
}
