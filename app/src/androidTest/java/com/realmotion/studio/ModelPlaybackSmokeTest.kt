package com.realmotion.studio

import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ModelPlaybackSmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun bundledCharacterRendersAndNamedClipsPlay() {
        composeRule.waitUntil(timeoutMillis = 240_000) {
            composeRule.onAllNodesWithText("MODEL READY | 86 CLIPS").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithTag("rendered-frame").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("model-ready").assertTextContains("86 CLIPS")
        composeRule.onNodeWithTag("playback-state").assertTextContains("Animation playing")
        listOf(
            "Idle" to "Idle_Loop",
            "Walk" to "Walk_Loop",
            "Run" to "Sprint_Loop",
            "Dance" to "Dance_Loop",
            "Jump" to "Jump_Loop"
        ).forEach { (button, clipName) ->
            composeRule.onNodeWithTag("animation-presets")
                .performScrollToNode(hasTestTag("preset-$button"))
            composeRule.onNodeWithTag("preset-$button").performClick()
            composeRule.onNodeWithTag("active-clip").assertTextContains(clipName)
            composeRule.onNodeWithTag("playback-state").assertTextContains("Animation playing")
        }
    }
}
