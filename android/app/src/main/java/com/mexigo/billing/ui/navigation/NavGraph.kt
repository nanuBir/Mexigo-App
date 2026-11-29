package com.mexigo.billing.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.mexigo.billing.ui.dashboard.DashboardScreen
import com.mexigo.billing.ui.invoice.CreateInvoiceScreen
import com.mexigo.billing.ui.item.ItemsScreen
import com.mexigo.billing.ui.party.PartyScreen
import com.mexigo.billing.ui.payment.PaymentScreen
import com.mexigo.billing.ui.report.GstReportScreen

sealed class Screen(val route: String) {
    object Dashboard : Screen("dashboard")
    object Parties : Screen("parties")
    object Items : Screen("items")
    object CreateInvoice : Screen("create_invoice")
    object Payments : Screen("payments")
    object GstReports : Screen("gst_reports")
}

@Composable
fun MexigoNavGraph(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = Screen.Dashboard.route
    ) {
        composable(Screen.Dashboard.route) {
            DashboardScreen(
                onNavigateToParties = { navController.navigate(Screen.Parties.route) },
                onNavigateToItems = { navController.navigate(Screen.Items.route) },
                onNavigateToCreateInvoice = { navController.navigate(Screen.CreateInvoice.route) },
                onNavigateToPayments = { navController.navigate(Screen.Payments.route) },
                onNavigateToGstReports = { navController.navigate(Screen.GstReports.route) }
            )
        }
        composable(Screen.Parties.route) {
            PartyScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Items.route) {
            ItemsScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.CreateInvoice.route) {
            CreateInvoiceScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Payments.route) {
            PaymentScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.GstReports.route) {
            GstReportScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
