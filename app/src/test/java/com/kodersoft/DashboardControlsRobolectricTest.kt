package com.kodersoft

import android.app.Application
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.kodersoft.core.data.SettingsRepository
import com.kodersoft.core.ui.theme.StrikeMotionTheme
import com.kodersoft.games.bowling.StrikeMotionViewModel
import com.kodersoft.games.registry.DashboardLayoutMode
import com.kodersoft.games.registry.DashboardSortMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class DashboardControlsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun waitForCondition(timeoutMillis: Long = 5_000, condition: () -> Boolean) {
        composeRule.waitUntil(timeoutMillis = timeoutMillis) {
            composeRule.waitForIdle()
            condition()
        }
    }

    @Test
    fun dashboardButtonsAndCategoryFilteringRespondInNavHost() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val settingsRepository = SettingsRepository(app)
        runBlocking {
            settingsRepository.setTutorialCompleted(true)
        }
        val viewModel = StrikeMotionViewModel(app, settingsRepository)

        composeRule.setContent {
            StrikeMotionTheme {
                StrikeMotionApp(
                    onApplyOrientation = {},
                    viewModel = viewModel,
                    cloudViewModel = null,
                    currentUserId = "test-user"
                )
            }
        }

        waitForCondition {
            composeRule.onAllNodesWithTag("home_flip_camera_chip").fetchSemanticsNodes().isNotEmpty()
        }

        // 1. Camera Front/Back chip flips lens reactively inside NavHost
        composeRule.onNodeWithTag("home_flip_camera_chip")
            .performScrollTo()
            .assertIsDisplayed()
            .assert(hasText("Back"))
        composeRule.onNodeWithTag("home_flip_camera_chip").performClick()
        waitForCondition {
            composeRule.onAllNodes(hasTestTag("home_flip_camera_chip") and hasText("Front"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("home_flip_camera_chip").performClick()
        waitForCondition {
            composeRule.onAllNodes(hasTestTag("home_flip_camera_chip") and hasText("Back"))
                .fetchSemanticsNodes().isNotEmpty()
        }

        // 2. Layout switcher buttons: Grid, List, Tiles
        composeRule.onNodeWithTag("dashboard_layout_grid").performScrollTo().performClick()
        waitForCondition {
            viewModel.dashboardPreferences.value.layoutMode == DashboardLayoutMode.GRID &&
                composeRule.onAllNodesWithText("Play").fetchSemanticsNodes().isEmpty()
        }
        assertEquals(DashboardLayoutMode.GRID, viewModel.dashboardPreferences.value.layoutMode)

        composeRule.onNodeWithTag("dashboard_layout_list").performScrollTo().performClick()
        waitForCondition {
            viewModel.dashboardPreferences.value.layoutMode == DashboardLayoutMode.LIST &&
                composeRule.onAllNodes(hasText("0 plays", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(DashboardLayoutMode.LIST, viewModel.dashboardPreferences.value.layoutMode)

        composeRule.onNodeWithTag("dashboard_layout_tile").performScrollTo().performClick()
        waitForCondition {
            viewModel.dashboardPreferences.value.layoutMode == DashboardLayoutMode.TILE &&
                composeRule.onAllNodes(hasText("10-frame arcade lanes", substring = true))
                    .fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(DashboardLayoutMode.TILE, viewModel.dashboardPreferences.value.layoutMode)

        // 3. Sort pills: Recent, Featured, Most Played, Category
        composeRule.onNodeWithTag("dashboard_sort_recently_played").performScrollTo().performClick()
        waitForCondition {
            viewModel.dashboardPreferences.value.sortMode == DashboardSortMode.RECENTLY_PLAYED
        }

        composeRule.onNodeWithTag("dashboard_sort_featured").performScrollTo().performClick()
        waitForCondition {
            viewModel.dashboardPreferences.value.sortMode == DashboardSortMode.FEATURED
        }

        composeRule.onNodeWithTag("dashboard_sort_most_played").performScrollTo().performClick()
        waitForCondition {
            viewModel.dashboardPreferences.value.sortMode == DashboardSortMode.MOST_PLAYED
        }

        composeRule.onNodeWithTag("dashboard_sort_category").performScrollTo().performClick()
        waitForCondition {
            viewModel.dashboardPreferences.value.sortMode == DashboardSortMode.CATEGORY &&
                composeRule.onAllNodesWithTag("dashboard_category_filter_sports").fetchSemanticsNodes().isNotEmpty()
        }

        // 4. Category filter chip: clicking Sports filters to Sports games and clicking again clears
        composeRule.onNodeWithTag("home_play_balloon_button").assertExists()
        composeRule.onNodeWithTag("dashboard_category_filter_sports").performScrollTo().performClick()
        waitForCondition {
            viewModel.dashboardPreferences.value.selectedCategory == "Sports" &&
                composeRule.onAllNodesWithTag("home_play_balloon_button").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("home_play_button").assertExists()

        // Clicking Sports again clears filter and restores non-Sports games
        composeRule.onNodeWithTag("dashboard_category_filter_sports").performScrollTo().performClick()
        waitForCondition {
            viewModel.dashboardPreferences.value.selectedCategory == null &&
                composeRule.onAllNodesWithTag("home_play_balloon_button").fetchSemanticsNodes().isNotEmpty()
        }

        // 5. Group toggle + clicking Sports category header
        composeRule.onNodeWithTag("dashboard_group_category_toggle").performScrollTo().performClick()
        waitForCondition {
            viewModel.dashboardPreferences.value.groupByCategory &&
                composeRule.onAllNodesWithTag("dashboard_category_header_sports").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(viewModel.dashboardPreferences.value.groupByCategory)

        composeRule.onNodeWithTag("dashboard_category_header_sports").performScrollTo().performClick()
        waitForCondition {
            viewModel.dashboardPreferences.value.selectedCategory == "Sports" &&
                composeRule.onAllNodesWithTag("home_play_balloon_button").fetchSemanticsNodes().isEmpty()
        }

        // Un-grouping clears category filter and switches back to Group
        composeRule.onNodeWithTag("dashboard_group_category_toggle").performScrollTo().performClick()
        waitForCondition {
            !viewModel.dashboardPreferences.value.groupByCategory &&
                viewModel.dashboardPreferences.value.selectedCategory == null
        }
        assertFalse(viewModel.dashboardPreferences.value.groupByCategory)
    }
}
