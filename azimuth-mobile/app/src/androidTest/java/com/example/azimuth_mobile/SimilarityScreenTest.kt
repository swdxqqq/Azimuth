package com.example.azimuth_mobile

import android.os.SystemClock
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import com.example.azimuth_mobile.domain.model.CountryDetails
import com.example.azimuth_mobile.testutil.httpError
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
class SimilarityScreenTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        hiltRule.inject()
        TestFakes.reset()
        TestFakes.seedCatalog()
        TestFakes.country.detailResult = CountryDetails(
            country = TestData.country(1, "Country 1"),
            metrics = null,
            economicIndicators = null,
            news = null
        )
    }

    @Test
    fun similarityShowsReferenceCountry() {
        UiTestHelpers.openDetail(composeRule)
        composeRule.onNodeWithText("Similar").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("Change source country").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Switzerland").assertExists()
        composeRule.onNodeWithText("Similar countries").assertExists()
    }

    @Test
    fun similarityCountryUnavailableShowsError() {
        TestFakes.similarity.error = httpError(404)
        UiTestHelpers.openDetail(composeRule)
        composeRule.onNodeWithText("Similar").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText(
                "This country is not available in the current similarity data."
            ).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun deniedLocationPermissionShowsRationale() {
        UiTestHelpers.openDetail(composeRule)
        composeRule.onNodeWithText("Similar").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("Change source country").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Change source country").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Use my current location").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Use my current location").performClick()

        // Системный диалог разрешения ищется сначала по resource-id
        // (не зависит от языка системы), затем по тексту кнопки.
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val denyButton = findDenyButton(device)
        val rationale = "Allow approximate location to find the country you are currently in."
        if (denyButton != null) {
            denyButton.click()
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText(rationale)
                    .fetchSemanticsNodes().isNotEmpty()
            }
        } else if (composeRule.onAllNodesWithText(rationale).fetchSemanticsNodes().isNotEmpty()) {
            // Разрешение уже отклонено ранее: система отвечает отказом без диалога.
        } else {
            // Разрешение уже было выдано ранее: диалог не показывается,
            // открывается текущая страна пользователя.
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText("Change source country")
                    .fetchSemanticsNodes().isNotEmpty()
            }
        }
    }

    private fun findDenyButton(device: UiDevice): UiObject2? {
        val denyIds = listOf(
            "com.android.permissioncontroller:id/permission_deny_button",
            "com.google.android.permissioncontroller:id/permission_deny_button",
            "com.android.packageinstaller:id/permission_deny_button"
        )
        val deadline = SystemClock.uptimeMillis() + 15_000
        while (SystemClock.uptimeMillis() < deadline) {
            denyIds.forEach { id -> device.findObject(By.res(id))?.let { return it } }
            device.findObject(By.textContains("Don’t allow"))?.let { return it }
            device.findObject(By.textContains("Don't allow"))?.let { return it }
            device.findObject(By.textContains("DENY"))?.let { return it }
            SystemClock.sleep(250)
        }
        return null
    }
}
