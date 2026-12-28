package com.sharebite.app.ui.user

import com.sharebite.app.util.openExternalDemoAware

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sharebite.app.data.model.Reservation
import com.sharebite.app.data.repository.ReservationRepository
import com.sharebite.app.data.repository.FoodListingRepository
import com.sharebite.app.data.session.CurrentUser
import com.sharebite.app.ui.components.WithdrawConfirmDialog
import com.sharebite.app.ui.theme.*
import kotlinx.coroutines.launch
import java.util.*

// ✅ 状态优先级函数（定义在顶层，供整个文件使用）
private fun getStatusPriority(status: String): Int {
    return when (status) {
        "Pending" -> 0
        "Confirmed" -> 1
        "Completed" -> 2
        "Cancelled" -> 3
        else -> 999
    }
}

@Composable
fun UserMyReservationsScreen(
    paddingValues: PaddingValues,
    onViewClick: (Long) -> Unit,
    onEditReservation: (Long, Long) -> Unit,
    onReserveAgain: (Long) -> Unit = {},
    onBrowseClick: () -> Unit = {}
) {
    val userId = CurrentUser.getUserId()
    val repository = remember { ReservationRepository() }
    val listingRepository = remember { FoodListingRepository() }
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val locale = configuration.locales.get(0)
    val coroutineScope = rememberCoroutineScope()

    var allReservations by remember { mutableStateOf<List<Reservation>>(emptyList()) }
    var filteredReservations by remember { mutableStateOf<List<Reservation>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selectedStatus by remember { mutableStateOf<String?>(null) }

    var cancelTargetId by remember { mutableStateOf<Long?>(null) }

    val statuses = listOf("All", "Confirmed", "Completed", "Cancelled")
    val pagerState = rememberPagerState(pageCount = { statuses.size })

    suspend fun loadReservations() {
        try {
            allReservations = repository.getMyReservations()
            println("🔍 MyReservations - 找到 ${allReservations.size} 条预订")
        } catch (e: Exception) {
            errorMessage = e.message
            println("🔴 MyReservations 错误: ${e.message}")
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadReservations()
    }

    LaunchedEffect(selectedStatus, allReservations) {
        // ✅ 先按状态过滤
        val filtered = if (selectedStatus == null || selectedStatus == "All") {
            allReservations
        } else {
            allReservations.filter { it.status == selectedStatus }
        }

        // ✅ 按状态优先级排序：Pending -> Confirmed -> Completed -> Cancelled
        filteredReservations = filtered.sortedBy { getStatusPriority(it.status) }
    }

    LaunchedEffect(pagerState.currentPage) {
        selectedStatus = if (pagerState.currentPage == 0) null else statuses[pagerState.currentPage]
    }

    @Composable
    fun ReservationCardsPager(modifier: Modifier) {
        HorizontalPager(
            state = pagerState,
            modifier = modifier.fillMaxWidth()
        ) { page ->
            val pageStatus = statuses[page]
            val pageReservations = allReservations
                .filter {
                    pageStatus == "All" ||
                        (pageStatus == "Confirmed" && (it.status == "Confirmed" || it.status == "Pending")) ||
                        it.status == pageStatus
                }
                .sortedBy { getStatusPriority(it.status) }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(pageReservations, key = { it.id }) { reservation ->
                    ReservationCard(
                        reservation = reservation,
                        onViewClick = { onViewClick(reservation.id) },
                        onCancelClick = { cancelTargetId = reservation.id },
                        onDirectionsClick = {
                            coroutineScope.launch {
                                try {
                                    val listing = listingRepository.getListingById(reservation.listingId)
                                    val uri = if (listing.latitude != null && listing.longitude != null) {
                                        android.net.Uri.parse("geo:${listing.latitude},${listing.longitude}?q=${listing.latitude},${listing.longitude}(${android.net.Uri.encode(listing.merchantName)})")
                                    } else {
                                        android.net.Uri.parse("geo:0,0?q=${android.net.Uri.encode(listing.address)}")
                                    }
                                    openExternalDemoAware(context, android.content.Intent(android.content.Intent.ACTION_VIEW, uri))
                                } catch (_: Exception) {
                                }
                            }
                        },
                        onReserveAgain = { onReserveAgain(reservation.listingId) },
                        locale = locale
                    )
                }
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCream)
            .padding(paddingValues)
    ) {
        if (configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
            Column(
                modifier = Modifier.width(270.dp).fillMaxHeight().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Track and manage your community food pickups.", fontSize = 13.sp, color = TextGrey)
                Text("Status", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextGrey)
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(statuses) { status ->
                        FilterChip(
                            onClick = {
                                selectedStatus = if (status == "All") null else status
                                coroutineScope.launch { pagerState.animateScrollToPage(statuses.indexOf(status)) }
                            },
                            label = { Text(status) },
                            selected = if (status == "All") selectedStatus == null else selectedStatus == status,
                            modifier = Modifier.fillMaxWidth(),
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = OrangeAccent, selectedLabelColor = Color.White)
                        )
            }
        }
    }
        }
        Column(
            modifier = if (configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
                Modifier.weight(1f).fillMaxHeight()
            } else Modifier.fillMaxWidth()
        ) {
        if (configuration.orientation != android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "My Reservations",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Text(
                text = "Track and manage your community food pickups.",
                fontSize = 13.sp,
                color = TextGrey
            )
        }

        LazyRow(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(statuses) { status ->
                val isSelected = if (status == "All") {
                    selectedStatus == null || selectedStatus == "All"
                } else {
                    selectedStatus == status
                }
                FilterChip(
                    onClick = {
                        selectedStatus = if (status == "All") null else status
                        coroutineScope.launch { pagerState.animateScrollToPage(statuses.indexOf(status)) }
                    },
                    label = { Text(text = status, fontSize = 13.sp) },
                    selected = isSelected,
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = OrangeAccent,
                        selectedLabelColor = Color.White,
                        disabledContainerColor = Color(0xFFE8E2D8),
                        disabledLabelColor = TextGrey
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when {
            isLoading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                CircularProgressIndicator(color = OrangeAccent)
            }

            errorMessage != null -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                Text(text = "Error: $errorMessage", color = RedCancelled)
            }

            filteredReservations.isEmpty() -> {
                Box(Modifier.fillMaxSize(), Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 32.dp)
                    ) {
                        Text(text = "📋", fontSize = 48.sp)
                        Text(
                            text = "No reservations yet",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            text = "Start browsing food to make your first reservation!",
                            fontSize = 14.sp,
                            color = TextGrey,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Button(
                            onClick = onBrowseClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .padding(horizontal = 40.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "Browse Food",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            else -> ReservationCardsPager(Modifier.weight(1f))
        }
        } else {
            when {
                isLoading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = OrangeAccent)
                }
                errorMessage != null -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    Text(text = "Error: $errorMessage", color = RedCancelled)
                }
                filteredReservations.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    Text("No reservations yet", color = TextGrey)
                }
                else -> ReservationCardsPager(Modifier.weight(1f))
            }
        }
    }
    }

    cancelTargetId?.let { targetId ->
        WithdrawConfirmDialog(
            onKeep = { cancelTargetId = null },
            onWithdraw = { reason ->
                coroutineScope.launch {
                    try {
                        repository.cancelMyReservation(targetId, reason)
                        allReservations = allReservations.map { reservation ->
                            if (reservation.id == targetId) {
                                reservation.copy(status = "Cancelled")
                            } else {
                                reservation
                            }
                        }
                        filteredReservations = filteredReservations.map { reservation ->
                            if (reservation.id == targetId) {
                                reservation.copy(status = "Cancelled")
                            } else {
                                reservation
                            }
                        }
                        // ✅ 取消后重新排序
                        filteredReservations = filteredReservations.sortedBy { getStatusPriority(it.status) }
                        cancelTargetId = null
                    } catch (e: Exception) {
                        errorMessage = e.message
                        cancelTargetId = null
                    }
                }
            }
        )
    }
}

@Composable
private fun ReservationCard(
    reservation: Reservation,
    onViewClick: () -> Unit,
    onCancelClick: () -> Unit,
    onDirectionsClick: () -> Unit,
    onReserveAgain: () -> Unit,
    locale: Locale
) {
    val isPending = false
    val isConfirmed = reservation.status == "Confirmed" || reservation.status == "Pending"
    val isCompleted = reservation.status == "Completed"
    val isCancelled = reservation.status == "Cancelled"

    val statusColor = when (reservation.status) {
        "Confirmed" -> GreenConfirmed
        "Pending" -> Color(0xFFE65100)
        "Cancelled" -> RedCancelled
        "Completed" -> GreyCompleted
        else -> TextGrey
    }
    val statusBg = when (reservation.status) {
        "Confirmed" -> Color(0xFFE8F5E9)
        "Pending" -> Color(0xFFFFF3E0)
        "Cancelled" -> Color(0xFFFFEBEE)
        "Completed" -> Color(0xFFF5F5F5)
        else -> Color(0xFFF5F5F5)
    }

    val statusHeadline = when (reservation.status) {
        "Pending", "Confirmed" -> {
            if (reservation.pickupDate == getUserTodayDateString()) {
                "PICK UP TODAY"
            } else {
                "PICK UP ON ${formatUserShortDate(reservation.pickupDate).uppercase()}"
            }
        }
        "Completed" -> "COLLECTED ON ${formatUserShortDate(reservation.pickupDate).uppercase()}"
        "Cancelled" -> "CANCELLED"
        else -> ""
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusHeadline,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = statusBg
                ) {
                    Text(
                        text = if (isConfirmed) "CONFIRMED" else reservation.status.uppercase(),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "${reservation.foodName} × ${reservation.quantityNum} ${reservation.unit}",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "${reservation.pickupDate} · ${reservation.pickupTime}",
                fontSize = 13.sp,
                color = TextGrey
            )

            Spacer(modifier = Modifier.height(12.dp))

            Divider(
                color = Color(0xFFE8E2D8),
                thickness = 1.dp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            when {
                isPending -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onViewClick, modifier = Modifier.size(40.dp)) {
                                Icon(Icons.Default.Visibility, contentDescription = "View", tint = OrangeAccent)
                            }
                            Text("View", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = OrangeAccent)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onCancelClick, modifier = Modifier.size(40.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Cancel", tint = RedCancelled)
                            }
                        }
                    }
                }

                isConfirmed -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onViewClick, modifier = Modifier.size(40.dp)) {
                                Icon(Icons.Default.Visibility, contentDescription = "View", tint = OrangeAccent)
                            }
                            Text("View", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = OrangeAccent)
                        }
                        Button(
                            onClick = onDirectionsClick,
                            colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent, contentColor = Color.White),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Directions", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                isCompleted -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onViewClick, modifier = Modifier.size(40.dp)) {
                                Icon(Icons.Default.Visibility, contentDescription = "View", tint = OrangeAccent)
                            }
                            Text("View", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = OrangeAccent)
                        }
                        OutlinedButton(
                            onClick = onReserveAgain,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenConfirmed),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reserve Again", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                isCancelled -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onViewClick, modifier = Modifier.size(40.dp)) {
                                Icon(Icons.Default.Visibility, contentDescription = "View", tint = OrangeAccent)
                            }
                            Text("View", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = OrangeAccent)
                        }
                        Text("Cancelled", fontSize = 12.sp, color = TextGrey)
                    }
                }
            }
        }
        }
    }

private fun formatUserShortDate(dateStr: String): String {
    return try {
        val inputFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val outputFormat = java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale.US)
        val date = inputFormat.parse(dateStr)
        if (date != null) outputFormat.format(date) else dateStr
    } catch (e: Exception) {
        dateStr
    }
}

private fun getUserTodayDateString(): String {
    return java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
}
