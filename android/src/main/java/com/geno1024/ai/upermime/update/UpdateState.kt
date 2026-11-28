package com.geno1024.ai.upermime.update

import java.io.File

/** Every visible outcome is a distinct state; failures are never silent. */
sealed interface UpdateState {
    data object Idle : UpdateState

    data object Checking : UpdateState

    data class UpToDate(val version: AppVersion? = null) : UpdateState

    /** Ignoring only silences reminders; the version stays downloadable here. */
    data class Available(val release: ReleaseInfo, val dismissed: Boolean = false) : UpdateState

    data class Downloading(val release: ReleaseInfo, val percent: Int) : UpdateState

    data class Ready(
        val release: ReleaseInfo,
        val apk: File,
        val needsPermission: Boolean = false,
        val message: String? = null,
    ) : UpdateState

    data class Failed(val error: UpdateError) : UpdateState
}
