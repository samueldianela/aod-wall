package dev.samueldianela.aodwall.data

import dev.samueldianela.aodwall.common.AodWallContract

enum class FitMode(val label: String, val contractValue: String) {
    Cover("Cover", AodWallContract.FIT_COVER),
    Fit("Fit", AodWallContract.FIT_CONTAIN);

    companion object {
        fun fromContract(value: String?): FitMode =
            entries.firstOrNull { it.contractValue == value } ?: Cover
    }
}

data class AodSettings(
    val enabled: Boolean = true,
    val fitMode: FitMode = FitMode.Cover,
    val dim: Float = 0.2f,
    val aggressiveHooks: Boolean = false,
)
