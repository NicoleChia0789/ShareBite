package com.sharebite.app

import androidx.compose.ui.test.*
import androidx.compose.ui.graphics.asAndroidBitmap
import android.graphics.Bitmap
import java.io.File
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import android.view.inputmethod.InputMethodManager
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sharebite.app.data.remote.BackendProvider
import com.sharebite.app.data.repository.*
import com.sharebite.app.data.session.CurrentUser
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OfflineUiTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private val reset = object : ExternalResource() {
        override fun before() {
            BackendProvider.initialize(InstrumentationRegistry.getInstrumentation().targetContext)
            runBlocking { BackendProvider.resetDemoData() }
            CurrentUser.logout()
        }
        override fun after() { CurrentUser.logout() }
    }
    @get:Rule val rules: RuleChain = RuleChain.outerRule(reset).around(compose)
    private fun click(text: String) {
        val node=compose.onNodeWithText(text).assertExists()
        if (runCatching { node.assertIsDisplayed() }.isFailure) node.performScrollTo()
        node.performClick()
    }
    private fun clickOrder(foodName: String) {
        val node = compose.onNodeWithText(foodName, substring = true)
        if (runCatching { node.assertIsDisplayed() }.isFailure) node.performScrollTo()
        node.performClick()
    }
    private fun browseBakeryFood(foodName: String) {
        click("Bakery")
        waitFor(foodName)
        click(foodName)
    }
    private fun waitFor(text: String) {
        try {
            compose.waitUntil(60_000) { compose.onAllNodesWithText(text,substring=true).fetchSemanticsNodes().isNotEmpty() }
        } catch (error: Throwable) {
            File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir,"ui-failure.txt")
                .writeText("Waiting for: $text\n" + compose.onRoot(useUnmergedTree=true).printToString())
            throw error
        }
    }
    private fun login(role: String) {
        click("Use $role")
        click("Sign In →")
        compose.waitUntil(120_000) { CurrentUser.getUserRole()==role.lowercase() }
        compose.onNodeWithContentDescription("Logout", useUnmergedTree = true).assertExists()
        val directory = File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir,"screenshots").apply { mkdirs() }
        File(directory,"${role.lowercase()}.png").outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG,100,it)
        }
    }
    private fun logout() {
        compose.onNodeWithContentDescription("Home", useUnmergedTree = true).performClick()
        compose.onNodeWithContentDescription("Logout", useUnmergedTree = true).performClick()
        click("Log out")
        waitFor("Welcome back")
    }
    private fun field(label: String, value: String) {
        compose.onNode(hasSetTextAction() and hasText(label)).performScrollTo().performTextReplacement(value)
        compose.runOnUiThread {
            compose.activity.getSystemService(InputMethodManager::class.java)
                .hideSoftInputFromWindow(compose.activity.window.decorView.windowToken,0)
            compose.activity.currentFocus?.clearFocus()
        }
    }

    @Test fun merchantPublishesThroughThreeStepForm() {
        login("Merchant")
        compose.onNodeWithContentDescription("My Listings", useUnmergedTree = true).performClick()
        compose.onNodeWithContentDescription("Add Donation", useUnmergedTree = true).performClick()
        field("Food Name","UI Donation")
        field("Description","Food created through the demo form")
        click("Prepared Meals")
        field("Quantity","12")
        click("Next")
        click("Use demo pickup details")
        click("Next")
        click("Publish Listing")
        compose.waitUntil(30_000) { runBlocking { MerchantRepository().getMyListings().any{it.foodName=="UI Donation"} } }
        val item=runBlocking { MerchantRepository().getMyListings().first{it.foodName=="UI Donation"} }
        assertEquals(12,item.remainingQuantity)
        logout()
    }

    @Test fun userReservesThenMerchantCompletesAndUserViewsHistory() {
        login("User")
        compose.onNodeWithContentDescription("Browse", useUnmergedTree = true).performClick()
        browseBakeryFood("Demo Bread")
        waitFor("Reserve Now"); click("Reserve Now")
        waitFor("Confirm")
        compose.waitUntil(60_000) { compose.onAllNodes(hasText("Confirm") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        click("Confirm")
        waitFor("Confirm Reservation")
        // The confirmation dialog and form can both contain Confirm.
        compose.onAllNodesWithText("Confirm").onLast().performClick()
        compose.waitUntil(30_000) { runBlocking { ReservationRepository().getMyReservations().isNotEmpty() } }
        val id=runBlocking { ReservationRepository().getMyReservations().single().id }
        logout()
        login("Merchant")
        compose.onNodeWithContentDescription("Orders", useUnmergedTree = true).performClick()
        waitFor("Demo Bread"); clickOrder("Demo Bread")
        waitFor("Mark as Picked Up"); click("Mark as Picked Up")
        compose.waitUntil(30_000) { runBlocking { MerchantRepository().getMyReservations().first{it.id==id}.status=="Completed" } }
        logout(); login("User")
        compose.onNodeWithContentDescription("Profile", useUnmergedTree = true).performClick()
        click("Reservation History")
        waitFor("Demo Bread")
        compose.onAllNodesWithText("Completed",substring=true).onFirst().assertExists()
    }

    @Test fun charityAppliesThenMerchantCompletesPickup() {
        login("Charity")
        compose.onNodeWithContentDescription("Browse", useUnmergedTree = true).performClick()
        waitFor("Demo Rice Meals"); click("Demo Rice Meals")
        waitFor("Apply for this food"); click("Apply for this food")
        waitFor("People served")
        field("People served","4")
        click("Submit request")
        compose.waitUntil(30_000) { runBlocking { CharityRepository().getMyRequests().isNotEmpty() } }
        val id=runBlocking { CharityRepository().getMyRequests().single().id }
        logout(); login("Merchant")
        compose.onNodeWithContentDescription("Orders", useUnmergedTree = true).performClick()
        waitFor("Demo Rice Meals"); clickOrder("Demo Rice Meals")
        waitFor("Mark as Picked Up"); click("Mark as Picked Up")
        compose.waitUntil(30_000) { runBlocking { MerchantRepository().getMyAllRequests().first{it.id==id}.status=="Completed" } }
        logout(); login("Charity")
        assertEquals(1,runBlocking { CharityRepository().getMyRequestCounts()["completed"] })
    }

    @Test fun loginRecoveryAndResetAreExplicitlyOffline() {
        click("Forgot password?")
        waitFor("Password recovery")
        compose.onAllNodesWithText("Sample accounts use DemoPass123!",substring=true).onFirst().assertExists()
        click("Go back")
        click("Reset demo data")
        click("Reset")
        login("User")
        assertEquals("user-demo",CurrentUser.getUserId())
    }
}
