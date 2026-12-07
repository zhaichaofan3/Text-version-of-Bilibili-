package com.example.bilitext

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeDisplayOptionsTest {
    @Test fun recommendDisablesOverviewSections() {
        val options = HomeDisplayOptions(recommend = true).normalized()
        assertTrue(options.recommend)
        assertFalse(options.usage)
        assertFalse(options.categories)
        assertFalse(options.watchLater)
    }

    @Test fun overviewSectionsStayWhenRecommendOff() {
        val options = HomeDisplayOptions().normalized()
        assertTrue(options.usage)
        assertTrue(options.categories)
        assertTrue(options.watchLater)
        assertFalse(options.recommend)
    }

    @Test fun coverSettingIsIndependentFromRecommendation() {
        val options = HomeDisplayOptions(recommend = true, covers = true).normalized()
        assertTrue(options.recommend)
        assertTrue(options.covers)
    }

    @Test fun unknownRecommendSourceFallsBackToAll() {
        assertEquals(RecommendationSource.ALL, RecommendationSource.normalize(null))
        assertEquals(RecommendationSource.ALL, RecommendationSource.normalize("unknown"))
        assertEquals(RecommendationSource.FOLLOWING, RecommendationSource.normalize("following"))
        assertEquals(RecommendationSource.SELECTED, RecommendationSource.normalize("selected"))
    }
}
