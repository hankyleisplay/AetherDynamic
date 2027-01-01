package com.aether.dynamic.ui

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Three display modes for the collapsible Liquid Glass navigation sidebar on tablets & wide layouts. */
enum class NavigationSidebarMode {
    EXPANDED,
    COMPACT,
    COLLAPSED,
}

/** Pure JVM-testable width geometry and transition rules for [NavigationSidebarMode]. */
object NavigationSidebarSpec {
    const val EXPANDED_WIDTH_DP = 212f
    const val COMPACT_WIDTH_DP = 76f
    const val COLLAPSED_WIDTH_DP = 0f
    const val OUTER_GUTTER_DP = 16f

    fun widthDp(mode: NavigationSidebarMode): Float = when (mode) {
        NavigationSidebarMode.EXPANDED -> EXPANDED_WIDTH_DP
        NavigationSidebarMode.COMPACT -> COMPACT_WIDTH_DP
        NavigationSidebarMode.COLLAPSED -> COLLAPSED_WIDTH_DP
    }

    fun outerGutterDp(mode: NavigationSidebarMode): Float = when (mode) {
        NavigationSidebarMode.COLLAPSED -> 0f
        NavigationSidebarMode.EXPANDED,
        NavigationSidebarMode.COMPACT,
        -> OUTER_GUTTER_DP
    }

    fun collapseStep(mode: NavigationSidebarMode): NavigationSidebarMode = when (mode) {
        NavigationSidebarMode.EXPANDED -> NavigationSidebarMode.COMPACT
        NavigationSidebarMode.COMPACT -> NavigationSidebarMode.COLLAPSED
        NavigationSidebarMode.COLLAPSED -> NavigationSidebarMode.COLLAPSED
    }

    fun expandStep(mode: NavigationSidebarMode): NavigationSidebarMode = when (mode) {
        NavigationSidebarMode.COLLAPSED -> NavigationSidebarMode.COMPACT
        NavigationSidebarMode.COMPACT -> NavigationSidebarMode.EXPANDED
        NavigationSidebarMode.EXPANDED -> NavigationSidebarMode.EXPANDED
    }

    fun cycleMode(mode: NavigationSidebarMode): NavigationSidebarMode = when (mode) {
        NavigationSidebarMode.EXPANDED -> NavigationSidebarMode.COMPACT
        NavigationSidebarMode.COMPACT -> NavigationSidebarMode.COLLAPSED
        NavigationSidebarMode.COLLAPSED -> NavigationSidebarMode.EXPANDED
    }

    fun parseMode(raw: String?): NavigationSidebarMode {
        val normalized = raw?.trim()?.uppercase() ?: return NavigationSidebarMode.COMPACT
        return NavigationSidebarMode.entries.firstOrNull { it.name == normalized }
            ?: NavigationSidebarMode.COMPACT
    }
}

private val Context.navigationSidebarDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "aether_navigation_prefs",
)

/** Persistent DataStore Preferences wrapper for the user's preferred sidebar mode. */
object NavigationSidebarPrefs {
    private val KEY_SIDEBAR_MODE = stringPreferencesKey("sidebar_mode")

    fun observeMode(context: Context): Flow<NavigationSidebarMode> =
        context.applicationContext.navigationSidebarDataStore.data
            .catch { err ->
                if (err is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw err
                }
            }
            .map { prefs -> NavigationSidebarSpec.parseMode(prefs[KEY_SIDEBAR_MODE]) }

    suspend fun saveMode(context: Context, mode: NavigationSidebarMode) {
        context.applicationContext.navigationSidebarDataStore.edit { prefs ->
            prefs[KEY_SIDEBAR_MODE] = mode.name
        }
    }
}
