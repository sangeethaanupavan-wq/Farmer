package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.components.DemoChip
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.NoDeliveryBanner
import com.example.ui.theme.*
import com.example.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onGoRegisterFarmer: () -> Unit,
    onGoRegisterCustomer: () -> Unit,
    onGoAdminSetup: () -> Unit,
    onLoggedIn: () -> Unit
) {
    BackHandler { onBack() }
    val isBusy by vm.isBusy.collectAsState()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sign In to FarmDirect") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            NoDeliveryBanner()

            Text("Welcome back", style = MaterialTheme.typography.headlineLarge, color = ForestGreen)
            Text(
                "Sign in to access your Farmer, Customer, or Admin dashboard.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email Address") },
                leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("login_email_input")
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = "Toggle password"
                        )
                    }
                },
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("login_password_input")
            )

            Button(
                onClick = { vm.login(email, password) { onLoggedIn() } },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("login_submit_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                } else {
                    Text("Sign In", fontWeight = FontWeight.Bold)
                }
            }

            // Clearly labeled DEMO quick-fill credentials for instant exploration
            Surface(
                color = MistSage,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, FreshLeaf.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DemoChip("DEMO ACCOUNTS")
                        Text("Tap to autofill", style = MaterialTheme.typography.labelSmall, color = MutedCharcoal)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                email = "ramesh@farmdirect.local"
                                password = "Farmer@123"
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Farmer (ಕನ್ನಡ)", maxLines = 1) }
                        OutlinedButton(
                            onClick = {
                                email = "lakshmi@farmdirect.local"
                                password = "Farmer@123"
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Farmer (EN)", maxLines = 1) }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                email = "customer@farmdirect.local"
                                password = "Customer@123"
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Customer", maxLines = 1) }
                        OutlinedButton(
                            onClick = {
                                email = "admin@farmdirect.local"
                                password = "Admin@123"
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Admin", maxLines = 1) }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            Text("New to FarmDirect?", style = MaterialTheme.typography.titleSmall, color = ForestGreen)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(
                    onClick = onGoRegisterFarmer,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("Register Farmer") }
                FilledTonalButton(
                    onClick = onGoRegisterCustomer,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("Register Customer") }
            }
            TextButton(onClick = onGoAdminSetup) {
                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Authorized Admin Setup")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmerRegisterScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onRegistered: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val isBusy by vm.isBusy.collectAsState()

    var fullName by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var farmName by remember { mutableStateOf("") }
    var farmAddress by remember { mutableStateOf("") }
    var village by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("Karnataka") }
    var latText by remember { mutableStateOf("") }
    var lngText by remember { mutableStateOf("") }
    var landmark by remember { mutableStateOf("") }
    var preferredLang by remember { mutableStateOf("kn") }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            vm.captureCurrentLocation(
                context = context,
                onCaptured = { lat, lng ->
                    latText = String.format("%.6f", lat)
                    lngText = String.format("%.6f", lng)
                    vm.showMessage("GPS captured successfully!")
                },
                onFailure = { vm.showMessage(it, isError = true) }
            )
        } else {
            vm.showMessage("Permission denied. You can enter coordinates manually or update later.", isError = true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Register as Farmer") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NoDeliveryBanner("Sell directly from your farm • Kannada & English supported")

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Preferred Language", style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                LanguageTogglePill(preferredLang, onToggle = { preferredLang = it })
            }

            OutlinedTextField(fullName, { fullName = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(mobile, { mobile = it }, label = { Text("Mobile Number *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(email, { email = it }, label = { Text("Email Address *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(password, { password = it }, label = { Text("Password (min 6 chars) *") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text("Farm Details", style = MaterialTheme.typography.titleMedium, color = ForestGreen)

            OutlinedTextField(farmName, { farmName = it }, label = { Text("Farm Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(farmAddress, { farmAddress = it }, label = { Text("Farm Address *") }, modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(village, { village = it }, label = { Text("Village *") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(district, { district = it }, label = { Text("District *") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(state, { state = it }, label = { Text("State *") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text("GPS Farm Location (optional now, recommended)", style = MaterialTheme.typography.titleSmall, color = ForestGreen)
            OutlinedButton(
                onClick = {
                    val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (hasFine) {
                        vm.captureCurrentLocation(
                            context,
                            onCaptured = { lat, lng ->
                                latText = String.format("%.6f", lat)
                                lngText = String.format("%.6f", lng)
                                vm.showMessage("GPS captured!")
                            },
                            onFailure = { vm.showMessage(it, isError = true) }
                        )
                    } else {
                        locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Capture Current Farm GPS")
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(latText, { latText = it }, label = { Text("Latitude") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(lngText, { lngText = it }, label = { Text("Longitude") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(landmark, { landmark = it }, label = { Text("Village Landmark / Gate Hint") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Button(
                onClick = {
                    vm.registerFarmer(
                        fullName, mobile, email, password, farmName,
                        farmAddress, village, district, state,
                        latText.toDoubleOrNull(), lngText.toDoubleOrNull(),
                        landmark, preferredLang, onRegistered
                    )
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("farmer_register_submit")
            ) {
                Text("Create Farmer Account", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerRegisterScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onRegistered: () -> Unit
) {
    BackHandler { onBack() }
    val isBusy by vm.isBusy.collectAsState()
    var fullName by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Register as Customer") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NoDeliveryBanner("Pre-book fresh harvest & collect directly from the farm")
            OutlinedTextField(fullName, { fullName = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(mobile, { mobile = it }, label = { Text("Mobile Number *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(email, { email = it }, label = { Text("Email Address *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(password, { password = it }, label = { Text("Password (min 6 chars) *") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(address, { address = it }, label = { Text("Your Area / City Address *") }, modifier = Modifier.fillMaxWidth())

            Button(
                onClick = { vm.registerCustomer(fullName, mobile, email, password, address, onRegistered) },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("customer_register_submit")
            ) {
                Text("Create Customer Account", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminSetupScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onSetupComplete: () -> Unit
) {
    BackHandler { onBack() }
    val isBusy by vm.isBusy.collectAsState()
    var fullName by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var setupCode by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Authorized Admin Setup") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = SoftHarvest,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, HarvestGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Public administrator registration is disabled. Only authorized operators holding the setup code may provision a new admin account.\n\nLocal demo setup code: FARM-ADMIN-2026",
                    style = MaterialTheme.typography.bodySmall,
                    color = EarthyBrown,
                    modifier = Modifier.padding(14.dp)
                )
            }
            OutlinedTextField(setupCode, { setupCode = it }, label = { Text("Authorization Setup Code *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(fullName, { fullName = it }, label = { Text("Admin Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(mobile, { mobile = it }, label = { Text("Mobile Number") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(email, { email = it }, label = { Text("Admin Email *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(password, { password = it }, label = { Text("Strong Password (min 8 chars) *") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())

            Button(
                onClick = { vm.setupAdmin(fullName, mobile, email, password, setupCode, onSetupComplete) },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) {
                Text("Provision Admin Account", fontWeight = FontWeight.Bold)
            }
        }
    }
}
