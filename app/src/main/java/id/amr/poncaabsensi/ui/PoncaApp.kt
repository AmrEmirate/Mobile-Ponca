package id.amr.poncaabsensi.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import id.amr.poncaabsensi.data.local.SecurityManager
import id.amr.poncaabsensi.ui.dashboard.DashboardViewModel
import id.amr.poncaabsensi.ui.navigation.AppNavGraph
import id.amr.poncaabsensi.ui.navigation.NavRoutes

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
