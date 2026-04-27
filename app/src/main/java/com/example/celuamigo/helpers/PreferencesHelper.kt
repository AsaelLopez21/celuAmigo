package com.example.celuamigo.helpers

import android.content.Context
import android.content.SharedPreferences

/**
 * Ayudante para gestionar las preferencias compartidas de la aplicación.
 */
object PreferencesHelper {

    private const val PREFS_NAME = "celuamigo_prefs"
    private const val KEY_FAVORITES = "favorite_contacts"
    private const val KEY_BUBBLE_ORDER = "bubble_action_order"
    private const val KEY_SETUP_COMPLETE = "setup_complete"
    private const val KEY_DARK_THEME = "dark_theme"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun isSetupComplete(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_SETUP_COMPLETE, false)
    }

    fun setSetupComplete(context: Context, complete: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_SETUP_COMPLETE, complete).apply()
    }

    fun isDarkTheme(context: Context, systemDark: Boolean): Boolean {
        return getPrefs(context).getBoolean(KEY_DARK_THEME, systemDark)
    }

    fun setDarkTheme(context: Context, dark: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_DARK_THEME, dark).apply()
    }

    fun getFavoriteContactIds(context: Context): Set<String> {
        return getPrefs(context).getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet()
    }

    fun saveFavoriteContactIds(context: Context, ids: Set<String>) {
        getPrefs(context).edit()
            .putStringSet(KEY_FAVORITES, ids)
            .apply()
    }

    fun toggleFavorite(context: Context, contactId: String) {
        val current = getFavoriteContactIds(context).toMutableSet()
        if (current.contains(contactId)) {
            current.remove(contactId)
        } else {
            current.add(contactId)
        }
        saveFavoriteContactIds(context, current)
    }

    fun getBubbleActionOrder(context: Context): List<String> {
        val orderString = getPrefs(context).getString(KEY_BUBBLE_ORDER, null)
        return orderString?.split(",") ?: getDefaultBubbleOrder()
    }

    fun saveBubbleActionOrder(context: Context, order: List<String>) {
        val orderString = order.joinToString(",")
        getPrefs(context).edit()
            .putString(KEY_BUBBLE_ORDER, orderString)
            .apply()
    }

    private fun getDefaultBubbleOrder(): List<String> {
        return listOf("call", "dial", "messages", "settings", "fix", "close")
    }
}
