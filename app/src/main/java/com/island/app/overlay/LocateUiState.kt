package com.island.app.overlay

import com.island.app.target.Target

/** "Nerede?" eyleminin adımı. */
enum class LocatePhase {
    None,
    Query,
    Choices,
    Marked,
}

/** "Nerede?" eyleminin adadaki görünümü. */
data class LocateUiState(
    val phase: LocatePhase = LocatePhase.None,
    val results: List<Target> = emptyList(),
    val target: Target? = null,
    val message: String? = null,
)
