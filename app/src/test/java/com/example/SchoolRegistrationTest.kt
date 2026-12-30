package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.KidzoRole
import com.example.data.SessionAccess
import com.example.ui.KidzoUiState
import com.example.ui.screens.RoleHubScreen
import com.example.ui.screens.SchoolRegistrationScreen
import com.example.ui.theme.KidzoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SchoolRegistrationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `missing required fields block submit and email is locked`() {
        var submitted = false

        composeRule.setContent {
            KidzoTheme {
                SchoolRegistrationScreen(
                    email = "admin@sunrise.test",
                    initialAdminName = "",
                    isSubmitting = false,
                    errorMessage = null,
                    onSubmit = { _, _, _, _, _, _ -> submitted = true },
                    onSignOut = {},
                )
            }
        }

        composeRule.onNodeWithTag("reg_email_input")
            .performScrollTo()
            .assertIsNotEnabled()
            .assertTextContains("admin@sunrise.test")

        composeRule.onNodeWithTag("reg_submit_button")
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithTag("reg_error_banner").assertIsDisplayed()
        assertFalse("Form should not submit with empty fields", submitted)
    }

    @Test
    fun `valid registration submits trimmed values`() {
        var captured: List<String>? = null

        composeRule.setContent {
            KidzoTheme {
                SchoolRegistrationScreen(
                    email = "admin@sunrise.test",
                    initialAdminName = "Ravi Kumar",
                    isSubmitting = false,
                    errorMessage = null,
                    onSubmit = { schoolName, displayName, area, address, adminName, phone ->
                        captured = listOf(schoolName, displayName, area, address, adminName, phone)
                    },
                    onSignOut = {},
                )
            }
        }

        composeRule.onNodeWithTag("reg_school_name_input")
            .performScrollTo()
            .performTextInput("  Sunrise Public School  ")
        composeRule.onNodeWithTag("reg_app_display_name_input")
            .performScrollTo()
            .performTextInput("  Sunrise  ")
        composeRule.onNodeWithTag("reg_area_input")
            .performScrollTo()
            .performTextInput("Madhapur")
        composeRule.onNodeWithTag("reg_address_input")
            .performScrollTo()
            .performTextInput("12 Main Road, Hyderabad")
        composeRule.onNodeWithTag("reg_phone_input")
            .performScrollTo()
            .performTextInput("9876543210")

        composeRule.onNodeWithTag("reg_submit_button")
            .performScrollTo()
            .performClick()

        assertTrue("Expected onSubmit to be invoked", captured != null)
        assertEquals(
            listOf(
                "Sunrise Public School",
                "Sunrise",
                "Madhapur",
                "12 Main Road, Hyderabad",
                "Ravi Kumar",
                "9876543210",
            ),
            captured,
        )
    }

    @Test
    fun `RoleHub header displays Kidzo and school app display name instead of email`() {
        val state = KidzoUiState(
            isResolvingRole = false,
            access = SessionAccess(
                uid = "admin_1",
                email = "secret-admin@sunrise.test",
                displayName = "Ravi Kumar",
                role = KidzoRole.ADMIN,
                schoolId = "sch_123",
                schoolDisplayName = "Sunrise",
                schoolName = "Sunrise Public School",
            ),
        )

        composeRule.setContent {
            KidzoTheme {
                RoleHubScreen(
                    uiState = state,
                    onOpenBuses = {},
                    onOpenDrivers = {},
                    onOpenParents = {},
                    onReplayIntro = {},
                    onSignOut = {},
                )
            }
        }

        composeRule.onNodeWithText("Kidzo").assertIsDisplayed()
        composeRule.onNodeWithText("Sunrise").assertIsDisplayed()
        composeRule.onNodeWithText("secret-admin@sunrise.test").assertDoesNotExist()
    }
}
