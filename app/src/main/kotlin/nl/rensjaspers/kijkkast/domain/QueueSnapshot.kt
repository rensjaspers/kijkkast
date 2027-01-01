package nl.rensjaspers.kijkkast.domain

import kotlinx.serialization.Serializable

@Serializable
data class QueueSnapshot(
    val originalIds: List<String>,
    val orderIds: List<String>,
    val currentId: String,
    val isShuffled: Boolean,
    val repeat: RepeatMode,
    val shuffleSeed: Int,
)
