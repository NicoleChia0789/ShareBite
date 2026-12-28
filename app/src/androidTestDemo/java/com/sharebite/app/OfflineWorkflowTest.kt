package com.sharebite.app

import android.content.pm.PackageManager
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sharebite.app.data.remote.BackendProvider
import com.sharebite.app.data.remote.GeminiListingService
import com.sharebite.app.data.repository.*
import com.sharebite.app.data.session.CurrentUser
import com.sharebite.app.data.model.FoodListing
import com.sharebite.app.data.model.isExpired
import com.sharebite.app.util.PasswordUtils
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import java.time.Instant
import java.time.LocalDate
import java.util.Date
import java.io.File

/** Demo-flavor regressions against the same persistent transport shipped in the APK. */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class OfflineWorkflowTest {
    private val auth = LoginRepository()
    private val merchant = MerchantRepository()
    private val foods = FoodListingRepository()
    private val reservations = ReservationRepository()
    private val charities = CharityRepository()
    private val tomorrow get() = LocalDate.now().plusDays(1).toString()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before fun reset() = runBlocking {
        BackendProvider.initialize(context)
        BackendProvider.resetDemoData()
        CurrentUser.logout()
    }
    @After fun logout() { CurrentUser.logout() }
    private suspend fun use(role: String) { CurrentUser.user = auth.login("$role@sharebite.demo", "DemoPass123!") }
    private suspend fun create(name: String = "Workflow Donation", quantity: Int = 10): Long {
        use("merchant")
        return merchant.createListing(name,"Prepared Meals",null,tomorrow,"18:00:00",null,"Demo food","Demo address",0.0,"Regular",quantity,quantity)
    }
    private suspend fun reserve(id: Long, quantity: Int = 3): Long {
        use("user")
        return reservations.createMyReservation(id,"merchant-demo","Workflow Donation",tomorrow,"18:00:00",quantity,"portions","Demo pickup")
    }
    private suspend fun fail(block: suspend () -> Unit) {
        var rejected = false
        try { block() } catch (_: Exception) { rejected = true }
        assertTrue("Operation should be rejected", rejected)
    }

    @Test fun a_threeRoleLoginAndInvalidPassword() = runBlocking {
        for (role in listOf("merchant","user","charity")) { use(role); assertEquals(role,CurrentUser.getUserRole()); CurrentUser.logout() }
        fail { auth.login("user@sharebite.demo","incorrect") }
        assertFalse(CurrentUser.isLoggedIn())
    }
    @Test fun b_registerAllRolesAndRejectDuplicate() = runBlocking {
        for(role in listOf("merchant","user","charity")) {
            val account=auth.register("new-$role@example.test","SamplePass123!","New $role",role)
            assertEquals(role,auth.login(account.email,"SamplePass123!").role)
            fail { auth.register(account.email,"SamplePass123!","Duplicate",role) }
        }
    }
    @Test fun c_authenticatedPasswordChangeAndRecoveryBlocked() = runBlocking {
        use("user")
        assertFalse(auth.updatePassword(CurrentUser.getUserId(),"wrong","NewDemoPass123!"))
        assertTrue(auth.updatePassword(CurrentUser.getUserId(),"DemoPass123!","NewDemoPass123!"))
        fail { auth.login("user@sharebite.demo","DemoPass123!") }
        assertEquals("user",auth.login("user@sharebite.demo","NewDemoPass123!").role)
        assertFalse(auth.updatePasswordByEmail("user@sharebite.demo","AnotherPass123!"))
    }
    @Test fun d_merchantCreatesEditsAndDeletesUnreferencedDonation() = runBlocking {
        val id=create()
        assertTrue(id>0)
        merchant.updateListing(id,"Edited Donation","Prepared Meals","15",null,tomorrow,"18:00:00","Updated",null,"New demo address","Regular",null,null)
        assertEquals(15,foods.getListingById(id).remainingQuantity)
        merchant.deleteListing(id)
        assertFalse(merchant.getMyListings().any{it.id==id})
    }
    @Test fun e_userReservationToPickupAndHistory() = runBlocking {
        val id=create(); val booking=reserve(id)
        assertTrue(booking>0)
        assertEquals(7,foods.getListingById(id).remainingQuantity)
        assertEquals("Confirmed",reservations.getMyReservationById(booking)!!.status)
        reservations.updateMyPickupTime(booking,tomorrow,"17:00:00")
        assertEquals("17:00:00",reservations.getMyReservationById(booking)!!.pickupTime)
        use("merchant")
        assertTrue(merchant.getMyReservations().any{it.id==booking})
        merchant.updateReservationStatus(booking,"Completed")
        use("user")
        assertEquals(1,reservations.getMyReservationCounts()["completed"])
        fail { reservations.cancelMyReservation(booking,"not allowed") }
        assertEquals("Completed",reservations.getMyReservationById(booking)!!.status)
        assertEquals(7,foods.getListingById(id).remainingQuantity)
    }
    @Test fun f_userCancellationRestoresInventoryOnce() = runBlocking {
        val id=create(); val booking=reserve(id)
        reservations.cancelMyReservation(booking,"Change of plan")
        reservations.cancelMyReservation(booking,"Repeated action")
        assertEquals(10,foods.getListingById(id).remainingQuantity)
        assertEquals("Cancelled",reservations.getMyReservationById(booking)!!.status)
    }
    @Test fun g_merchantCancellationRestoresInventoryOnce() = runBlocking {
        val id=create(); val booking=reserve(id)
        use("merchant"); merchant.updateReservationStatus(booking,"Cancelled","Demo cancellation")
        merchant.updateReservationStatus(booking,"Cancelled","Repeated action")
        assertEquals(10,foods.getListingById(id).remainingQuantity)
        fail { merchant.updateReservationStatus(booking,"Confirmed") }
    }
    @Test fun h_stockLimitsAndInvalidQuantities() = runBlocking {
        val id=create()
        use("user")
        assertEquals(0L,reservations.createMyReservation(id,"merchant-demo","Food",tomorrow,"18:00:00",11,"portions"))
        fail { reservations.createMyReservation(id,"merchant-demo","Food",tomorrow,"18:00:00",0,"portions") }
        fail { reservations.createMyReservation(id,"merchant-demo","Food",tomorrow,"18:00:00",-3,"portions") }
        fail { reservations.createMyReservation(id,"wrong-merchant","Food",tomorrow,"18:00:00",1,"portions") }
        assertTrue(reservations.getMyReservations().isEmpty())
        assertEquals(10,foods.getListingById(id).remainingQuantity)
    }
    @Test fun i_editDoesNotRecreateAlreadyReservedStock() = runBlocking {
        val id=create(); reserve(id)
        use("merchant")
        merchant.updateListing(id,"Food","Prepared Meals","15",null,tomorrow,"18:00:00",null,null,"Demo address","Regular",null,null)
        assertEquals(12,foods.getListingById(id).remainingQuantity)
        fail { merchant.updateListing(id,"Food","Prepared Meals","2",null,tomorrow,"18:00:00",null,null,"Demo address","Regular",null,null) }
        fail { merchant.deleteListing(id) }
    }
    @Test fun j_charityLinkedRequestToPickup() = runBlocking {
        val id=create(); use("charity")
        charities.createMyRequestFromListing("merchant-demo",id.toString(),"Workflow Donation","Prepared Meals",4,tomorrow,"6:00 PM","Demo NGO",4,"Demo")
        val request=charities.getMyRequests().single()
        assertEquals("Confirmed",request.status)
        assertEquals(6,foods.getListingById(id).remainingQuantity)
        use("merchant"); merchant.approveLinkedRequest(request)
        assertEquals(6,foods.getListingById(id).remainingQuantity)
        merchant.updateRequestStatus(request.id,"Completed")
        use("charity")
        assertEquals(1,charities.getMyRequestCounts()["completed"])
        fail { charities.withdrawMyRequest(request.id,"not allowed") }
    }
    @Test fun k_charityWithdrawalRestoresInventoryOnce() = runBlocking {
        val id=create(); use("charity")
        charities.createMyRequestFromListing("merchant-demo",id.toString(),"Food","Prepared Meals",4,tomorrow,"6:00 PM","Demo NGO",4,null)
        val request=charities.getMyRequests().single()
        charities.withdrawMyRequest(request.id,"Changed plans")
        charities.withdrawMyRequest(request.id,"Repeated")
        assertEquals(10,foods.getListingById(id).remainingQuantity)
    }
    @Test fun l_standaloneCharityRequestOfferEditAndPickup() = runBlocking {
        use("charity")
        charities.createMyRequest("Meals","Prepared Meals",5,tomorrow,"6:00 PM","Demo NGO",5,null)
        val request=charities.getMyRequests().single()
        assertEquals("Pending",request.status)
        use("merchant")
        assertTrue(merchant.getAllGeneralRequests().any{it.id==request.id})
        merchant.claimRequest(request.id,CurrentUser.getUserId())
        use("charity")
        charities.updateMyRequest(request.id,6,tomorrow,"5:00 PM",6,"Updated pickup")
        assertTrue(charities.getMyRequestById(request.id)!!.detailsChanged)
        use("merchant"); merchant.updateRequestStatus(request.id,"Completed")
        use("charity"); assertEquals("Completed",charities.getMyRequestById(request.id)!!.status)
    }
    @Test fun m_charityCancellationAndQuantityValidation() = runBlocking {
        use("charity")
        fail { charities.createMyRequest("Food","Other",0,tomorrow,"6:00 PM","NGO",1,null) }
        charities.createMyRequest("Food","Other",2,tomorrow,"6:00 PM","NGO",2,null)
        val id=charities.getMyRequests().single().id
        charities.withdrawMyRequest(id,"Cancelled")
        assertEquals("Cancelled",charities.getMyRequestById(id)!!.status)
    }
    @Test fun n_addressAndProfilePersistence() = runBlocking {
        use("user")
        val addresses=AddressRepository()
        val id=addresses.addAddress("Home","Demo Street","KL","Kuala Lumpur","50000","Malaysia","0123456789",true)
        assertTrue(id>0)
        assertEquals(id,addresses.getDefaultAddress()!!.id)
        val users=UserRepository()
        users.updateMyProfile("Updated Demo","user@sharebite.demo","0123456789","Updated Address")
        BackendProvider.reloadDemoData()
        assertEquals("Updated Demo",users.getMyProfile()!!.name)
        assertEquals(1,addresses.getMyAddresses().size)
        assertTrue(addresses.deleteAddress(id))
    }
    @Test fun o_localPhotoAndAiFallback() = runBlocking {
        use("user")
        val photo=Uri.parse("android.resource://${context.packageName}/${R.drawable.sharebite_logo}")
        val url=UserRepository().uploadProfilePhoto(context,photo,CurrentUser.getUserId())
        assertTrue(File(Uri.parse(url).path!!).length()>0)
        fail { GeminiListingService().generate(byteArrayOf(1,2,3)) }
    }
    @Test fun p_notificationsAndRoleOwnership() = runBlocking {
        val id=create(); val booking=reserve(id)
        val notifications=DismissedNotificationRepository()
        notifications.dismiss(-booking)
        assertTrue(notifications.getMyDismissedIds().contains(-booking))
        CurrentUser.user=auth.register("another@example.test","SamplePass123!","Another user","user")
        assertNull(reservations.getMyReservationById(booking))
        assertTrue(notifications.getMyDismissedIds().isEmpty())
    }
    @Test fun q_expiryRespectsTimezoneAndInvalidValues() {
        val morning = com.sharebite.app.util.parsePickupDateTime("2027-01-01", "06:00 AM")!!
        val evening = com.sharebite.app.util.parsePickupDateTime("2027-01-01", "06:00 PM")!!
        assertEquals(12 * 60 * 60 * 1000L, evening.time - morning.time)
        assertEquals(evening, com.sharebite.app.util.parsePickupDateTime("2027-01-01", "18:00:00"))
        assertNull(com.sharebite.app.util.parsePickupDateTime("2027-01-01", "18:00 garbage"))
        val now=Date.from(Instant.parse("2027-01-01T10:00:00Z"))
        assertTrue(FoodListing(deadline="2027-01-01T17:00:00+08:00").isExpired(now))
        assertFalse(FoodListing(deadline="2027-01-01T19:00:00+08:00").isExpired(now))
        assertTrue(FoodListing(deadline="not a date").isExpired(now))
        assertFalse(FoodListing(deadline="").isExpired(now))
    }
    @Test fun r_passwordLengthAndWeakInput() {
        assertFalse(PasswordUtils.isStrongPassword("weak"))
        assertFalse(PasswordUtils.isStrongPassword("Aa1!"+"x".repeat(80)))
        assertTrue(PasswordUtils.isStrongPassword("DemoPass123!"))
        assertTrue(PasswordUtils.verifyPassword("DemoPass123!",PasswordUtils.hashPassword("DemoPass123!")))
    }
    @Test fun s_apkHasNoNetworkPermission() {
        assertEquals(PackageManager.PERMISSION_DENIED,context.packageManager.checkPermission("android.permission.INTERNET",context.packageName))
        assertEquals(PackageManager.PERMISSION_DENIED,context.packageManager.checkPermission("android.permission.ACCESS_FINE_LOCATION",context.packageName))
    }
    @Test fun zz_savedStateFixtureSurvivesReload() = runBlocking {
        val id=create("Persistence Proof",13)
        BackendProvider.reloadDemoData()
        assertEquals(13,foods.getListingById(id).remainingQuantity)
        assertEquals("merchant",auth.login("merchant@sharebite.demo","DemoPass123!").role)
        assertTrue(File(context.filesDir,"offline-demo.json").length()>0)
    }
}
