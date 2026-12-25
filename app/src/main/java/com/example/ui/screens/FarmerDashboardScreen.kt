package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.i18n.FarmerStrings
import com.example.ui.i18n.FarmerText
import com.example.ui.theme.*
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

enum class FarmerTab {
    OVERVIEW, PRODUCTS, ADD_PRODUCT, STOCK, MARKET, BOOKINGS, PICKUP, LOCATION, ALERTS, HELP, PROFILE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmerDashboardScreen(
    vm: MainViewModel,
    onLogout: () -> Unit
) {
    val profile by vm.currentProfile.collectAsState()
    val farmerDetails by vm.currentFarmer.collectAsState()
    val lang by vm.farmerLanguage.collectAsState()
    val allProducts by vm.allProducts.collectAsState()
    val allCategories by vm.allCategories.collectAsState()
    val allOrders by vm.allOrders.collectAsState()
    val marketPrices by vm.allMarketPrices.collectAsState()
    val notifications by vm.currentUserNotifications.collectAsState()
    val unreadCount by vm.unreadCount.collectAsState()
    val isBusy by vm.isBusy.collectAsState()

    val t = FarmerStrings.forLang(lang)
    val isKn = lang == "kn"
    val farmerId = farmerDetails?.farmer?.id ?: -1L
    val myProducts = remember(allProducts, farmerId) { allProducts.filter { it.product.farmerId == farmerId } }
    val myOrders = remember(allOrders, farmerId) { allOrders.filter { it.order.farmerId == farmerId } }

    var activeTab by remember { mutableStateOf(FarmerTab.OVERVIEW) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var rejectOrderTarget by remember { mutableStateOf<OrderWithDetails?>(null) }
    var rejectReason by remember { mutableStateOf("") }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BackHandler(enabled = activeTab != FarmerTab.OVERVIEW || drawerState.isOpen) {
        if (drawerState.isOpen) scope.launch { drawerState.close() }
        else {
            editingProduct = null
            activeTab = FarmerTab.OVERVIEW
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(farmerDetails?.farmer?.farmName ?: t.dashboardTitle, style = MaterialTheme.typography.titleLarge, color = ForestGreen, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(profile?.fullName.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    farmerDetails?.farmer?.verificationStatus?.let {
                        Spacer(Modifier.height(4.dp))
                        StatusBadge(it, kannada = isKn)
                    }
                }
                HorizontalDivider()
                val drawerItems = listOf(
                    Triple(FarmerTab.OVERVIEW, t.navOverview, Icons.Filled.Dashboard),
                    Triple(FarmerTab.PRODUCTS, t.navProducts, Icons.Filled.Inventory2),
                    Triple(FarmerTab.ADD_PRODUCT, t.navAddProduct, Icons.Filled.AddBox),
                    Triple(FarmerTab.STOCK, t.navStock, Icons.Filled.Tune),
                    Triple(FarmerTab.MARKET, t.navMarket, Icons.Filled.TrendingUp),
                    Triple(FarmerTab.BOOKINGS, t.navBookings, Icons.Filled.ReceiptLong),
                    Triple(FarmerTab.PICKUP, t.navPickup, Icons.Filled.LocalShipping),
                    Triple(FarmerTab.LOCATION, t.navLocation, Icons.Filled.LocationOn),
                    Triple(FarmerTab.ALERTS, t.navNotifications, Icons.Filled.Notifications),
                    Triple(FarmerTab.HELP, t.navHelp, Icons.AutoMirrored.Filled.Help),
                    Triple(FarmerTab.PROFILE, t.navProfile, Icons.Filled.Person)
                )
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(drawerItems) { (tab, label, icon) ->
                        NavigationDrawerItem(
                            selected = activeTab == tab,
                            onClick = {
                                if (tab == FarmerTab.ADD_PRODUCT) editingProduct = null
                                activeTab = tab
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(icon, contentDescription = null) },
                            label = { Text(label) },
                            badge = if (tab == FarmerTab.ALERTS && unreadCount > 0) {
                                { Badge { Text("$unreadCount") } }
                            } else if (tab == FarmerTab.BOOKINGS) {
                                val pending = myOrders.count { it.order.status == OrderStatus.BOOKING_REQUESTED }
                                if (pending > 0) ({ Badge { Text("$pending") } }) else null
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
                    label = { Text(t.logout, color = StatusCrimson) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = when (activeTab) {
                                FarmerTab.OVERVIEW -> t.dashboardTitle
                                FarmerTab.PRODUCTS -> t.navProducts
                                FarmerTab.ADD_PRODUCT -> if (editingProduct != null) t.editProductTitle else t.addProductTitle
                                FarmerTab.STOCK -> t.navStock
                                FarmerTab.MARKET -> t.navMarket
                                FarmerTab.BOOKINGS -> t.navBookings
                                FarmerTab.PICKUP -> t.navPickup
                                FarmerTab.LOCATION -> t.navLocation
                                FarmerTab.ALERTS -> t.navNotifications
                                FarmerTab.HELP -> t.helpTitle
                                FarmerTab.PROFILE -> t.profileTitle
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Filled.Menu, contentDescription = "Open menu")
                        }
                    },
                    actions = {
                        LanguageTogglePill(
                            currentLang = lang,
                            onToggle = { vm.setFarmerLanguage(it) }
                        )
                        IconButton(onClick = { activeTab = FarmerTab.ALERTS }) {
                            BadgedBox(badge = { if (unreadCount > 0) Badge { Text("$unreadCount") } }) {
                                Icon(Icons.Filled.Notifications, contentDescription = t.navNotifications)
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = ForestGreen
                    )
                )
            },
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    val bottomTabs = listOf(
                        Triple(FarmerTab.OVERVIEW, t.navOverview, Icons.Filled.Dashboard),
                        Triple(FarmerTab.PRODUCTS, t.navProducts, Icons.Filled.Inventory2),
                        Triple(FarmerTab.BOOKINGS, t.navBookings, Icons.Filled.ReceiptLong),
                        Triple(FarmerTab.PICKUP, t.navPickup, Icons.Filled.LocalShipping),
                        Triple(FarmerTab.HELP, t.navHelp, Icons.AutoMirrored.Filled.Help)
                    )
                    bottomTabs.forEach { (tab, label, icon) ->
                        NavigationBarItem(
                            selected = activeTab == tab || (tab == FarmerTab.PRODUCTS && activeTab == FarmerTab.ADD_PRODUCT),
                            onClick = {
                                if (tab != FarmerTab.ADD_PRODUCT) editingProduct = null
                                activeTab = tab
                            },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            },
            floatingActionButton = {
                if (activeTab == FarmerTab.OVERVIEW || activeTab == FarmerTab.PRODUCTS) {
                    FloatingActionButton(
                        onClick = {
                            editingProduct = null
                            activeTab = FarmerTab.ADD_PRODUCT
                        },
                        containerColor = ForestGreen,
                        contentColor = PureWhite
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = t.navAddProduct)
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                when (activeTab) {
                    FarmerTab.OVERVIEW -> FarmerOverviewTab(
                        t = t,
                        isKn = isKn,
                        farmer = farmerDetails,
                        products = myProducts,
                        orders = myOrders,
                        onNavigate = { activeTab = it },
                        onAccept = { vm.acceptBooking(it) },
                        onReject = { rejectOrderTarget = it; rejectReason = "" }
                    )
                    FarmerTab.PRODUCTS -> FarmerProductsTab(
                        t = t,
                        products = myProducts,
                        onAddNew = { editingProduct = null; activeTab = FarmerTab.ADD_PRODUCT },
                        onEdit = { editingProduct = it; activeTab = FarmerTab.ADD_PRODUCT },
                        onDelete = { vm.deleteProduct(it) }
                    )
                    FarmerTab.ADD_PRODUCT -> FarmerAddEditProductTab(
                        t = t,
                        isKn = isKn,
                        farmerId = farmerId,
                        categories = allCategories,
                        existing = editingProduct,
                        onSave = { prod ->
                            vm.saveProduct(prod) {
                                editingProduct = null
                                activeTab = FarmerTab.PRODUCTS
                            }
                        },
                        onCancel = {
                            editingProduct = null
                            activeTab = FarmerTab.PRODUCTS
                        }
                    )
                    FarmerTab.STOCK -> FarmerStockTab(
                        t = t,
                        products = myProducts,
                        onSaveStock = { id, stock, avail -> vm.updateStock(id, stock, avail) }
                    )
                    FarmerTab.MARKET -> FarmerMarketPricesTab(
                        t = t,
                        isBusy = isBusy,
                        products = myProducts,
                        marketPrices = marketPrices,
                        onRefresh = { vm.syncAgmarknet("Karnataka") }
                    )
                    FarmerTab.BOOKINGS -> FarmerBookingsTab(
                        t = t,
                        isKn = isKn,
                        orders = myOrders,
                        pickupMode = false,
                        onAccept = { vm.acceptBooking(it) },
                        onReject = { rejectOrderTarget = it; rejectReason = "" },
                        onAdvanceStatus = { id, status -> vm.advanceOrderStatus(id, status) }
                    )
                    FarmerTab.PICKUP -> FarmerBookingsTab(
                        t = t,
                        isKn = isKn,
                        orders = myOrders.filter {
                            it.order.status in listOf(
                                OrderStatus.ACCEPTED,
                                OrderStatus.PREPARING_ORDER,
                                OrderStatus.READY_FOR_PICKUP,
                                OrderStatus.CUSTOMER_ON_THE_WAY,
                                OrderStatus.CUSTOMER_ARRIVED,
                                OrderStatus.ORDER_COLLECTED
                            )
                        },
                        pickupMode = true,
                        onAccept = { vm.acceptBooking(it) },
                        onReject = { rejectOrderTarget = it; rejectReason = "" },
                        onAdvanceStatus = { id, status -> vm.advanceOrderStatus(id, status) }
                    )
                    FarmerTab.LOCATION -> FarmerLocationTab(
                        t = t,
                        farmer = farmerDetails,
                        vm = vm
                    )
                    FarmerTab.ALERTS -> FarmerNotificationsTab(
                        t = t,
                        isKn = isKn,
                        notifications = notifications,
                        onMarkRead = { vm.markNotificationRead(it) },
                        onMarkAllRead = { vm.markAllNotificationsRead() }
                    )
                    FarmerTab.HELP -> FarmerHelpTab(t = t, isKn = isKn)
                    FarmerTab.PROFILE -> FarmerProfileTab(
                        t = t,
                        isKn = isKn,
                        profile = profile,
                        farmer = farmerDetails,
                        currentLang = lang,
                        onToggleLang = { vm.setFarmerLanguage(it) },
                        onSave = { name, mobile, farmName, address, village, district, state ->
                            vm.updateProfile(name, mobile, address, farmName, village, district, state)
                        },
                        onLogout = { vm.logout(onLogout) }
                    )
                }
            }
        }
    }

    rejectOrderTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { rejectOrderTarget = null },
            title = { Text("${t.rejectConfirmTitle} (${target.order.bookingCode})") },
            text = {
                OutlinedTextField(
                    value = rejectReason,
                    onValueChange = { rejectReason = it },
                    label = { Text(t.rejectionReasonHint) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.rejectBooking(target.order.id, rejectReason)
                        rejectOrderTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusCrimson, contentColor = PureWhite)
                ) { Text(t.rejectBooking) }
            },
            dismissButton = {
                TextButton(onClick = { rejectOrderTarget = null }) { Text(t.cancel) }
            }
        )
    }
}

@Composable
private fun FarmerOverviewTab(
    t: FarmerText,
    isKn: Boolean,
    farmer: FarmerWithDetails?,
    products: List<ProductWithDetails>,
    orders: List<OrderWithDetails>,
    onNavigate: (FarmerTab) -> Unit,
    onAccept: (Long) -> Unit,
    onReject: (OrderWithDetails) -> Unit
) {
    val totalStock = products.sumOf { it.product.availableStock }
    val availCount = products.count { it.product.isAvailable && it.product.availableStock > 0.0 }
    val newReq = orders.count { it.order.status == OrderStatus.BOOKING_REQUESTED }
    val accepted = orders.count { it.order.status == OrderStatus.ACCEPTED }
    val preparing = orders.count { it.order.status == OrderStatus.PREPARING_ORDER }
    val ready = orders.count {
        it.order.status in listOf(OrderStatus.READY_FOR_PICKUP, OrderStatus.CUSTOMER_ON_THE_WAY, OrderStatus.CUSTOMER_ARRIVED)
    }
    val completed = orders.count { it.order.status == OrderStatus.ORDER_COLLECTED }
    val arrivedOrders = orders.filter { it.order.status == OrderStatus.CUSTOMER_ARRIVED }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { NoDeliveryBanner(t.noDeliveryBadge) }

        if (arrivedOrders.isNotEmpty()) {
            item {
                Surface(
                    color = ForestGreen,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().clickable { onNavigate(FarmerTab.PICKUP) }
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MintSprout, modifier = Modifier.size(26.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.customerArrivedAlert, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                            Text("${arrivedOrders.first().customerProfile.fullName} • ${arrivedOrders.first().order.bookingCode}", style = MaterialTheme.typography.bodySmall, color = SoftSage)
                        }
                    }
                }
            }
        }

        if (farmer?.location?.isConfigured != true) {
            item {
                Surface(
                    color = SoftHarvest,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, HarvestGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().clickable { onNavigate(FarmerTab.LOCATION) }
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.WrongLocation, contentDescription = null, tint = EarthyBrown)
                        Text(t.locationNotSetBadge, style = MaterialTheme.typography.labelLarge, color = EarthyBrown, modifier = Modifier.weight(1f))
                        Text(t.navLocation, style = MaterialTheme.typography.labelMedium, color = ForestGreen, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(t.statTotalProducts, "${products.size}", Icons.Filled.Inventory2, ForestGreen, modifier = Modifier.weight(1f)) { onNavigate(FarmerTab.PRODUCTS) }
                MetricTile(t.statAvailableProducts, "$availCount", Icons.Filled.CheckCircle, FreshLeaf, modifier = Modifier.weight(1f)) { onNavigate(FarmerTab.STOCK) }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(t.statTotalStock, "${FormatUtils.formatQty(totalStock)}", Icons.Filled.Scale, EarthyBrown, modifier = Modifier.weight(1f)) { onNavigate(FarmerTab.STOCK) }
                MetricTile(t.statNewRequests, "$newReq", Icons.Filled.MarkEmailUnread, HarvestGold, modifier = Modifier.weight(1f)) { onNavigate(FarmerTab.BOOKINGS) }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(t.statAccepted, "$accepted", Icons.Filled.ThumbUp, StatusBlue, modifier = Modifier.weight(1f)) { onNavigate(FarmerTab.PICKUP) }
                MetricTile(t.statPreparing, "$preparing", Icons.Filled.Workspaces, ClayBrown, modifier = Modifier.weight(1f)) { onNavigate(FarmerTab.PICKUP) }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(t.statReady, "$ready", Icons.Filled.Storefront, ForestGreen, modifier = Modifier.weight(1f)) { onNavigate(FarmerTab.PICKUP) }
                MetricTile(t.statCompleted, "$completed", Icons.Filled.Verified, LeafGreen, modifier = Modifier.weight(1f)) { onNavigate(FarmerTab.BOOKINGS) }
            }
        }

        item {
            Text(t.quickActions, style = MaterialTheme.typography.titleMedium, color = ForestGreen)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { onNavigate(FarmerTab.MARKET) }, modifier = Modifier.weight(1f)) {
                    Text(t.navMarket, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(onClick = { onNavigate(FarmerTab.LOCATION) }, modifier = Modifier.weight(1f)) {
                    Text(t.navLocation, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        item {
            Text(t.recentBookings, style = MaterialTheme.typography.titleMedium, color = ForestGreen)
        }
        if (orders.isEmpty()) {
            item { EmptyStateCard(Icons.Filled.ReceiptLong, t.emptyBookings) }
        } else {
            items(orders.take(4), key = { it.order.id }) { owd ->
                FarmerOrderCard(
                    t = t,
                    isKn = isKn,
                    owd = owd,
                    onAccept = { onAccept(owd.order.id) },
                    onReject = { onReject(owd) },
                    onAdvance = { /* handled on full tabs */ },
                    showFullWorkflow = false
                )
            }
        }
        item { Spacer(Modifier.height(64.dp)) }
    }
}

@Composable
private fun FarmerMarketPricesTab(
    t: FarmerText,
    isBusy: Boolean,
    products: List<ProductWithDetails>,
    marketPrices: List<MarketPriceEntity>,
    onRefresh: () -> Unit
) {
    val hasLive = marketPrices.any { it.isLive }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(t.marketSubtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Surface(color = MistSage, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = ForestGreen, modifier = Modifier.size(18.dp))
                    Text(t.priceControlWarning, style = MaterialTheme.typography.bodySmall, color = ForestGreen)
                }
            }
        }
        if (!hasLive) {
            item {
                Surface(color = SoftHarvest, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, HarvestGold.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth()) {
                    Text(t.marketUnconfiguredNote, style = MaterialTheme.typography.bodySmall, color = EarthyBrown, modifier = Modifier.padding(12.dp))
                }
            }
        }
        item {
            Button(onClick = onRefresh, enabled = !isBusy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(t.refreshMarketBtn)
            }
        }

        if (products.isNotEmpty()) {
            item {
                Text(t.yourPriceLabel + " vs " + t.marketRefLabel, style = MaterialTheme.typography.titleMedium, color = ForestGreen)
            }
            items(products, key = { "cmp_${it.product.id}" }) { pwd ->
                val mp = pwd.latestMarketPrice
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(pwd.product.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            if (mp != null) StatusBadge(mp.sourceType)
                        }
                        if (mp != null) {
                            val diff = pwd.product.sellingPrice - mp.modalPricePerKg
                            val diffColor = if (diff >= 0) LeafGreen else StatusCrimson
                            val diffStr = if (diff >= 0) "+${FormatUtils.formatRupees(diff)}" else FormatUtils.formatRupees(diff)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${t.yourPriceLabel}: ${FormatUtils.formatRupees(pwd.product.sellingPrice)}/${pwd.product.unit}", fontWeight = FontWeight.Bold, color = ForestGreen, style = MaterialTheme.typography.bodySmall)
                                Text("${t.marketRefLabel}: ${FormatUtils.formatRupees(mp.modalPricePerKg)}/kg", style = MaterialTheme.typography.bodySmall)
                                Text("${t.diffLabel}: $diffStr", color = diffColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            }
                            Text("${mp.marketName} • ${t.marketDateLabel}: ${mp.marketDate}", style = MaterialTheme.typography.labelSmall, color = MutedCharcoal)
                        } else {
                            Text("${t.yourPriceLabel}: ${FormatUtils.formatRupees(pwd.product.sellingPrice)}/${pwd.product.unit} • No matched mandi commodity yet.", style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                        }
                    }
                }
            }
        }

        item {
            Text(t.marketHeader, style = MaterialTheme.typography.titleMedium, color = ForestGreen)
        }
        items(marketPrices, key = { it.id }) { mp ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(mp.commodityName, style = MaterialTheme.typography.titleSmall)
                        Text("${mp.marketName}, ${mp.state} • ${mp.marketDate}", style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        StatusBadge(mp.sourceType)
                        Spacer(Modifier.height(2.dp))
                        Text("${FormatUtils.formatRupees(mp.modalPricePerKg)}/kg", fontWeight = FontWeight.Bold, color = ForestGreen)
                        Text("Min ${FormatUtils.formatRupees(mp.minPricePerKg)} / Max ${FormatUtils.formatRupees(mp.maxPricePerKg)}", style = MaterialTheme.typography.labelSmall, color = MutedCharcoal)
                    }
                }
            }
        }
    }
}

@Composable
private fun FarmerBookingsTab(
    t: FarmerText,
    isKn: Boolean,
    orders: List<OrderWithDetails>,
    pickupMode: Boolean,
    onAccept: (Long) -> Unit,
    onReject: (OrderWithDetails) -> Unit,
    onAdvanceStatus: (Long, String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NoDeliveryBanner(t.noDeliveryBadge)
        }
        if (orders.isEmpty()) {
            item { EmptyStateCard(Icons.Filled.ReceiptLong, t.emptyBookings) }
        } else {
            items(orders, key = { it.order.id }) { owd ->
                FarmerOrderCard(
                    t = t,
                    isKn = isKn,
                    owd = owd,
                    onAccept = { onAccept(owd.order.id) },
                    onReject = { onReject(owd) },
                    onAdvance = { status -> onAdvanceStatus(owd.order.id, status) },
                    showFullWorkflow = true,
                    highlightPickup = pickupMode
                )
            }
        }
    }
}

@Composable
fun FarmerOrderCard(
    t: FarmerText,
    isKn: Boolean,
    owd: OrderWithDetails,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onAdvance: (String) -> Unit,
    showFullWorkflow: Boolean,
    highlightPickup: Boolean = false
) {
    val context = LocalContext.current
    val order = owd.order
    val borderColor = when (order.status) {
        OrderStatus.CUSTOMER_ARRIVED -> ForestGreen
        OrderStatus.CUSTOMER_ON_THE_WAY -> StatusBlue
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhite,
        border = BorderStroke(if (order.status == OrderStatus.CUSTOMER_ARRIVED) 2.dp else 1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(order.bookingCode, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ForestGreen)
                StatusBadge(order.status, kannada = isKn)
            }

            if (order.status == OrderStatus.CUSTOMER_ARRIVED) {
                Surface(color = SoftSage, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("🔔 ${t.customerArrivedAlert}", style = MaterialTheme.typography.labelMedium, color = ForestGreen, fontWeight = FontWeight.Bold, modifier = Modifier.padding(8.dp))
                }
            } else if (order.status == OrderStatus.CUSTOMER_ON_THE_WAY) {
                Surface(color = SoftBlue, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("🚗 ${t.customerOnWayAlert}", style = MaterialTheme.typography.labelMedium, color = StatusBlue, fontWeight = FontWeight.Bold, modifier = Modifier.padding(8.dp))
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(owd.customerProfile.fullName, style = MaterialTheme.typography.titleSmall)
                    Text(owd.customerProfile.mobile, style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                }
                OutlinedButton(
                    onClick = { FormatUtils.dialPhone(context, owd.customerProfile.mobile) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(t.callCustomer)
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
                Text("${t.pickupDateLabel}: ${order.pickupDate} (${order.arrivalTime})", style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                Text("${t.totalAmountLabel}: ${FormatUtils.formatRupees(order.totalAmount)}", style = MaterialTheme.typography.titleSmall, color = ForestGreen)
            }
            if (order.customerNotes.isNotBlank()) {
                Text("${t.customerNotesLabel}: ${order.customerNotes}", style = MaterialTheme.typography.bodySmall, color = EarthyBrown)
            }
            if (order.rejectionReason.isNotBlank()) {
                Text("Reason: ${order.rejectionReason}", style = MaterialTheme.typography.bodySmall, color = StatusCrimson)
            }

            // Action Buttons by Status
            when (order.status) {
                OrderStatus.BOOKING_REQUESTED -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onAccept, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text(t.acceptBooking, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onReject,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusCrimson),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(t.rejectBooking)
                        }
                    }
                }
                OrderStatus.ACCEPTED -> if (showFullWorkflow || highlightPickup) {
                    Button(onClick = { onAdvance(OrderStatus.PREPARING_ORDER) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(t.startPreparing)
                    }
                }
                OrderStatus.PREPARING_ORDER -> if (showFullWorkflow || highlightPickup) {
                    Button(onClick = { onAdvance(OrderStatus.READY_FOR_PICKUP) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(t.markReady)
                    }
                }
                OrderStatus.READY_FOR_PICKUP,
                OrderStatus.CUSTOMER_ON_THE_WAY,
                OrderStatus.CUSTOMER_ARRIVED -> if (showFullWorkflow || highlightPickup) {
                    Button(
                        onClick = { onAdvance(OrderStatus.ORDER_COLLECTED) },
                        colors = ButtonDefaults.buttonColors(containerColor = LeafGreen, contentColor = PureWhite),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.TaskAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(t.markCollected)
                    }
                }
            }
        }
    }
}

@Composable
private fun FarmerNotificationsTab(
    t: FarmerText,
    isKn: Boolean,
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
                    TextButton(onClick = onMarkAllRead) { Text(t.markAllRead) }
                }
            }
        }
        if (notifications.isEmpty()) {
            item { EmptyStateCard(Icons.Filled.NotificationsNone, t.emptyNotifications) }
        } else {
            items(notifications, key = { it.id }) { n ->
                val title = if (isKn && n.titleKn.isNotBlank()) n.titleKn else n.titleEn
                val msg = if (isKn && n.messageKn.isNotBlank()) n.messageKn else n.messageEn
                Surface(
                    color = if (n.isRead) PureWhite else MistSage,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (n.isRead) MaterialTheme.colorScheme.outline.copy(alpha = 0.5f) else FreshLeaf.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().clickable { if (!n.isRead) onMarkRead(n.id) }
                ) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier.size(10.dp).offset(y = 6.dp).clip(CircleShape)
                                .background(if (n.isRead) SandDivider else ForestGreen)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(title, style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                            Text(msg, style = MaterialTheme.typography.bodySmall, color = CharcoalText)
                            Text(FormatUtils.formatDateTime(n.createdAt), style = MaterialTheme.typography.labelSmall, color = MutedCharcoal)
                        }
                    }
                }
            }
        }
    }
}
