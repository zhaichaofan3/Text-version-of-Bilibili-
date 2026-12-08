package com.example.bilitext

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageTest {
    @After fun restoreChinese() {
        appLanguage = AppLanguage.CHINESE
    }

    @Test fun unknownLanguageKeyFallsBackToChinese() {
        assertEquals(AppLanguage.CHINESE, AppLanguage.fromKey(null))
        assertEquals(AppLanguage.CHINESE, AppLanguage.fromKey("unknown"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromKey("en"))
    }

    @Test fun chineseModeReturnsOriginalText() {
        appLanguage = AppLanguage.CHINESE
        assertEquals("设置", tr("设置"))
        assertEquals("3 个视频", tr("%d 个视频", 3))
    }

    @Test fun englishModeUsesTranslationAndPlaceholders() {
        appLanguage = AppLanguage.ENGLISH
        assertEquals("Settings", tr("设置"))
        assertEquals("Watch Later", tr("稍后再看"))
        assertEquals("3 videos", tr("%d 个视频", 3))
    }

    @Test fun missingEnglishKeyFallsBackToOriginal() {
        appLanguage = AppLanguage.ENGLISH
        assertEquals("未翻译的键", tr("未翻译的键"))
    }
}
