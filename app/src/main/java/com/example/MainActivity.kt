package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.UserRole
import com.example.ui.screens.*
import com.example.ui.theme.FarmDirectTheme
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusCrimson
import com.example.ui.viewmodel.MainViewModel

private enum class AppRoute {
    LANDING, LOGIN, REGISTER_FARMER, REGISTER_CUSTOMER, ADMIN_SETUP, DASHBOARD
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FarmDirectTheme {
                FarmDirectApp()
            }
        }
    }
}

@Composable
private fun FarmDirectApp(vm: MainViewModel = viewModel()) {
    val currentProfile by vm.currentProfile.collectAsState()
    val products by vm.allProducts.collectAsState()
    val farmers by vm.allFarmers.collectAsState()
    val marketPrices by vm.allMarketPrices.collectAsState()
    val uiMessage by vm.message.collectAsState()

    var route by remember { mutableStateOf(AppRoute.LANDING) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Auto-route to role dashboard when authenticated
    LaunchedEffect(currentProfile?.id, currentProfile?.role) {
        if (currentProfile != null) {
            route = AppRoute.DASHBOARD
        }
    }

    LaunchedEffect(uiMessage?.id) {
        val msg = uiMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = msg.text,
            duration = SnackbarDuration.Short
        )
        vm.clearMessage()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (route) {
            AppRoute.LANDING -> LandingScreen(
                products = products,
                farmers = farmers,
                marketPrices = marketPrices,
                onRegisterFarmer = { route = AppRoute.REGISTER_FARMER },
                onContinueCustomer = { route = AppRoute.REGISTER_CUSTOMER },
                onOpenLogin = { route = AppRoute.LOGIN },
                onOpenAdminAccess = { route = AppRoute.ADMIN_SETUP }
            )
            AppRoute.LOGIN -> LoginScreen(
                vm = vm,
                onBack = { route = AppRoute.LANDING },
                onGoRegisterFarmer = { route = AppRoute.REGISTER_FARMER },
                onGoRegisterCustomer = { route = AppRoute.REGISTER_CUSTOMER },
                onGoAdminSetup = { route = AppRoute.ADMIN_SETUP },
                onLoggedIn = { route = AppRoute.DASHBOARD }
            )
            AppRoute.REGISTER_FARMER -> FarmerRegisterScreen(
                vm = vm,
                onBack = { route = AppRoute.LANDING },
                onRegistered = { route = AppRoute.DASHBOARD }
            )
            AppRoute.REGISTER_CUSTOMER -> CustomerRegisterScreen(
                vm = vm,
                onBack = { route = AppRoute.LANDING },
                onRegistered = { route = AppRoute.DASHBOARD }
            )
            AppRoute.ADMIN_SETUP -> AdminSetupScreen(
                vm = vm,
                onBack = { route = AppRoute.LANDING },
                onSetupComplete = { route = AppRoute.DASHBOARD }
            )
            AppRoute.DASHBOARD -> {
                val p = currentProfile
                when (p?.role) {
                    UserRole.FARMER -> FarmerDashboardScreen(
                        vm = vm,
                        onLogout = { route = AppRoute.LANDING }
                    )
                    UserRole.CUSTOMER -> CustomerDashboardScreen(
                        vm = vm,
                        onLogout = { route = AppRoute.LANDING }
                    )
                    UserRole.ADMIN -> AdminDashboardScreen(
                        vm = vm,
                        onLogout = { route = AppRoute.LANDING }
                    )
                    else -> {
                        route = AppRoute.LANDING
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 84.dp, start = 16.dp, end = 16.dp)
        ) { data ->
            val isErr = uiMessage?.isError == true
            Snackbar(
                snackbarData = data,
                containerColor = if (isErr) StatusCrimson else ForestGreen,
                contentColor = PureWhite
            )
        }
    }
}
