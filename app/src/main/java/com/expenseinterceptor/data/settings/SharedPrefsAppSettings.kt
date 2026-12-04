package com.expenseinterceptor.data.settings

import android.content.Context
import android.content.SharedPreferences
import com.expenseinterceptor.domain.model.ExpenseCategory
import com.expenseinterceptor.domain.port.AppSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * [AppSettings] kept in SharedPreferences. Read synchronously because the SMS receiver must decide
 * within the broadcast. Not part of the Android backup, so a new phone starts with these off.
 */
@Singleton
class SharedPrefsAppSettings(private val prefs: SharedPreferences) : AppSettings {

  @Inject
  constructor(
    @ApplicationContext context: Context
  ) : this(context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE))

  private val _categories = MutableStateFlow(lines(KEY_CATEGORIES))
  override val customCategories: StateFlow<List<String>> = _categories.asStateFlow()

  private val _trusted =
    MutableStateFlow(
      lines(KEY_TRUSTED)
        .map { it.split(TAB, limit = 2) }
        .filter { it.size == 2 }
        .associate { (merchant, category) -> merchant to category }
    )
  override val trusted: StateFlow<Map<String, String>> = _trusted.asStateFlow()

  private val _appLock = MutableStateFlow(prefs.getBoolean(KEY_LOCK, false))
  override val appLock: StateFlow<Boolean> = _appLock.asStateFlow()

  private val _onboarded = MutableStateFlow(prefs.getBoolean(KEY_ONBOARDED, false))
  override val onboarded: StateFlow<Boolean> = _onboarded.asStateFlow()

  override fun setOnboarded() {
    _onboarded.value = true
    prefs.edit().putBoolean(KEY_ONBOARDED, true).apply()
  }

  private val _saveLocation = MutableStateFlow(prefs.getBoolean(KEY_LOCATION, false))
  override val saveLocation: StateFlow<Boolean> = _saveLocation.asStateFlow()

  override fun addCategory(name: String): Boolean {
    val cleaned = name.trim().replace(WHITESPACE, " ").take(MAX_CATEGORY_LENGTH)
    val taken =
      ExpenseCategory.entries.map { it.displayName } +
        ExpenseCategory.UNCATEGORIZED +
        _categories.value
    if (cleaned.isEmpty() || taken.any { it.equals(cleaned, ignoreCase = true) }) return false
    saveCategories(_categories.value + cleaned)
    return true
  }

  override fun removeCategory(name: String) = saveCategories(_categories.value - name)

  override fun trustedCategory(merchant: String): String? = _trusted.value[keyOf(merchant)]

  override fun trust(merchant: String, category: String) {
    val key = keyOf(merchant)
    if (key.isEmpty()) return
    saveTrusted(_trusted.value + (key to category.replace(TAB, ' ')))
  }

  override fun untrust(merchant: String) = saveTrusted(_trusted.value - keyOf(merchant))

  override fun setAppLock(on: Boolean) {
    _appLock.value = on
    prefs.edit().putBoolean(KEY_LOCK, on).apply()
  }

  override fun setSaveLocation(on: Boolean) {
    _saveLocation.value = on
    prefs.edit().putBoolean(KEY_LOCATION, on).apply()
  }

  private fun saveCategories(list: List<String>) {
    _categories.value = list
    prefs.edit().putString(KEY_CATEGORIES, list.joinToString("\n")).apply()
  }

  private fun saveTrusted(map: Map<String, String>) {
    _trusted.value = map
    prefs
      .edit()
      .putString(KEY_TRUSTED, map.entries.joinToString("\n") { "${it.key}$TAB${it.value}" })
      .apply()
  }

  private fun keyOf(merchant: String): String = merchant.trim().replace(WHITESPACE, " ").lowercase()

  private fun lines(key: String): List<String> =
    prefs.getString(key, null)?.split('\n')?.filter { it.isNotBlank() }.orEmpty()

  private companion object {
    const val PREFS_NAME = "app_settings"
    const val KEY_CATEGORIES = "custom_categories"
    const val KEY_TRUSTED = "trusted_merchants"
    const val KEY_LOCK = "app_lock"
    const val KEY_ONBOARDED = "onboarded"
    const val KEY_LOCATION = "save_location"
    const val TAB = '\t'
    const val MAX_CATEGORY_LENGTH = 24
    val WHITESPACE = Regex("""\s+""")
  }
}
