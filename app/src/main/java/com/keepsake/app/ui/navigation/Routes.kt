package com.keepsake.app.ui.navigation

import kotlinx.serialization.Serializable

/**
 * Type-safe Navigation Compose routes for Keepsake (SPEC.md Section 12.1).
 */
sealed interface KeepsakeRoute {
    // Primary 5-slot floating bottom bar destinations
    @Serializable
    data object Journal : KeepsakeRoute

    @Serializable
    data object Notes : KeepsakeRoute

    @Serializable
    data object Search : KeepsakeRoute

    @Serializable
    data object Focus : KeepsakeRoute

    @Serializable
    data object Profile : KeepsakeRoute

    // Full-screen editor & detail destinations
    @Serializable
    data class EntryNew(
        val kind: String = "story",
        val date: String? = null,
        val eventId: String? = null
    ) : KeepsakeRoute

    @Serializable
    data class EntryDetail(val id: String) : KeepsakeRoute

    @Serializable
    data class EventNew(val date: String? = null) : KeepsakeRoute

    @Serializable
    data class EventDetail(val id: String) : KeepsakeRoute

    @Serializable
    data class EventEdit(val id: String) : KeepsakeRoute

    // Management destinations
    @Serializable
    data object Tags : KeepsakeRoute

    @Serializable
    data object People : KeepsakeRoute

    @Serializable
    data object Trash : KeepsakeRoute
}
