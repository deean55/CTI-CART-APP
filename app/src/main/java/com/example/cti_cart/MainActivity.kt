package com.example.cti_cart

import com.example.cti_cart.ui.screens.RegisterScreen
import com.example.cti_cart.ui.screens.RoleSelectionScreen
import com.example.cti_cart.ui.screens.SplashScreen
import com.example.cti_cart.ui.screens.WelcomeScreen
import com.example.cti_cart.ui.screens.LoginScreen


import com.example.cti_cart.ui.screens.OtpLoginScreen
import com.example.cti_cart.ui.screens.ViewMachinesScreen
import com.example.cti_cart.ui.screens.CertificatesScreen
import com.example.cti_cart.ui.screens.CertificateFormScreen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import com.example.cti_cart.ui.theme.CTICARTTheme
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.LocalReducedMotion
import com.example.cti_cart.ui.theme.ThemePrefs
import com.example.cti_cart.ui.theme.isAppInDarkTheme
import androidx.navigation.compose.*
import com.example.cti_cart.ui.screens.ChatScreen
import com.example.cti_cart.ui.screens.MessagesScreen
import com.example.cti_cart.ui.screens.OrdersScreen
import com.example.cti_cart.ui.screens.OrderDetailScreen
import com.example.cti_cart.ui.screens.AddDetailsScreen
import com.example.cti_cart.ui.screens.AddMachineScreen
import com.example.cti_cart.ui.screens.BuyerDashboardScreen
import com.example.cti_cart.ui.screens.BuyerRFQsScreen
import com.example.cti_cart.ui.screens.DrawingViewerScreen
import com.example.cti_cart.ui.screens.MapPickerScreen
import com.example.cti_cart.ui.screens.MyRFQsScreen
import com.example.cti_cart.ui.screens.MyQuotesScreen
import com.example.cti_cart.ui.screens.NewQuoteScreen
import com.example.cti_cart.ui.screens.QuotesForRFQScreen
import com.example.cti_cart.ui.screens.PostRFQScreen
import com.example.cti_cart.ui.screens.SupplierDashboardScreen


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ThemePrefs.load(this)
        setContent {
            val dark = isAppInDarkTheme()
            DisposableEffect(dark) {
                val transparent = android.graphics.Color.TRANSPARENT
                enableEdgeToEdge(
                    statusBarStyle = if (dark) SystemBarStyle.dark(transparent)
                    else SystemBarStyle.light(transparent, transparent),
                    navigationBarStyle = if (dark) SystemBarStyle.dark(transparent)
                    else SystemBarStyle.light(transparent, transparent)
                )
                onDispose { }
            }
            CTICARTTheme(darkTheme = dark) {
            val navController = rememberNavController()
            val reduced = LocalReducedMotion.current
            val ms = 320

            NavHost(
                navController = navController,
                startDestination = "splash",
                modifier = Modifier
                    .fillMaxSize()
                    .background(CtiTheme.colors.background),
                enterTransition = {
                    if (reduced) EnterTransition.None
                    else slideInHorizontally(tween(ms)) { it / 6 } + fadeIn(tween(ms))
                },
                exitTransition = {
                    if (reduced) ExitTransition.None
                    else slideOutHorizontally(tween(ms)) { -it / 10 } + fadeOut(tween(ms / 2))
                },
                popEnterTransition = {
                    if (reduced) EnterTransition.None
                    else slideInHorizontally(tween(ms)) { -it / 10 } + fadeIn(tween(ms))
                },
                popExitTransition = {
                    if (reduced) ExitTransition.None
                    else slideOutHorizontally(tween(ms)) { it / 6 } + fadeOut(tween(ms / 2))
                }
            ) {

                composable("splash") {
                    SplashScreen(navController)
                }

                composable("welcome") {
                    WelcomeScreen(navController)
                }

                composable("login") {
                    LoginScreen(navController)
                }

                composable("register") {
                    RegisterScreen(navController)
                }

                composable("role") {
                    RoleSelectionScreen(navController)
                }

                composable("supplier_dashboard") {
                    SupplierDashboardScreen(navController)
                }
                composable("add_details") {
                    AddDetailsScreen(navController)
                }
                composable("buyer_dashboard") {
                    BuyerDashboardScreen(navController)}
                // -------- ADD MACHINE --------
                composable("add_machine") {
                    AddMachineScreen(navController)
                }
                // -------- EDIT MACHINE (IMPORTANT) --------
                composable("add_machine/{machineId}") { backStackEntry ->

                    val machineId = backStackEntry.arguments?.getString("machineId")

                    AddMachineScreen(
                        navController = navController,
                        machineId = machineId
                    )
                }
                composable("post_rfq") {
                    PostRFQScreen(navController)
                }
                composable("post_job") {
                    PostRFQScreen(navController)
                }
                composable("my_rfqs") {
                    MyRFQsScreen(navController)
                }
                composable("my_quotes") {
                    MyQuotesScreen(navController)
                }
                composable("buyer_rfqs") {
                    BuyerRFQsScreen(navController)
                }
                composable("new_quote/{rfqId}") { backStackEntry ->
                    val rfqId = backStackEntry.arguments?.getString("rfqId") ?: ""
                    NewQuoteScreen(
                        navController = navController,
                        rfqId = rfqId
                    )
                }
                composable("rfq_quotes/{rfqId}") { backStackEntry ->
                    val rfqId = backStackEntry.arguments?.getString("rfqId") ?: ""
                    QuotesForRFQScreen(
                        navController = navController,
                        rfqId = rfqId
                    )
                }
                composable("map_picker") {
                    MapPickerScreen(navController)
                }

                composable("viewer/{url}") { backStackEntry ->
                    val url = backStackEntry.arguments?.getString("url") ?: ""
                    DrawingViewerScreen(navController, url)
                }

                composable("upload_machine") { /* UploadMachineScreen() */ }
                composable("view_machines") { ViewMachinesScreen(navController) }
                composable("upload_certificate") { CertificateFormScreen(navController) }
                composable("upload_certificate/{certId}") { backStackEntry ->
                    CertificateFormScreen(navController, backStackEntry.arguments?.getString("certId"))
                }
                composable("view_certificates") { CertificatesScreen(navController) }
                composable("posted_jobs") { /* PostedJobsScreen() */ }
                //CHAT
                composable(
                    route = "chat/{chatId}"
                ) { backStackEntry ->

                    val chatId =
                        backStackEntry.arguments?.getString("chatId") ?: ""

                    ChatScreen(
                        chatId = chatId,
                        onBack = { navController.popBackStack() }
                    )
                }
                // MESSAGES + ORDERS (role = "buyer" | "supplier")
                composable("messages/{role}") { backStackEntry ->
                    MessagesScreen(
                        navController,
                        supplier = backStackEntry.arguments?.getString("role") == "supplier"
                    )
                }
                composable("orders/{role}") { backStackEntry ->
                    OrdersScreen(
                        navController,
                        supplier = backStackEntry.arguments?.getString("role") == "supplier"
                    )
                }
                composable("order/{orderId}/{role}") { backStackEntry ->
                    OrderDetailScreen(
                        navController,
                        orderId = backStackEntry.arguments?.getString("orderId") ?: "",
                        supplier = backStackEntry.arguments?.getString("role") == "supplier"
                    )
                }
                composable("otp") {
                    OtpLoginScreen(navController)
                }

            }
            }
        }
    }
}
