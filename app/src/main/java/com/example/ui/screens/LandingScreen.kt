package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun LandingScreen(
    products: List<ProductWithDetails>,
    farmers: List<FarmerWithDetails>,
    marketPrices: List<MarketPriceEntity>,
    onRegisterFarmer: () -> Unit,
    onContinueCustomer: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenAdminAccess: () -> Unit
) {
    val context = LocalContext.current
    val hasLivePrices = marketPrices.any { it.isLive }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Hero Section
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(410.dp)
                ) {
                    ProduceImage(
                        imageKey = "hero",
                        contentDescription = "Sunlit organic local farm with fresh harvest crate",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        DeepPine.copy(alpha = 0.72f),
                                        DeepPine.copy(alpha = 0.35f),
                                        DeepPine.copy(alpha = 0.92f)
                                    )
                                )
                            )
                    )
                    // Top bar overlay
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = PureWhite,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.farmdirect_icon_1798182463317),
                                    contentDescription = "FarmDirect Logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Column {
                                Text(
                                    text = "FarmDirect",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite
                                )
                                Text(
                                    text = "Local Farmer System",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SoftSage
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = onOpenLogin,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = PureWhite.copy(alpha = 0.92f),
                                contentColor = ForestGreen
                            ),
                            modifier = Modifier.testTag("landing_login_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sign In")
                        }
                    }

                    // Bottom hero content
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = HarvestGold,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "NO HOME DELIVERY • DIRECT FARM PICKUP",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "From Local Farms\nto Your Hands",
                            style = MaterialTheme.typography.displayLarge,
                            color = PureWhite
                        )
                        Text(
                            text = "Fresh, Direct and Fair. Pre-book harvest directly from local farmers and collect straight from the farm gate.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureWhite.copy(alpha = 0.9f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onRegisterFarmer,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MintSprout,
                                    contentColor = DeepPine
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .testTag("register_farmer_cta")
                            ) {
                                Text("Register as Farmer", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = onContinueCustomer,
                                border = BorderStroke(1.5.dp, PureWhite),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = DeepPine.copy(alpha = 0.45f),
                                    contentColor = PureWhite
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .testTag("continue_customer_cta")
                            ) {
                                Text("Continue as Customer", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            // Local storage transparency note (since cloud backend was skipped)
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MistSage,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, FreshLeaf.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Storage, contentDescription = null, tint = ForestGreen, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Running in offline-ready local database mode (Room SQLite). Sample farms, products & prices are clearly labeled DEMO.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ForestGreen
                            )
                        }
                    }
                }
            }

            // 2. Introduction
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Direct Farm-to-Customer Platform", style = MaterialTheme.typography.headlineMedium, color = ForestGreen)
                    Text(
                        "FarmDirect eliminates middlemen by letting nearby families pre-book fresh vegetables, fruits, grains, pulses, spices, and dairy directly from farmers. Farmers decide their own fair selling prices, prepare orders in advance, and share exact GPS directions for personal farm pickup.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 3. How It Works
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("How It Works", style = MaterialTheme.typography.headlineMedium, color = ForestGreen)
                    StepCard("01", "Browse & Reserve", "Search nearby farmers, choose exact quantities (1 kg, 2 kg, 5 kg, 10 kg or custom), and book in advance.", Icons.Filled.ShoppingBasket)
                    StepCard("02", "Farmer Prepares Order", "Farmers verify stock, accept bookings, reserve quantities safely, and pack produce fresh.", Icons.Filled.Inventory2)
                    StepCard("03", "Navigate & Pick Up", "Open genuine GPS coordinates in Google Maps, tap 'I'm on my way' & 'I have arrived', and collect at the farm.", Icons.Filled.Directions)
                }
            }

            // 4 & 5. Farmer Benefits & Customer Benefits
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BenefitBlock(
                        title = "Benefits for Farmers",
                        accent = ForestGreen,
                        bg = MistSage,
                        items = listOf(
                            "Full price control — mandi rates never overwrite yours",
                            "Zero commission or middleman cuts",
                            "Complete Kannada (ಕನ್ನಡ) & English dashboard",
                            "Real-time arrival alerts before customers reach the gate"
                        )
                    )
                    BenefitBlock(
                        title = "Benefits for Customers",
                        accent = EarthyBrown,
                        bg = SoftClay.copy(alpha = 0.65f),
                        items = listOf(
                            "Harvest-fresh produce straight from verified local farms",
                            "Transparent comparison with market reference prices",
                            "Flexible multi-farmer booking grouped cleanly per farm",
                            "Zero delivery fees — turn-by-turn Google Maps farm pickup"
                        )
                    )
                }
            }

            // 6. Featured Agricultural Products
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Featured Produce", style = MaterialTheme.typography.headlineMedium, color = ForestGreen)
                        TextButton(onClick = onContinueCustomer) {
                            Text("Browse All")
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(products.take(6), key = { it.product.id }) { item ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = PureWhite,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                                modifier = Modifier.width(185.dp)
                            ) {
                                Column {
                                    Box(modifier = Modifier.height(120.dp).fillMaxWidth()) {
                                        ProduceImage(
                                            imageKey = item.product.imageKey,
                                            contentDescription = item.product.name,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (item.product.isDemo) {
                                            DemoChip(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            item.product.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${item.farmer.village}, ${item.farmer.district}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "${FormatUtils.formatRupees(item.product.sellingPrice)}/${item.product.unit}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = ForestGreen,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                "${FormatUtils.formatQty(item.product.availableStock)} ${item.product.unit}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EarthyBrown
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Nearby Farms
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Local Farms Ready for Pickup", style = MaterialTheme.typography.headlineMedium, color = ForestGreen)
                    farmers.filter { it.location?.isConfigured == true }.take(3).forEach { fwd ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = PureWhite,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(SoftSage),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Agriculture, contentDescription = null, tint = ForestGreen)
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(fwd.farmer.farmName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                        StatusBadge(fwd.farmer.verificationStatus)
                                    }
                                    Text("${fwd.profile.fullName} • ${fwd.farmer.village}, ${fwd.farmer.district}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(
                                    onClick = {
                                        val lat = fwd.location?.latitude
                                        val lng = fwd.location?.longitude
                                        if (lat != null && lng != null) {
                                            FormatUtils.openGoogleMapsDirections(context, lat, lng)
                                        }
                                    }
                                ) {
                                    Icon(Icons.Filled.Directions, contentDescription = "Open farm in Google Maps", tint = LeafGreen)
                                }
                            }
                        }
                    }
                }
            }

            // 8. Daily Market Prices Preview
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Market Reference Prices", style = MaterialTheme.typography.headlineMedium, color = ForestGreen)
                        StatusBadge(if (hasLivePrices) "AGMARKNET_LIVE" else "DEMO_REFERENCE")
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!hasLivePrices) {
                                Text(
                                    "Note: Live AGMARKNET API key is not configured. Displaying clearly labeled DEMO reference prices.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EarthyBrown
                                )
                            }
                            marketPrices.take(5).forEachIndexed { idx, mp ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(mp.commodityName, style = MaterialTheme.typography.titleSmall)
                                        Text("${mp.marketName} • ${mp.marketDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("${FormatUtils.formatRupees(mp.modalPricePerKg)}/kg", style = MaterialTheme.typography.labelLarge, color = ForestGreen, fontWeight = FontWeight.Bold)
                                        Text("₹${mp.minPricePerKg.toInt()}–${mp.maxPricePerKg.toInt()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (idx < 4) HorizontalDivider(color = WarmLinen)
                            }
                        }
                    }
                }
            }

            // 9. Why Choose Us
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Why Choose FarmDirect", style = MaterialTheme.typography.headlineMedium, color = ForestGreen)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WhyTile("Fair Trade", "100% paid directly to farmer", Icons.Filled.Handshake, Modifier.weight(1f))
                        WhyTile("Fresh Pickup", "Zero warehouse delays", Icons.Filled.Spa, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WhyTile("Real GPS", "Verified farm directions", Icons.Filled.LocationOn, Modifier.weight(1f))
                        WhyTile("Bilingual", "Full Kannada & English", Icons.Filled.Translate, Modifier.weight(1f))
                    }
                }
            }

            // 10 & 11. Contact & Footer
            item {
                Surface(
                    color = DeepPine,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Local Farmer Management System", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                        Text(
                            "\"From Local Farms to Your Hands – Fresh, Direct and Fair.\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftSage
                        )
                        HorizontalDivider(color = PureWhite.copy(alpha = 0.16f))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Email, contentDescription = null, tint = MintSprout, modifier = Modifier.size(16.dp))
                            Text("support@farmdirect.local", style = MaterialTheme.typography.bodySmall, color = PureWhite.copy(alpha = 0.85f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Phone, contentDescription = null, tint = MintSprout, modifier = Modifier.size(16.dp))
                            Text("+91 80000 12345 (Farmer Helpdesk)", style = MaterialTheme.typography.bodySmall, color = PureWhite.copy(alpha = 0.85f))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TextButton(
                                onClick = onOpenLogin,
                                colors = ButtonDefaults.textButtonColors(contentColor = SoftSage)
                            ) {
                                Text("Account Login")
                            }
                            TextButton(
                                onClick = onOpenAdminAccess,
                                colors = ButtonDefaults.textButtonColors(contentColor = HarvestGold)
                            ) {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Admin Portal")
                            }
                        }
                        Text(
                            "© 2026 FarmDirect • Strict Farm Pickup Only (No Home Delivery)",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepCard(number: String, title: String, body: String, icon: ImageVector) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ForestGreen),
                contentAlignment = Alignment.Center
            ) {
                Text(number, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = PureWhite)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(icon, contentDescription = null, tint = LeafGreen, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun BenefitBlock(title: String, accent: Color, bg: Color, items: List<String>) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
            items.forEach { bullet ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                    Text(bullet, style = MaterialTheme.typography.bodyMedium, color = CharcoalText)
                }
            }
        }
    }
}

@Composable
private fun WhyTile(title: String, desc: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Surface(
        color = PureWhite,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = FreshLeaf, modifier = Modifier.size(22.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, color = ForestGreen)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
