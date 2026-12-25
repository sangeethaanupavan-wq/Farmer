package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.util.Locale

enum class CustomerTab {
    HOME, BROWSE, FARMERS, MARKET, CART, ORDERS, ALERTS, PROFILE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDashboardScreen(
    vm: MainViewModel,
    onLogout: () -> Unit
) {
    val profile by vm.currentProfile.collectAsState()
    val customer by vm.currentCustomer.collectAsState()
    val products by vm.allProducts.collectAsState()
    val categories by vm.allCategories.collectAsState()
    val farmers by vm.allFarmers.collectAsState()
    val marketPrices by vm.allMarketPrices.collectAsState()
    val cartItems by vm.currentCustomerCart.collectAsState()
    val allOrders by vm.allOrders.collectAsState()
    val notifications by vm.currentUserNotifications.collectAsState()
    val unreadCount by vm.unreadCount.collectAsState()
    val customerCoords by vm.customerCoords.collectAsState()

    val customerId = customer?.id ?: -1L
    val myOrders = remember(allOrders, customerId) { allOrders.filter { it.order.customerId == customerId } }
    val cartCount = cartItems.size

    var activeTab by remember { mutableStateOf(CustomerTab.HOME) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var locationFilter by remember { mutableStateOf("") }
    var farmerFilterId by remember { mutableStateOf<Long?>(null) }
    var selectedProductForQty by remember { mutableStateOf<ProductWithDetails?>(null) }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BackHandler(enabled = activeTab != CustomerTab.HOME || drawerState.isOpen) {
        if (drawerState.isOpen) scope.launch { drawerState.close() }
        else activeTab = CustomerTab.HOME
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(profile?.fullName ?: "Customer", style = MaterialTheme.typography.titleLarge, color = ForestGreen)
                    Text(profile?.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                    Spacer(Modifier.height(4.dp))
                    DemoChip("FARM PICKUP MEMBER")
                }
                HorizontalDivider()
                val items = listOf(
                    Triple(CustomerTab.HOME, "Home", Icons.Filled.Home),
                    Triple(CustomerTab.BROWSE, "Browse Products", Icons.Filled.Storefront),
                    Triple(CustomerTab.FARMERS, "Nearby Farmers", Icons.Filled.Agriculture),
                    Triple(CustomerTab.MARKET, "Market Prices", Icons.Filled.TrendingUp),
                    Triple(CustomerTab.CART, "My Cart", Icons.Filled.ShoppingCart),
                    Triple(CustomerTab.ORDERS, "My Orders", Icons.Filled.ReceiptLong),
                    Triple(CustomerTab.ALERTS, "Notifications", Icons.Filled.Notifications),
                    Triple(CustomerTab.PROFILE, "My Profile", Icons.Filled.Person)
                )
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(items) { (tab, label, icon) ->
                        NavigationDrawerItem(
                            selected = activeTab == tab,
                            onClick = {
                                if (tab != CustomerTab.BROWSE) farmerFilterId = null
                                activeTab = tab
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(icon, contentDescription = null) },
                            label = { Text(label) },
                            badge = if (tab == CustomerTab.CART && cartCount > 0) {
                                { Badge { Text("$cartCount") } }
                            } else if (tab == CustomerTab.ALERTS && unreadCount > 0) {
                                { Badge { Text("$unreadCount") } }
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
                                CustomerTab.HOME -> "FarmDirect"
                                CustomerTab.BROWSE -> "Browse Harvest"
                                CustomerTab.FARMERS -> "Nearby Farmers"
                                CustomerTab.MARKET -> "Market Prices"
                                CustomerTab.CART -> "My Cart"
                                CustomerTab.ORDERS -> "My Bookings"
                                CustomerTab.ALERTS -> "Notifications"
                                CustomerTab.PROFILE -> "My Profile"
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
                        IconButton(onClick = { activeTab = CustomerTab.CART }) {
                            BadgedBox(badge = { if (cartCount > 0) Badge { Text("$cartCount") } }) {
                                Icon(Icons.Filled.ShoppingCart, contentDescription = "Cart")
                            }
                        }
                        IconButton(onClick = { activeTab = CustomerTab.ALERTS }) {
                            BadgedBox(badge = { if (unreadCount > 0) Badge { Text("$unreadCount") } }) {
                                Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    val bottom = listOf(
                        Triple(CustomerTab.HOME, "Home", Icons.Filled.Home),
                        Triple(CustomerTab.BROWSE, "Browse", Icons.Filled.Storefront),
                        Triple(CustomerTab.FARMERS, "Farms", Icons.Filled.Agriculture),
                        Triple(CustomerTab.CART, "Cart", Icons.Filled.ShoppingCart),
                        Triple(CustomerTab.ORDERS, "Orders", Icons.Filled.ReceiptLong)
                    )
                    bottom.forEach { (tab, label, icon) ->
                        NavigationBarItem(
                            selected = activeTab == tab,
                            onClick = {
                                if (tab != CustomerTab.BROWSE) farmerFilterId = null
                                activeTab = tab
                            },
                            icon = {
                                if (tab == CustomerTab.CART && cartCount > 0) {
                                    BadgedBox(badge = { Badge { Text("$cartCount") } }) {
                                        Icon(icon, contentDescription = label)
                                    }
                                } else {
                                    Icon(icon, contentDescription = label)
                                }
                            },
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                when (activeTab) {
                    CustomerTab.HOME -> CustomerHomeTab(
                        products = products.filter { !it.farmerProfile.isSuspended },
                        categories = categories,
                        farmers = farmers.filter { !it.profile.isSuspended },
                        marketPrices = marketPrices,
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        onSearchSubmit = { activeTab = CustomerTab.BROWSE },
                        onSelectCategory = { catId ->
                            selectedCategoryId = catId
                            farmerFilterId = null
                            activeTab = CustomerTab.BROWSE
                        },
                        onProductClick = { selectedProductForQty = it },
                        onOpenFarms = { activeTab = CustomerTab.FARMERS },
                        onOpenMarket = { activeTab = CustomerTab.MARKET }
                    )
                    CustomerTab.BROWSE -> CustomerBrowseTab(
                        products = products.filter { !it.farmerProfile.isSuspended },
                        categories = categories,
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        selectedCategoryId = selectedCategoryId,
                        onSelectCategory = { selectedCategoryId = it },
                        locationFilter = locationFilter,
                        onLocationFilterChange = { locationFilter = it },
                        farmerFilterId = farmerFilterId,
                        onClearFarmerFilter = { farmerFilterId = null },
                        onProductSelect = { selectedProductForQty = it }
                    )
                    CustomerTab.FARMERS -> CustomerNearbyFarmersTab(
                        farmers = farmers.filter { !it.profile.isSuspended },
                        customerCoords = customerCoords,
                        vm = vm,
                        onViewFarmerProducts = { fId ->
                            farmerFilterId = fId
                            selectedCategoryId = null
                            activeTab = CustomerTab.BROWSE
                        }
                    )
                    CustomerTab.MARKET -> CustomerMarketPricesTab(marketPrices = marketPrices)
                    CustomerTab.CART -> CustomerCartTab(
                        cartItems = cartItems,
                        onUpdateQty = { ci, qty -> vm.updateCartQty(ci.cartItem.id, ci.product.id, qty) },
                        onRemove = { vm.removeFromCart(it.cartItem.id) },
                        onBrowse = { activeTab = CustomerTab.BROWSE },
                        onConfirmBooking = { date, time, notes ->
                            vm.confirmAdvanceBookings(date, time, notes) {
                                activeTab = CustomerTab.ORDERS
                            }
                        }
                    )
                    CustomerTab.ORDERS -> CustomerOrdersTab(
                        orders = myOrders,
                        customerCoords = customerCoords,
                        onAdvance = { id, status -> vm.advanceOrderStatus(id, status) },
                        onSubmitReview = { orderId, fId, rating, comment, isComplaint ->
                            vm.submitReview(orderId, fId, rating, comment, isComplaint)
                        },
                        onBrowse = { activeTab = CustomerTab.BROWSE }
                    )
                    CustomerTab.ALERTS -> CustomerNotificationsTab(
                        notifications = notifications,
                        onMarkRead = { vm.markNotificationRead(it) },
                        onMarkAllRead = { vm.markAllNotificationsRead() }
                    )
                    CustomerTab.PROFILE -> CustomerProfileTab(
                        profile = profile,
                        customer = customer,
                        onSave = { name, mobile, addr -> vm.updateProfile(name, mobile, addr) },
                        onLogout = { vm.logout(onLogout) }
                    )
                }
            }
        }
    }

    selectedProductForQty?.let { pwd ->
        QuantitySelectionDialog(
            pwd = pwd,
            onDismiss = { selectedProductForQty = null },
            onAddToCart = { qty ->
                vm.addToCart(pwd.product.id, qty)
                selectedProductForQty = null
            }
        )
    }
}

@Composable
private fun CustomerHomeTab(
    products: List<ProductWithDetails>,
    categories: List<ProductCategoryEntity>,
    farmers: List<FarmerWithDetails>,
    marketPrices: List<MarketPriceEntity>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onSelectCategory: (Long?) -> Unit,
    onProductClick: (ProductWithDetails) -> Unit,
    onOpenFarms: () -> Unit,
    onOpenMarket: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { NoDeliveryBanner() }
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search tomatoes, mango, ragi, milk...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = onSearchSubmit) {
                            Icon(Icons.Filled.ArrowForward, contentDescription = "Search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Text("Categories", style = MaterialTheme.typography.titleMedium, color = ForestGreen)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(selected = false, onClick = { onSelectCategory(null) }, label = { Text("All") })
                }
                items(categories, key = { it.id }) { cat ->
                    FilterChip(selected = false, onClick = { onSelectCategory(cat.id) }, label = { Text(cat.nameEn) })
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Fresh & Newly Added", style = MaterialTheme.typography.titleMedium, color = ForestGreen)
                TextButton(onClick = { onSelectCategory(null) }) { Text("See all") }
            }
        }
        items(products.take(5), key = { it.product.id }) { pwd ->
            CustomerProductCard(pwd = pwd, onSelect = { onProductClick(pwd) })
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Nearby Farms", style = MaterialTheme.typography.titleMedium, color = ForestGreen)
                TextButton(onClick = onOpenFarms) { Text("View map links") }
            }
            farmers.filter { it.location?.isConfigured == true }.take(2).forEach { fwd ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).clickable { onOpenFarms() }
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.Agriculture, contentDescription = null, tint = ForestGreen)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(fwd.farmer.farmName, style = MaterialTheme.typography.titleSmall)
                            Text("${fwd.farmer.village}, ${fwd.farmer.district}", style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                        }
                        StatusBadge(fwd.farmer.verificationStatus)
                    }
                }
            }
        }
        item {
            Surface(
                color = MistSage,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().clickable { onOpenMarket() }
            ) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Daily Market Reference Prices", style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                        Text("${marketPrices.size} commodity reference rates available", style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                    }
                    Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = ForestGreen)
                }
            }
        }
    }
}

@Composable
private fun CustomerBrowseTab(
    products: List<ProductWithDetails>,
    categories: List<ProductCategoryEntity>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedCategoryId: Long?,
    onSelectCategory: (Long?) -> Unit,
    locationFilter: String,
    onLocationFilterChange: (String) -> Unit,
    farmerFilterId: Long?,
    onClearFarmerFilter: () -> Unit,
    onProductSelect: (ProductWithDetails) -> Unit
) {
    val filtered = remember(products, searchQuery, selectedCategoryId, locationFilter, farmerFilterId) {
        products.filter { pwd ->
            val matchSearch = searchQuery.isBlank() ||
                pwd.product.name.contains(searchQuery, ignoreCase = true) ||
                pwd.farmer.farmName.contains(searchQuery, ignoreCase = true)
            val matchCat = selectedCategoryId == null || pwd.product.categoryId == selectedCategoryId
            val matchLoc = locationFilter.isBlank() ||
                pwd.farmer.village.contains(locationFilter, ignoreCase = true) ||
                pwd.farmer.district.contains(locationFilter, ignoreCase = true)
            val matchFarmer = farmerFilterId == null || pwd.farmer.id == farmerFilterId
            matchSearch && matchCat && matchLoc && matchFarmer
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search product or farm name") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            OutlinedTextField(
                value = locationFilter,
                onValueChange = onLocationFilterChange,
                placeholder = { Text("Filter by village or district (e.g. Mysuru)") },
                leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(selected = selectedCategoryId == null, onClick = { onSelectCategory(null) }, label = { Text("All") })
                }
                items(categories, key = { it.id }) { cat ->
                    FilterChip(selected = selectedCategoryId == cat.id, onClick = { onSelectCategory(cat.id) }, label = { Text(cat.nameEn) })
                }
            }
        }
        if (farmerFilterId != null) {
            item {
                InputChip(
                    selected = true,
                    onClick = onClearFarmerFilter,
                    label = { Text("Filtered by selected farm (tap to clear)") },
                    trailingIcon = { Icon(Icons.Filled.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp)) }
                )
            }
        }
        if (filtered.isEmpty()) {
            item { EmptyStateCard(Icons.Filled.SearchOff, "No matching produce found", "Try clearing filters or searching another village.") }
        } else {
            items(filtered, key = { it.product.id }) { pwd ->
                CustomerProductCard(pwd = pwd, onSelect = { onProductSelect(pwd) })
            }
        }
    }
}

@Composable
private fun CustomerProductCard(
    pwd: ProductWithDetails,
    onSelect: () -> Unit
) {
    val p = pwd.product
    val outOfStock = !p.isAvailable || p.availableStock <= 0.0
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(modifier = Modifier.size(92.dp).clip(RoundedCornerShape(12.dp))) {
                ProduceImage(imageKey = p.imageKey, contentDescription = p.name, modifier = Modifier.fillMaxSize())
                if (p.isDemo) DemoChip(modifier = Modifier.align(Alignment.TopStart).padding(4.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(p.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${pwd.farmer.farmName} • ${pwd.farmer.village}", style = MaterialTheme.typography.bodySmall, color = MutedCharcoal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${FormatUtils.formatRupees(p.sellingPrice)}/${p.unit}", style = MaterialTheme.typography.titleSmall, color = ForestGreen, fontWeight = FontWeight.Bold)
                    pwd.latestMarketPrice?.let { mp ->
                        Text("Ref: ${FormatUtils.formatRupees(mp.modalPricePerKg)}/kg", style = MaterialTheme.typography.labelSmall, color = EarthyBrown)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (outOfStock) "Out of stock" else "Stock: ${FormatUtils.formatQty(p.availableStock)} ${p.unit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (outOfStock) StatusCrimson else LeafGreen
                    )
                    Button(
                        onClick = onSelect,
                        enabled = !outOfStock,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("select_qty_button")
                    ) {
                        Text(if (outOfStock) "Sold Out" else "Select Qty")
                    }
                }
            }
        }
    }
}

@Composable
private fun QuantitySelectionDialog(
    pwd: ProductWithDetails,
    onDismiss: () -> Unit,
    onAddToCart: (Double) -> Unit
) {
    val p = pwd.product
    val presets = listOf(1.0, 2.0, 5.0, 10.0)
    var selectedQty by remember { mutableStateOf(minOf(1.0, p.availableStock)) }
    var customText by remember { mutableStateOf(FormatUtils.formatQty(selectedQty)) }

    val parsedQty = customText.toDoubleOrNull() ?: 0.0
    val valid = parsedQty > 0.0 && parsedQty <= p.availableStock
    val calculatedTotal = parsedQty * p.sellingPrice

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(p.name, style = MaterialTheme.typography.titleLarge, color = ForestGreen) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${pwd.farmer.farmName} (${pwd.farmer.village}, ${pwd.farmer.district})", style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                Text("Selling price: ${FormatUtils.formatRupees(p.sellingPrice)} / ${p.unit}  •  Available: ${FormatUtils.formatQty(p.availableStock)} ${p.unit}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text("Quick select quantity:", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = parsedQty == preset,
                            enabled = preset <= p.availableStock,
                            onClick = {
                                selectedQty = preset
                                customText = FormatUtils.formatQty(preset)
                            },
                            label = { Text("${preset.toInt()}") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = customText,
                    onValueChange = { customText = it },
                    label = { Text("Custom quantity (${p.unit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = !valid && customText.isNotBlank(),
                    supportingText = {
                        if (!valid && customText.isNotBlank()) {
                            Text("Must be between 0.1 and ${FormatUtils.formatQty(p.availableStock)} ${p.unit}")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(color = MistSage, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Total Price", style = MaterialTheme.typography.labelLarge, color = ForestGreen)
                        Text(FormatUtils.formatRupees(if (valid) calculatedTotal else 0.0), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ForestGreen)
                    }
                }
                Text("Pickup directly from farm • ₹0 delivery fee", style = MaterialTheme.typography.labelSmall, color = EarthyBrown)
            }
        },
        confirmButton = {
            Button(onClick = { onAddToCart(parsedQty) }, enabled = valid, modifier = Modifier.testTag("confirm_add_to_cart")) {
                Text("Add to Cart")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CustomerNearbyFarmersTab(
    farmers: List<FarmerWithDetails>,
    customerCoords: Pair<Double, Double>?,
    vm: MainViewModel,
    onViewFarmerProducts: (Long) -> Unit
) {
    val context = LocalContext.current
    val locLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val ok = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) {
            vm.captureCurrentLocation(context, { _, _ -> vm.showMessage("Sorting farms by distance!") }, { vm.showMessage(it, isError = true) })
        }
    }

    val sortedFarmers = remember(farmers, customerCoords) {
        if (customerCoords == null) farmers
        else farmers.sortedBy { fwd ->
            val lat = fwd.location?.latitude
            val lng = fwd.location?.longitude
            if (lat != null && lng != null) FormatUtils.haversineKm(customerCoords.first, customerCoords.second, lat, lng)
            else Double.MAX_VALUE
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedButton(
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        vm.captureCurrentLocation(context, { _, _ -> vm.showMessage("Updated your GPS location!") }, { vm.showMessage(it, isError = true) })
                    } else {
                        locLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (customerCoords != null) "Refresh Distance from My GPS" else "Use My GPS to Find Nearest Farms")
            }
        }
        items(sortedFarmers, key = { it.farmer.id }) { fwd ->
            val loc = fwd.location
            val distanceText = if (customerCoords != null && loc?.latitude != null && loc.longitude != null) {
                val km = FormatUtils.haversineKm(customerCoords.first, customerCoords.second, loc.latitude, loc.longitude)
                String.format(Locale.US, "%.1f km away", km)
            } else null

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(fwd.farmer.farmName, style = MaterialTheme.typography.titleMedium, color = ForestGreen, modifier = Modifier.weight(1f))
                        StatusBadge(fwd.farmer.verificationStatus)
                    }
                    Text("${fwd.profile.fullName} • ${fwd.profile.mobile}", style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                    Text("${fwd.farmer.farmAddress}, ${fwd.farmer.village}, ${fwd.farmer.district}", style = MaterialTheme.typography.bodySmall)
                    if (distanceText != null) {
                        Text("📍 $distanceText", style = MaterialTheme.typography.labelMedium, color = LeafGreen, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onViewFarmerProducts(fwd.farmer.id) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("View Products", maxLines = 1)
                        }
                        GoogleMapsButton(
                            label = "Maps",
                            enabled = loc?.isConfigured == true && loc.latitude != null && loc.longitude != null,
                            onClick = {
                                if (loc?.latitude != null && loc.longitude != null) {
                                    FormatUtils.openGoogleMapsDirections(context, loc.latitude, loc.longitude, customerCoords?.first, customerCoords?.second)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerMarketPricesTab(marketPrices: List<MarketPriceEntity>) {
    val hasLive = marketPrices.any { it.isLive }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            if (!hasLive) {
                Surface(color = SoftHarvest, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Live AGMARKNET API key is not configured. Showing clearly labeled DEMO REF market reference prices.",
                        style = MaterialTheme.typography.bodySmall,
                        color = EarthyBrown,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
        items(marketPrices, key = { it.id }) { mp ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(mp.commodityName, style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                        Text("${mp.marketName} • ${mp.district}, ${mp.state}", style = MaterialTheme.typography.bodySmall, color = MutedCharcoal)
                        Text("Date: ${mp.marketDate}", style = MaterialTheme.typography.labelSmall, color = MutedCharcoal)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        StatusBadge(mp.sourceType)
                        Text("${FormatUtils.formatRupees(mp.modalPricePerKg)}/kg", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ForestGreen)
                        Text("₹${mp.minPricePerKg.toInt()}–${mp.maxPricePerKg.toInt()}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
