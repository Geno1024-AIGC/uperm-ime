package com.geno1024.ai.upermime.update

/**
 * Which GitHub release stream the app follows. Both channels are still the
 * same update protocol: metadata only from the API, mirrors only for APK bytes.
 * The only difference is the `prerelease` flag used to filter releases.
 */
enum class UpdateChannel(val prerelease: Boolean) {
    CANARY(true),
    STABLE(false),
    ;

    companion object {
        /** Unknown or missing stored values fall back to the rolling canary. */
        fun parse(value: String?): UpdateChannel =
            entries.firstOrNull { it.name == value } ?: CANARY
    }
}
