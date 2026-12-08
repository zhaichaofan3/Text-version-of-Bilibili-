package com.example.bilitext

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** 应用界面语言。 */
internal enum class AppLanguage(val key: String, val label: String) {
    CHINESE("zh", "中文"),
    ENGLISH("en", "English");

    companion object {
        const val PREFS_KEY = "app_language"

        fun fromKey(key: String?): AppLanguage =
            entries.firstOrNull { it.key == key } ?: CHINESE
    }
}

/** 全局界面语言；在 Composable 中经 tr() 读取时会自动订阅变化。 */
internal var appLanguage by mutableStateOf(AppLanguage.CHINESE)

/** 供数据解析等后台线程读取的语言快照。 */
@Volatile
private var languageSnapshot = AppLanguage.CHINESE

internal fun loadAppLanguage(context: Context): AppLanguage {
    val key = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
        .getString(AppLanguage.PREFS_KEY, null)
    return AppLanguage.fromKey(key)
}

internal fun initAppLanguage(context: Context) {
    val language = loadAppLanguage(context)
    appLanguage = language
    languageSnapshot = language
}

internal fun setAppLanguage(context: Context, language: AppLanguage) {
    appLanguage = language
    languageSnapshot = language
    context.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit()
        .putString(AppLanguage.PREFS_KEY, language.key).apply()
}

/** 以中文原文为键返回当前界面语言文案；中文模式直接返回原文。 */
internal fun tr(key: String, vararg args: Any?): String {
    val template = if (appLanguage == AppLanguage.ENGLISH) englishStrings[key] ?: key else key
    return if (args.isEmpty()) template else String.format(template, *args)
}

/** 供数据解析、通知等后台线程使用，不读取 Compose 状态。 */
internal fun currentUiLanguage(): AppLanguage = languageSnapshot

/** 供数据解析、通知等后台线程使用，不读取 Compose 状态。 */
internal fun trOffMain(key: String, vararg args: Any?): String {
    val template = if (languageSnapshot == AppLanguage.ENGLISH) englishStrings[key] ?: key else key
    return if (args.isEmpty()) template else String.format(template, *args)
}

/** 供通知、后台任务等不便依赖 Compose 状态的位置使用，语言取自本机偏好。 */
internal fun trIn(context: Context, key: String, vararg args: Any?): String {
    val template = if (loadAppLanguage(context) == AppLanguage.ENGLISH) englishStrings[key] ?: key else key
    return if (args.isEmpty()) template else String.format(template, *args)
}
