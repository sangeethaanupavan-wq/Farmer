package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.i18n.FarmerStrings
import com.example.ui.i18n.FarmerText
import com.example.ui.theme.*
import com.example.ui.viewmodel.MainViewModel

@Composable
fun FarmerProductsTab(
    t: FarmerText,
    products: List<ProductWithDetails>,
    onAddNew: () -> Unit,
    onEdit: (ProductEntity) -> Unit,
    onDelete: (ProductEntity) -> Unit
) {
    var pendingDelete by remember { mutableStateOf<ProductEntity?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (products.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Inventory2,
                    title = t.emptyProducts,
                    actionLabel = t.navAddProduct,
                    onAction = onAddNew
                )
            }
        } else {
            items(products, key = { it.product.id }) { pwd ->
                val p = pwd.product
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ProduceImage(
                            imageKey = p.imageKey,
                            contentDescription = p.name,
                            modifier = Modifier.size(86.dp).clip(RoundedCornerShape(12.dp))
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(p.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (p.isDemo) DemoChip()
                            }
                            Text(pwd.category?.nameEn.orEmpty(), style = MaterialTheme.typography.labelSmall, color = FreshLeaf)
                            Text(
                                "${t.yourPriceLabel}: ${FormatUtils.formatRupees(p.sellingPrice)}/${p.unit}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ForestGreen,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${t.statAvailableProducts}: ${FormatUtils.formatQty(p.availableStock)} ${p.unit}  •  ${t.reservedLabel}: ${FormatUtils.formatQty(p.reservedStock)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedCharcoal
                            )
                            pwd.latestMarketPrice?.let { mp ->
                                Text(
                                    "${t.marketRefLabel}: ${FormatUtils.formatRupees(mp.modalPricePerKg)}/kg (${mp.marketDate})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EarthyBrown
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { onEdit(p) }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(t.edit)
                                }
                                TextButton(
                                    onClick = { pendingDelete = p },
                                    colors = ButtonDefaults.textButtonColors(contentColor = StatusCrimson),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(t.deleteProduct)
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(64.dp)) }
    }

    pendingDelete?.let { p ->
        ConfirmDialog(
            title = t.confirmDelete,
            message = "${t.confirmDeleteMsg}\n\n${p.name}",
            confirmText = t.deleteProduct,
            cancelText = t.cancel,
            isDestructive = true,
            onConfirm = {
                onDelete(p)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
fun FarmerAddEditProductTab(
    t: FarmerText,
    isKn: Boolean,
    farmerId: Long,
    categories: List<ProductCategoryEntity>,
    existing: ProductEntity?,
    onSave: (ProductEntity) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var desc by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var selectedCatId by remember(existing, categories) { mutableStateOf(existing?.categoryId ?: categories.firstOrNull()?.id ?: 1L) }
    var unit by remember(existing) { mutableStateOf(existing?.unit ?: "kg") }
    var priceText by remember(existing) { mutableStateOf(existing?.sellingPrice?.let { FormatUtils.formatQty(it) }.orEmpty()) }
    var stockText by remember(existing) { mutableStateOf(existing?.availableStock?.let { FormatUtils.formatQty(it) }.orEmpty()) }
    var commodityKey by remember(existing) { mutableStateOf(existing?.commodityKey.orEmpty()) }
    var imageKey by remember(existing) { mutableStateOf(existing?.imageKey ?: "veg") }
    var isAvailable by remember(existing) { mutableStateOf(existing?.isAvailable ?: true) }

    val units = listOf("kg", "g", "L", "piece", "bag")

    // Zero-permission Android Photo Picker (Google Play compliant!)
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            imageKey = uri.toString()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Image preview & Photo Picker button
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProduceImage(
                    imageKey = imageKey,
                    contentDescription = "Selected product photo",
                    modifier = Modifier.size(84.dp).clip(RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(t.uploadPhoto, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("veg" to "Veg", "fruits" to "Fruits", "grains" to "Grains").forEach { (key, label) ->
                            FilterChip(
                                selected = imageKey == key,
                                onClick = { imageKey = key },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        OutlinedTextField(name, { name = it }, label = { Text("${t.productName} *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(desc, { desc = it }, label = { Text(t.productDesc) }, minLines = 2, modifier = Modifier.fillMaxWidth())

        Text(t.category, style = MaterialTheme.typography.labelLarge, color = ForestGreen)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories, key = { it.id }) { cat ->
                FilterChip(
                    selected = selectedCatId == cat.id,
                    onClick = { selectedCatId = cat.id },
                    label = { Text(if (isKn) cat.nameKn else cat.nameEn) }
                )
            }
        }

        Text(t.unit, style = MaterialTheme.typography.labelLarge, color = ForestGreen)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(units) { u ->
                FilterChip(selected = unit == u, onClick = { unit = u }, label = { Text(u) })
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it },
                label = { Text("${t.sellingPrice} *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = stockText,
                onValueChange = { stockText = it },
                label = { Text("${t.availableStock} *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = commodityKey,
            onValueChange = { commodityKey = it },
            label = { Text(t.commodityMatch) },
            placeholder = { Text("e.g., Tomato, Mango, Turmeric") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(t.markAvailable, style = MaterialTheme.typography.titleSmall)
            Switch(checked = isAvailable, onCheckedChange = { isAvailable = it })
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f).heightIn(min = 50.dp)) {
                Text(t.cancel)
            }
            Button(
                onClick = {
                    val price = priceText.toDoubleOrNull() ?: 0.0
                    val stock = stockText.toDoubleOrNull() ?: 0.0
                    onSave(
                        (existing ?: ProductEntity(
                            farmerId = farmerId,
                            categoryId = selectedCatId,
                            name = name,
                            description = desc,
                            unit = unit,
                            sellingPrice = price,
                            availableStock = stock
                        )).copy(
                            categoryId = selectedCatId,
                            name = name,
                            description = desc,
                            unit = unit,
                            sellingPrice = price,
                            availableStock = stock,
                            commodityKey = commodityKey,
                            imageKey = imageKey,
                            isAvailable = isAvailable
                        )
                    )
                },
                modifier = Modifier.weight(1f).heightIn(min = 50.dp)
            ) {
                Text(if (existing != null) t.updateProduct else t.saveProduct)
            }
        }
    }
}

@Composable
fun FarmerStockTab(
    t: FarmerText,
    products: List<ProductWithDetails>,
    onSaveStock: (Long, Double, Boolean) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (products.isEmpty()) {
            item { EmptyStateCard(Icons.Filled.Tune, t.emptyProducts) }
        } else {
            items(products, key = { it.product.id }) { pwd ->
                val p = pwd.product
                var stockDraft by remember(p.id, p.availableStock) { mutableStateOf(FormatUtils.formatQty(p.availableStock)) }
                var availDraft by remember(p.id, p.isAvailable) { mutableStateOf(p.isAvailable) }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleSmall)
                                Text("${t.reservedLabel}: ${FormatUtils.formatQty(p.reservedStock)} ${p.unit}", style = MaterialTheme.typography.bodySmall, color = EarthyBrown)
                            }
                            Switch(checked = availDraft, onCheckedChange = { availDraft = it })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = stockDraft,
                                onValueChange = { stockDraft = it },
                                label = { Text("${t.availableStock} (${p.unit})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val qty = stockDraft.toDoubleOrNull() ?: p.availableStock
                                    onSaveStock(p.id, qty, availDraft)
                                },
                                modifier = Modifier.heightIn(min = 50.dp)
                            ) { Text(t.updateStockBtn) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FarmerLocationTab(
    t: FarmerText,
    farmer: FarmerWithDetails?,
    vm: MainViewModel
) {
    val context = LocalContext.current
    val loc = farmer?.location
    var latText by remember(loc) { mutableStateOf(loc?.latitude?.let { String.format("%.6f", it) }.orEmpty()) }
    var lngText by remember(loc) { mutableStateOf(loc?.longitude?.let { String.format("%.6f", it) }.orEmpty()) }
    var landmark by remember(loc) { mutableStateOf(loc?.landmark.orEmpty()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            vm.captureCurrentLocation(
                context,
                onCaptured = { lat, lng ->
                    latText = String.format("%.6f", lat)
                    lngText = String.format("%.6f", lng)
                    vm.showMessage("GPS captured! Tap Save to confirm.")
                },
                onFailure = { vm.showMessage(it, isError = true) }
            )
        } else {
            vm.showMessage(t.gpsPermissionNeeded, isError = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(t.farmLocationSubtitle, style = MaterialTheme.typography.bodyMedium, color = MutedCharcoal)
        StatusBadge(if (loc?.isConfigured == true) t.locationSavedBadge else t.locationNotSetBadge)

        Button(
            onClick = {
                val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (hasFine) {
                    vm.captureCurrentLocation(
                        context,
                        onCaptured = { lat, lng ->
                            latText = String.format("%.6f", lat)
                            lngText = String.format("%.6f", lng)
                            vm.showMessage("GPS captured! Tap Save to confirm.")
                        },
                        onFailure = { vm.showMessage(it, isError = true) }
                    )
                } else {
                    permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
        ) {
            Icon(Icons.Filled.MyLocation, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(t.useGpsBtn)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(latText, { latText = it }, label = { Text(t.latitudeLabel) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(lngText, { lngText = it }, label = { Text(t.longitudeLabel) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(landmark, { landmark = it }, label = { Text(t.landmarkLabel) }, modifier = Modifier.fillMaxWidth())

        Button(
            onClick = {
                val lat = latText.toDoubleOrNull()
                val lng = lngText.toDoubleOrNull()
                if (lat == null || lng == null) {
                    vm.showMessage("Please enter valid numeric latitude and longitude.", isError = true)
                } else {
                    vm.saveFarmLocation(lat, lng, landmark)
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
        ) {
            Icon(Icons.Filled.Save, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(t.saveLocationBtn)
        }

        val previewLat = latText.toDoubleOrNull()
        val previewLng = lngText.toDoubleOrNull()
        GoogleMapsButton(
            label = t.openInMapsBtn,
            enabled = previewLat != null && previewLng != null,
            onClick = {
                if (previewLat != null && previewLng != null) {
                    FormatUtils.openGoogleMapsDirections(context, previewLat, previewLng)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun FarmerHelpTab(t: FarmerText, isKn: Boolean) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(t.helpSubtitle, style = MaterialTheme.typography.bodyMedium, color = MutedCharcoal)
        }
        items(FarmerStrings.helpSteps, key = { it.number }) { step ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier.size(34.dp).clip(CircleShape).background(ForestGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${step.number}", color = PureWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (isKn) step.titleKn else step.titleEn, style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                        Text(if (isKn) step.bodyKn else step.bodyEn, style = MaterialTheme.typography.bodySmall, color = CharcoalText)
                    }
                }
            }
        }
    }
}

@Composable
fun FarmerProfileTab(
    t: FarmerText,
    isKn: Boolean,
    profile: ProfileEntity?,
    farmer: FarmerWithDetails?,
    currentLang: String,
    onToggleLang: (String) -> Unit,
    onSave: (String, String, String, String, String, String, String) -> Unit,
    onLogout: () -> Unit
) {
    var name by remember(profile) { mutableStateOf(profile?.fullName.orEmpty()) }
    var mobile by remember(profile) { mutableStateOf(profile?.mobile.orEmpty()) }
    var farmName by remember(farmer) { mutableStateOf(farmer?.farmer?.farmName.orEmpty()) }
    var farmAddr by remember(farmer) { mutableStateOf(farmer?.farmer?.farmAddress.orEmpty()) }
    var village by remember(farmer) { mutableStateOf(farmer?.farmer?.village.orEmpty()) }
    var district by remember(farmer) { mutableStateOf(farmer?.farmer?.district.orEmpty()) }
    var state by remember(farmer) { mutableStateOf(farmer?.farmer?.state.orEmpty()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(t.verificationStatusLabel, style = MaterialTheme.typography.titleSmall)
            farmer?.farmer?.verificationStatus?.let { StatusBadge(it, kannada = isKn) }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(t.preferredLangLabel, style = MaterialTheme.typography.titleSmall)
            LanguageTogglePill(currentLang, onToggleLang)
        }
        OutlinedTextField(name, { name = it }, label = { Text(t.fullNameLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(mobile, { mobile = it }, label = { Text(t.mobileLabel) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(farmName, { farmName = it }, label = { Text(t.farmNameLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(farmAddr, { farmAddr = it }, label = { Text(t.farmAddressLabel) }, modifier = Modifier.fillMaxWidth())
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(village, { village = it }, label = { Text(t.villageLabel) }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(district, { district = it }, label = { Text(t.districtLabel) }, singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(state, { state = it }, label = { Text(t.stateLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())

        Button(
            onClick = { onSave(name, mobile, farmName, farmAddr, village, district, state) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
        ) { Text(t.saveProfileBtn) }

        OutlinedButton(
            onClick = onLogout,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusCrimson),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text(t.logout) }
    }
}
