package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

enum class AdminTab {
    OVERVIEW, FARMERS, CUSTOMERS, PRODUCTS, CATEGORIES, MARKET_API, ORDERS, COMPLAINTS, REPORTS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    vm: MainViewModel,
    onLogout: () -> Unit
) {
    val profile by vm.currentProfile.collectAsState()
    val farmers by vm.allFarmers.collectAsState()
    val profiles by vm.allProfiles.collectAsState()
    val customers by vm.allCustomers.collectAsState()
    val products by vm.allProducts.collectAsState()
    val categories by vm.allCategories.collectAsState()
    val orders by vm.allOrders.collectAsState()
    val marketPrices by vm.allMarketPrices.collectAsState()
    val marketLogs by vm.recentMarketLogs.collectAsState()
    val reviews by vm.allReviews.collectAsState()
    val isBusy by vm.isBusy.collectAsState()

    // Strict role guard
    if (profile?.role != UserRole.ADMIN) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                Icons.Filled.GppBad,
                "Unauthorized Access",
                "Only authorized administrators can access this console.",
                actionLabel = "Return to Login",
                onAction = { vm.logout(onLogout) },
                modifier = Modifier.padding(24.dp)
            )
        }
        return
    }

    var activeTab by remember { mutableStateOf(AdminTab.OVERVIEW) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BackHandler(enabled = activeTab != AdminTab.OVERVIEW || drawerState.isOpen) {
        if (drawerState.isOpen) scope.launch { drawerState.close() }
        else activeTab = AdminTab.OVERVIEW
    }

    val pendingFarmers = farmers.count { it.farmer.verificationStatus == VerificationStatus.PENDING }
    val openComplaints = reviews.count { it.isComplaint && it.complaintStatus != "RESOLVED" }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Admin Console", style = MaterialTheme.typography.titleLarge, color = ForestGreen)
                    Text(profile?.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                }
                HorizontalDivider()
                val items = listOf(
                    Triple(AdminTab.OVERVIEW, "Overview", Icons.Filled.Dashboard),
                    Triple(AdminTab.FARMERS, "Manage & Verify Farmers", Icons.Filled.VerifiedUser),
                    Triple(AdminTab.CUSTOMERS, "Manage Customers", Icons.Filled.People),
                    Triple(AdminTab.PRODUCTS, "Monitor Products", Icons.Filled.Inventory2),
                    Triple(AdminTab.CATEGORIES, "Product Categories", Icons.Filled.Category),
                    Triple(AdminTab.MARKET_API, "Market Prices & API", Icons.Filled.TrendingUp),
                    Triple(AdminTab.ORDERS, "Bookings & Pickups", Icons.Filled.ReceiptLong),
                    Triple(AdminTab.COMPLAINTS, "Complaints & Feedback", Icons.Filled.ReportProblem),
                    Triple(AdminTab.REPORTS, "Reports & Settings", Icons.Filled.Assessment)
                )
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(items) { (tab, label, icon) ->
                        NavigationDrawerItem(
                            selected = activeTab == tab,
                            onClick = {
                                activeTab = tab
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(icon, contentDescription = null) },
                            label = { Text(label) },
                            badge = if (tab == AdminTab.FARMERS && pendingFarmers > 0) {
                                { Badge { Text("$pendingFarmers") } }
                            } else if (tab == AdminTab.COMPLAINTS && openComplaints > 0) {
                                { Badge { Text("$openComplaints") } }
                            } else null,
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                    }
                }
                HorizontalDivider()
                NavigationDrawerItem(
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        vm.logout(onLogout)
                    },
                    icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = StatusCrimson) },
                    label = { Text("Logout", color = StatusCrimson) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            when (activeTab) {
                                AdminTab.OVERVIEW -> "Admin Overview"
                                AdminTab.FARMERS -> "Farmers & Verification"
                                AdminTab.CUSTOMERS -> "Customers"
                                AdminTab.PRODUCTS -> "All Products"
                                AdminTab.CATEGORIES -> "Categories"
                                AdminTab.MARKET_API -> "Market API Monitor"
                                AdminTab.ORDERS -> "All Bookings"
                                AdminTab.COMPLAINTS -> "Feedback & Issues"
                                AdminTab.REPORTS -> "Reports & Setup"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ForestGreen
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Filled.Menu, contentDescription = "Menu")
                        }
                    },
                    actions = {
                        IconButton(onClick = { vm.logout(onLogout) }) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout", tint = StatusCrimson)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    val bottom = listOf(
                        Triple(AdminTab.OVERVIEW, "Overview", Icons.Filled.Dashboard),
                        Triple(AdminTab.FARMERS, "Farmers", Icons.Filled.VerifiedUser),
                        Triple(AdminTab.ORDERS, "Bookings", Icons.Filled.ReceiptLong),
                        Triple(AdminTab.MARKET_API, "Market", Icons.Filled.TrendingUp),
                        Triple(AdminTab.REPORTS, "Reports", Icons.Filled.Assessment)
                    )
                    bottom.forEach { (tab, label, icon) ->
                        NavigationBarItem(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                when (activeTab) {
                    AdminTab.OVERVIEW -> {
                        val completedRev = orders.filter { it.order.status == OrderStatus.ORDER_COLLECTED }.sumOf { it.order.totalAmount }
                        val latestLog = marketLogs.firstOrNull()
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            item {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    MetricTile("Total Farmers", "${farmers.size}", Icons.Filled.Agriculture, ForestGreen, modifier = Modifier.weight(1f)) { activeTab = AdminTab.FARMERS }
                                    MetricTile("Pending Verify", "$pendingFarmers", Icons.Filled.PendingActions, HarvestGold, modifier = Modifier.weight(1f)) { activeTab = AdminTab.FARMERS }
                                }
                            }
                            item {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    MetricTile("Customers", "${customers.size}", Icons.Filled.People, StatusBlue, modifier = Modifier.weight(1f)) { activeTab = AdminTab.CUSTOMERS }
                                    MetricTile("Products", "${products.size}", Icons.Filled.Inventory2, FreshLeaf, modifier = Modifier.weight(1f)) { activeTab = AdminTab.PRODUCTS }
                                }
                            }
                            item {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    MetricTile("Total Bookings", "${orders.size}", Icons.Filled.ReceiptLong, EarthyBrown, modifier = Modifier.weight(1f)) { activeTab = AdminTab.ORDERS }
                                    MetricTile("Completed GMV", FormatUtils.formatRupees(completedRev), Icons.Filled.Payments, LeafGreen, modifier = Modifier.weight(1f)) { activeTab = AdminTab.REPORTS }
                                }
                            }
                            item {
                                Surface(shape = RoundedCornerShape(14.dp), color = PureWhite, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("Market API Status", style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                                            StatusBadge(latestLog?.status ?: "UNCONFIGURED")
                                        }
                                        Text(latestLog?.message ?: "Not synced yet.", style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                                        TextButton(onClick = { activeTab = AdminTab.MARKET_API }) { Text("Open API Monitor") }
                                    }
                                }
                            }
                        }
                    }

                    AdminTab.FARMERS -> {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(farmers, key = { it.farmer.id }) { fwd ->
                                Surface(shape = RoundedCornerShape(16.dp), color = PureWhite, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(fwd.farmer.farmName, style = MaterialTheme.typography.titleSmall, color = ForestGreen, modifier = Modifier.weight(1f))
                                            StatusBadge(fwd.farmer.verificationStatus)
                                        }
                                        Text("${fwd.profile.fullName} • ${fwd.profile.mobile} • ${fwd.profile.email}", style = MaterialTheme.typography.bodySmall)
                                        Text("${fwd.farmer.village}, ${fwd.farmer.district}, ${fwd.farmer.state}  •  GPS: ${if (fwd.location?.isConfigured == true) "Saved" else "Missing"}", style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (fwd.farmer.verificationStatus != VerificationStatus.VERIFIED) {
                                                Button(onClick = { vm.verifyFarmer(fwd.farmer.id, VerificationStatus.VERIFIED, "Approved by admin.") }, modifier = Modifier.weight(1f)) {
                                                    Text("Approve")
                                                }
                                            }
                                            if (fwd.farmer.verificationStatus != VerificationStatus.REJECTED) {
                                                OutlinedButton(onClick = { vm.verifyFarmer(fwd.farmer.id, VerificationStatus.REJECTED, "Incomplete farm details.") }, modifier = Modifier.weight(1f)) {
                                                    Text("Reject")
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { vm.toggleUserSuspended(fwd.profile.id, !fwd.profile.isSuspended) },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = if (fwd.profile.isSuspended) LeafGreen else StatusCrimson)
                                            ) {
                                                Text(if (fwd.profile.isSuspended) "Restore" else "Suspend")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AdminTab.CUSTOMERS -> {
                        val profileMap = profiles.associateBy { it.id }
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(customers, key = { it.id }) { cust ->
                                val p = profileMap[cust.profileId] ?: return@items
                                Surface(shape = RoundedCornerShape(14.dp), color = PureWhite, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)), modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(p.fullName, style = MaterialTheme.typography.titleSmall)
                                            Text("${p.email} • ${p.mobile}", style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                                            Text(cust.address, style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                                        }
                                        OutlinedButton(onClick = { vm.toggleUserSuspended(p.id, !p.isSuspended) }) {
                                            Text(if (p.isSuspended) "Restore" else "Suspend")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AdminTab.PRODUCTS -> {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(products, key = { it.product.id }) { pwd ->
                                Surface(shape = RoundedCornerShape(14.dp), color = PureWhite, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)), modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pwd.product.name, style = MaterialTheme.typography.titleSmall)
                                            Text("${pwd.farmer.farmName} • ${pwd.category?.nameEn.orEmpty()}", style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("${FormatUtils.formatRupees(pwd.product.sellingPrice)}/${pwd.product.unit}", fontWeight = FontWeight.Bold, color = ForestGreen)
                                            Text("Stock: ${FormatUtils.formatQty(pwd.product.availableStock)}", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AdminTab.CATEGORIES -> {
                        var nameEn by remember { mutableStateOf("") }
                        var nameKn by remember { mutableStateOf("") }
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            item {
                                Surface(shape = RoundedCornerShape(14.dp), color = MistSage, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Add Product Category", style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                                        OutlinedTextField(nameEn, { nameEn = it }, label = { Text("Category Name (English)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(nameKn, { nameKn = it }, label = { Text("Category Name (ಕನ್ನಡ)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                        Button(onClick = {
                                            vm.addCategory(nameEn, nameKn)
                                            nameEn = ""
                                            nameKn = ""
                                        }) { Text("Add Category") }
                                    }
                                }
                            }
                            items(categories, key = { it.id }) { cat ->
                                Surface(shape = RoundedCornerShape(12.dp), color = PureWhite, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)), modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column {
                                            Text(cat.nameEn, style = MaterialTheme.typography.titleSmall)
                                            Text(cat.nameKn, style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                                        }
                                        IconButton(onClick = { vm.deleteCategory(cat) }) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete category", tint = StatusCrimson)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AdminTab.MARKET_API -> {
                        var commodity by remember { mutableStateOf("") }
                        var market by remember { mutableStateOf("") }
                        var modalText by remember { mutableStateOf("") }
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            item {
                                Button(onClick = { vm.syncAgmarknet("Karnataka") }, enabled = !isBusy, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) {
                                    Icon(Icons.Filled.Sync, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Trigger Live AGMARKNET Sync Now")
                                }
                            }
                            item {
                                Surface(shape = RoundedCornerShape(14.dp), color = MistSage, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Add Manual Reference Price (never edits farmer prices)", style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                                        OutlinedTextField(commodity, { commodity = it }, label = { Text("Commodity (e.g. Onion)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(market, { market = it }, label = { Text("APMC Market Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(modalText, { modalText = it }, label = { Text("Modal Price (₹/kg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                                        Button(onClick = {
                                            val m = modalText.toDoubleOrNull() ?: 0.0
                                            vm.addManualMarketPrice(commodity, market, "Mysuru", "Karnataka", m * 0.85, m * 1.15, m)
                                            commodity = ""; market = ""; modalText = ""
                                        }) { Text("Save Reference Price") }
                                    }
                                }
                            }
                            item { Text("API Sync History Logs", style = MaterialTheme.typography.titleMedium, color = ForestGreen) }
                            items(marketLogs, key = { it.id }) { log ->
                                Surface(shape = RoundedCornerShape(12.dp), color = PureWhite, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(log.sourceName, style = MaterialTheme.typography.titleSmall)
                                            StatusBadge(log.status)
                                        }
                                        Text(log.message, style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                                        Text("${FormatUtils.formatDateTime(log.ranAt)} • Records: ${log.recordsFetched}", style = MaterialTheme.typography.labelSmall, color = MutedCharcoal)
                                    }
                                }
                            }
                            item { Text("Saved Market Reference Rows (${marketPrices.size})", style = MaterialTheme.typography.titleMedium, color = ForestGreen) }
                            items(marketPrices.take(10), key = { it.id }) { mp ->
                                Surface(shape = RoundedCornerShape(12.dp), color = PureWhite, modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${mp.commodityName} (${mp.marketName})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                        Text("${FormatUtils.formatRupees(mp.modalPricePerKg)}/kg", fontWeight = FontWeight.Bold, color = ForestGreen)
                                    }
                                }
                            }
                        }
                    }

                    AdminTab.ORDERS -> {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(orders, key = { it.order.id }) { owd ->
                                Surface(shape = RoundedCornerShape(14.dp), color = PureWhite, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(owd.order.bookingCode, style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                                            StatusBadge(owd.order.status)
                                        }
                                        Text("${owd.customerProfile.fullName} → ${owd.farmer.farmName}", style = MaterialTheme.typography.bodySmall)
                                        Text("Pickup: ${owd.order.pickupDate} ${owd.order.arrivalTime} • ${FormatUtils.formatRupees(owd.order.totalAmount)}", style = MaterialTheme.typography.labelMedium, color = MutedCharcoal)
                                    }
                                }
                            }
                        }
                    }

                    AdminTab.COMPLAINTS -> {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (reviews.isEmpty()) {
                                item { EmptyStateCard(Icons.Filled.Feedback, "No reviews or complaints yet") }
                            } else {
                                items(reviews, key = { it.id }) { r ->
                                    var note by remember { mutableStateOf("") }
                                    Surface(shape = RoundedCornerShape(14.dp), color = PureWhite, border = BorderStroke(1.dp, if (r.isComplaint && r.complaintStatus != "RESOLVED") StatusCrimson.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)), modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(if (r.isComplaint) "Complaint • ${r.rating}/5" else "Review • ${r.rating}/5", style = MaterialTheme.typography.titleSmall, color = if (r.isComplaint) StatusCrimson else ForestGreen)
                                                StatusBadge(if (r.isComplaint) r.complaintStatus else "REVIEW")
                                            }
                                            Text(r.comment, style = MaterialTheme.typography.bodySmall)
                                            if (r.adminResponse.isNotBlank()) {
                                                Text("Admin response: ${r.adminResponse}", style = MaterialTheme.typography.labelSmall, color = LeafGreen)
                                            } else if (r.isComplaint) {
                                                OutlinedTextField(note, { note = it }, label = { Text("Resolution note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                                Button(onClick = { vm.resolveComplaint(r.id, note.ifBlank { "Reviewed and resolved." }) }) {
                                                    Text("Mark Resolved")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AdminTab.REPORTS -> {
                        val collected = orders.filter { it.order.status == OrderStatus.ORDER_COLLECTED }
                        val cancelled = orders.filter { it.order.status == OrderStatus.CANCELLED }
                        val totalVolume = collected.sumOf { it.order.totalAmount }
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            item {
                                Surface(shape = RoundedCornerShape(16.dp), color = PureWhite, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Platform Summary Report", style = MaterialTheme.typography.titleMedium, color = ForestGreen)
                                        Text("• Registered Farmers: ${farmers.size} (${farmers.count { it.farmer.verificationStatus == VerificationStatus.VERIFIED }} verified)")
                                        Text("• Registered Customers: ${customers.size}")
                                        Text("• Listed Products: ${products.size}")
                                        Text("• Completed Farm Pickups: ${collected.size}")
                                        Text("• Cancelled Bookings: ${cancelled.size}")
                                        Text("• Total Direct Farmer Sales: ${FormatUtils.formatRupees(totalVolume)}", fontWeight = FontWeight.Bold, color = ForestGreen)
                                    }
                                }
                            }
                            item {
                                Surface(shape = RoundedCornerShape(16.dp), color = SoftHarvest, border = BorderStroke(1.dp, HarvestGold.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Configuration & Security Notes", style = MaterialTheme.typography.titleSmall, color = EarthyBrown)
                                        Text("1. Live Market Prices: Add DATA_GOV_IN_API_KEY in the AI Studio Secrets panel (from https://data.gov.in AGMARKNET dataset 9ef84268-d588-465a-a30c-a8f92545693e).", style = MaterialTheme.typography.bodySmall)
                                        Text("2. Local Persistence Mode: Running on Room SQLite database because Firebase cloud setup was declined.", style = MaterialTheme.typography.bodySmall)
                                        Text("3. Admin Setup Code: FARM-ADMIN-2026 (no public admin registration).", style = MaterialTheme.typography.bodySmall)
                                        Text("4. Business Rule Enforced: Strict direct farm pickup — zero home delivery or fees.", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
