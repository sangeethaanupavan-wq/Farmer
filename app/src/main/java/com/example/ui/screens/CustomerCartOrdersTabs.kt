package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.MainViewModel

@Composable
fun CustomerCartTab(
    cartItems: List<CartItemWithProduct>,
    onUpdateQty: (CartItemWithProduct, Double) -> Unit,
    onRemove: (CartItemWithProduct) -> Unit,
    onBrowse: () -> Unit,
    onConfirmBooking: (String, String, String) -> Unit
) {
    val grouped = remember(cartItems) { cartItems.groupBy { it.farmer.id } }
    val grandTotal = cartItems.sumOf { it.cartItem.quantity * it.product.sellingPrice }
    var pickupDate by remember { mutableStateOf(FormatUtils.todayIso()) }
    var arrivalTime by remember { mutableStateOf("10:00 AM") }
    var notes by remember { mutableStateOf("") }
    var showBookingDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { NoDeliveryBanner("Zero Delivery Fees • Separate pickup booking per farmer") }
        if (cartItems.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.ShoppingCart,
                    title = "Your cart is empty",
                    subtitle = "Browse nearby farms and select your fresh produce quantities.",
                    actionLabel = "Browse Products",
                    onAction = onBrowse
                )
            }
        } else {
            if (grouped.size > 1) {
                item {
                    Surface(color = SoftBlue, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Your cart has items from ${grouped.size} farms. Confirming will create ${grouped.size} separate pickup bookings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusBlue,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            grouped.forEach { (_, itemsForFarmer) ->
                val farmer = itemsForFarmer.first().farmer
                val subtotal = itemsForFarmer.sumOf { it.cartItem.quantity * it.product.sellingPrice }
                item(key = "grp_${farmer.id}") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Agriculture, contentDescription = null, tint = ForestGreen, modifier = Modifier.size(20.dp))
                                Column {
                                    Text(farmer.farmName, style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                                    Text("Pickup: ${farmer.farmAddress}, ${farmer.village}", style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                                }
                            }
                            HorizontalDivider(color = WarmLinen)
                            itemsForFarmer.forEach { ci ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ci.product.name, style = MaterialTheme.typography.titleSmall)
                                        Text("${FormatUtils.formatRupees(ci.product.sellingPrice)}/${ci.product.unit} × ${FormatUtils.formatQty(ci.cartItem.quantity)}", style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onUpdateQty(ci, ci.cartItem.quantity - 1.0) }) {
                                            Icon(Icons.Filled.RemoveCircleOutline, contentDescription = "Decrease quantity")
                                        }
                                        Text(FormatUtils.formatQty(ci.cartItem.quantity), fontWeight = FontWeight.Bold)
                                        IconButton(onClick = { onUpdateQty(ci, ci.cartItem.quantity + 1.0) }) {
                                            Icon(Icons.Filled.AddCircleOutline, contentDescription = "Increase quantity")
                                        }
                                        IconButton(onClick = { onRemove(ci) }) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove item", tint = StatusCrimson)
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = WarmLinen)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Farm Subtotal", style = MaterialTheme.typography.labelLarge)
                                Text(FormatUtils.formatRupees(subtotal), style = MaterialTheme.typography.titleSmall, color = ForestGreen, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item {
                Surface(color = MistSage, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total (Pay at Farm Pickup)", style = MaterialTheme.typography.titleMedium, color = ForestGreen)
                            Text(FormatUtils.formatRupees(grandTotal), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = ForestGreen)
                        }
                        Button(
                            onClick = { showBookingDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("confirm_booking_open_button")
                        ) {
                            Text("Schedule Advance Pickup Booking", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showBookingDialog) {
        val timeSlots = listOf("08:00 AM", "10:00 AM", "12:00 PM", "03:00 PM", "05:00 PM")
        AlertDialog(
            onDismissRequest = { showBookingDialog = false },
            title = { Text("Advance Pickup Details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pickupDate,
                        onValueChange = { pickupDate = it },
                        label = { Text("Pickup Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Expected Arrival Time", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        timeSlots.take(3).forEach { slot ->
                            FilterChip(selected = arrivalTime == slot, onClick = { arrivalTime = slot }, label = { Text(slot) })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        timeSlots.drop(3).forEach { slot ->
                            FilterChip(selected = arrivalTime == slot, onClick = { arrivalTime = slot }, label = { Text(slot) })
                        }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes for Farmer (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Stock is reserved safely only once the farmer accepts your booking.", style = MaterialTheme.typography.labelSmall, color = EarthyBrown)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBookingDialog = false
                        onConfirmBooking(pickupDate, arrivalTime, notes)
                    },
                    modifier = Modifier.testTag("confirm_booking_submit")
                ) { Text("Confirm Booking") }
            },
            dismissButton = { TextButton(onClick = { showBookingDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun CustomerOrdersTab(
    orders: List<OrderWithDetails>,
    customerCoords: Pair<Double, Double>?,
    onAdvance: (Long, String) -> Unit,
    onSubmitReview: (Long?, Long, Int, String, Boolean) -> Unit,
    onBrowse: () -> Unit
) {
    val context = LocalContext.current
    var cancelTarget by remember { mutableStateOf<OrderWithDetails?>(null) }
    var reviewTarget by remember { mutableStateOf<OrderWithDetails?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (orders.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.ReceiptLong,
                    title = "No bookings yet",
                    subtitle = "Book fresh products in advance and track your farm pickup here.",
                    actionLabel = "Browse Products",
                    onAction = onBrowse
                )
            }
        } else {
            items(orders, key = { it.order.id }) { owd ->
                val o = owd.order
                val loc = owd.location
                val isReady = o.status == OrderStatus.READY_FOR_PICKUP
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(if (isReady) 2.dp else 1.dp, if (isReady) ForestGreen else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isReady) {
                            Surface(color = SoftSage, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ForestGreen)
                                    Text("Your Order is Ready for Pickup!", style = MaterialTheme.typography.titleSmall, color = ForestGreen, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(o.bookingCode, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ForestGreen)
                            StatusBadge(o.status)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(owd.farmer.farmName, style = MaterialTheme.typography.titleSmall)
                                Text("${owd.farmerProfile.fullName} • ${owd.farmerProfile.mobile}", style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                                Text("${owd.farmer.farmAddress}, ${owd.farmer.village}", style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                            }
                            IconButton(onClick = { FormatUtils.dialPhone(context, owd.farmerProfile.mobile) }) {
                                Icon(Icons.Filled.Call, contentDescription = "Call farmer", tint = ForestGreen)
                            }
                        }

                        owd.items.forEach { item ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("• ${item.productNameSnapshot} × ${FormatUtils.formatQty(item.quantity)} ${item.unitSnapshot}", style = MaterialTheme.typography.bodyMedium)
                                Text(FormatUtils.formatRupees(item.lineTotal), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        HorizontalDivider(color = WarmLinen)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Pickup: ${o.pickupDate} • ${o.arrivalTime}", style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                            Text(FormatUtils.formatRupees(o.totalAmount), style = MaterialTheme.typography.titleSmall, color = ForestGreen, fontWeight = FontWeight.Bold)
                        }
                        if (o.rejectionReason.isNotBlank()) {
                            Text("Reason: ${o.rejectionReason}", style = MaterialTheme.typography.bodySmall, color = StatusCrimson)
                        }

                        // Action Buttons by Status
                        GoogleMapsButton(
                            label = "View Farm Location",
                            enabled = loc?.isConfigured == true && loc.latitude != null && loc.longitude != null,
                            onClick = {
                                if (loc?.latitude != null && loc.longitude != null) {
                                    FormatUtils.openGoogleMapsDirections(context, loc.latitude, loc.longitude, customerCoords?.first, customerCoords?.second)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        when (o.status) {
                            OrderStatus.READY_FOR_PICKUP -> {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { onAdvance(o.id, OrderStatus.CUSTOMER_ON_THE_WAY) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                        Text("I'm on my way", maxLines = 1)
                                    }
                                    FilledTonalButton(onClick = { onAdvance(o.id, OrderStatus.CUSTOMER_ARRIVED) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                        Text("I have arrived", maxLines = 1)
                                    }
                                }
                            }
                            OrderStatus.CUSTOMER_ON_THE_WAY -> {
                                Button(onClick = { onAdvance(o.id, OrderStatus.CUSTOMER_ARRIVED) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                    Text("I have arrived")
                                }
                            }
                            OrderStatus.BOOKING_REQUESTED,
                            OrderStatus.ACCEPTED,
                            OrderStatus.PREPARING_ORDER -> {
                                OutlinedButton(
                                    onClick = { cancelTarget = owd },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusCrimson),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) { Text("Cancel Booking") }
                            }
                            OrderStatus.ORDER_COLLECTED -> {
                                OutlinedButton(onClick = { reviewTarget = owd }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                    Icon(Icons.Filled.RateReview, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Rate Farm / Report Issue")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    cancelTarget?.let { target ->
        ConfirmDialog(
            title = "Cancel Booking ${target.order.bookingCode}?",
            message = "If stock was already reserved, it will be restored automatically to the farmer.",
            confirmText = "Cancel Booking",
            isDestructive = true,
            onConfirm = {
                onAdvance(target.order.id, OrderStatus.CANCELLED)
                cancelTarget = null
            },
            onDismiss = { cancelTarget = null }
        )
    }

    reviewTarget?.let { target ->
        var rating by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        var isComplaint by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { reviewTarget = null },
            title = { Text("Feedback for ${target.farmer.farmName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = star }) {
                                Icon(
                                    if (star <= rating) Icons.Filled.Star else Icons.Filled.StarOutline,
                                    contentDescription = "$star stars",
                                    tint = HarvestGold
                                )
                            }
                        }
                    }
                    OutlinedTextField(comment, { comment = it }, label = { Text("Your review or complaint") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isComplaint, onCheckedChange = { isComplaint = it })
                        Text("Flag as complaint for Admin review", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitReview(target.order.id, target.farmer.id, rating, comment, isComplaint)
                    reviewTarget = null
                }) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { reviewTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun CustomerNotificationsTab(
    notifications: List<NotificationEntity>,
    onMarkRead: (Long) -> Unit,
    onMarkAllRead: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (notifications.any { !it.isRead }) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onMarkAllRead) { Text("Mark all read") }
                }
            }
        }
        if (notifications.isEmpty()) {
            item { EmptyStateCard(Icons.Filled.NotificationsNone, "No notifications yet") }
        } else {
            items(notifications, key = { it.id }) { n ->
                Surface(
                    color = if (n.isRead) PureWhite else MistSage,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (n.isRead) MaterialTheme.colorScheme.outline.copy(alpha = 0.5f) else FreshLeaf.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().clickable { if (!n.isRead) onMarkRead(n.id) }
                ) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        Box(modifier = Modifier.size(10.dp).offset(y = 6.dp).clip(CircleShape).background(if (n.isRead) SandDivider else ForestGreen))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(n.titleEn, style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                            Text(n.messageEn, style = MaterialTheme.typography.bodySmall)
                            Text(FormatUtils.formatDateTime(n.createdAt), style = MaterialTheme.typography.labelSmall, color = MutedCharcoal)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerProfileTab(
    profile: ProfileEntity?,
    customer: CustomerEntity?,
    onSave: (String, String, String) -> Unit,
    onLogout: () -> Unit
) {
    var name by remember(profile) { mutableStateOf(profile?.fullName.orEmpty()) }
    var mobile by remember(profile) { mutableStateOf(profile?.mobile.orEmpty()) }
    var address by remember(customer) { mutableStateOf(customer?.address.orEmpty()) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(name, { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(mobile, { mobile = it }, label = { Text("Mobile Number") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(address, { address = it }, label = { Text("Your Area / City Address") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { onSave(name, mobile, address) }, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) {
            Text("Save Profile")
        }
        OutlinedButton(
            onClick = onLogout,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusCrimson),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("Logout") }
    }
}
