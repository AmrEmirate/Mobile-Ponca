package id.amr.poncafood.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import id.amr.poncafood.data.local.SecurityManager
import id.amr.poncafood.ui.dashboard.DashboardViewModel
import id.amr.poncafood.ui.navigation.AppNavGraph
import id.amr.poncafood.ui.navigation.NavRoutes

@Composable
fun PoncaApp() {
    val context = LocalContext.current
    val securityManager = SecurityManager(context)
    val loginDestination = if (securityManager.hasPin() && securityManager.getToken() != null) NavRoutes.LOGIN else NavRoutes.INITIAL_LOGIN
    val navController = rememberNavController()
    val sharedDashboardViewModel: DashboardViewModel = viewModel()

    AppNavGraph(
        navController = navController,
        securityManager = securityManager,
        sharedDashboardViewModel = sharedDashboardViewModel,
        loginDestination = loginDestination
    )
}
