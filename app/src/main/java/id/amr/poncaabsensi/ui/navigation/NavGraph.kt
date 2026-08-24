package id.amr.poncaabsensi.ui.navigation

import android.widget.Toast
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import id.amr.poncaabsensi.data.local.SecurityManager
import id.amr.poncaabsensi.ui.admin.AdminGeofencingScreen
import id.amr.poncaabsensi.ui.admin.AdminReportScreen
import id.amr.poncaabsensi.ui.auth.AuthViewModel
import id.amr.poncaabsensi.ui.auth.FaceRegistrationScreen
import id.amr.poncaabsensi.ui.auth.InitialLoginScreen
import id.amr.poncaabsensi.ui.auth.LoginScreen
import id.amr.poncaabsensi.ui.auth.SetPinScreen
import id.amr.poncaabsensi.ui.auth.SplashScreen
import id.amr.poncaabsensi.ui.camera.CameraScreen
import id.amr.poncaabsensi.ui.dashboard.DashboardScreen
import id.amr.poncaabsensi.ui.dashboard.DashboardViewModel
import id.amr.poncaabsensi.ui.izin.IzinScreen
import id.amr.poncaabsensi.ui.profil.ProfilScreen
import id.amr.poncaabsensi.ui.riwayat.RiwayatScreen
import id.amr.poncaabsensi.ui.scanner.KaryawanSelectionScreen
import id.amr.poncaabsensi.ui.status.StatusAbsensiScreen
import id.amr.poncaabsensi.ui.pos.PosWebViewScreen
import id.amr.poncaabsensi.ui.courier.CourierRouteScreen

object NavRoutes {
    const val SPLASH = "splash"
    const val INITIAL_LOGIN = "initial_login"
    const val LOGIN = "login"
    const val SET_PIN = "set_pin"
    const val FACE_REGISTER = "register_face"
    const val DASHBOARD = "dashboard"
    const val CAMERA = "camera"
    const val IZIN = "izin"
    const val RIWAYAT = "riwayat"
    const val PROFIL = "profil"
    const val ADMIN_REPORT = "admin_report"
    const val ADMIN_GEOFENCING = "admin_geofencing"
    const val SCANNER_KARYAWAN = "scanner_karyawan"
    const val POS_WEB = "pos_web"
    const val COURIER_ROUTE = "courier_route"
}

fun NavHostController.navigateBottomTab(route: String) {
    this.navigate(route) {
        popUpTo(NavRoutes.DASHBOARD) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun AppNavGraph(
    navController: NavHostController,
    securityManager: SecurityManager,
    sharedDashboardViewModel: DashboardViewModel,
    loginDestination: String
) {
    val context = LocalContext.current

    NavHost(
        navController = navController,
        startDestination = NavRoutes.SPLASH,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None }
    ) {
        composable(NavRoutes.SPLASH) {
            SplashScreen(
                onSplashFinished = {
                    val currentRoute = navController.currentBackStackEntry?.destination?.route
                    if (currentRoute == NavRoutes.SPLASH) {
                        navController.navigate(loginDestination) {
                            popUpTo(NavRoutes.SPLASH) { inclusive = true }
                        }
                    }
                }
            )
        }
        composable(NavRoutes.INITIAL_LOGIN) {
            InitialLoginScreen(
                onLoginSuccess = {
                    navController.navigate("set_pin?requireFace=false") {
                        popUpTo(NavRoutes.INITIAL_LOGIN) { inclusive = true }
                    }
                },
                onNavigateToFaceRegistration = { authData ->
                    navController.navigate("set_pin?requireFace=true&authData=${android.net.Uri.encode(authData)}") {
                        popUpTo(NavRoutes.INITIAL_LOGIN) { inclusive = true }
                    }
                }
            )
        }
        composable("face_registration/{authData}") { backStackEntry ->
            val authDataEncoded = backStackEntry.arguments?.getString("authData") ?: ""
            val authData = android.net.Uri.decode(authDataEncoded)
            val parts = authData.split("|")
            val token = if (parts.isNotEmpty()) parts[0] else ""
            val role = if (parts.size > 1) parts[1] else "KARYAWAN"
            val viewModel: AuthViewModel = viewModel()

            FaceRegistrationScreen(
                onRegistrationSuccess = {
                    securityManager.saveToken(token)
                    securityManager.saveRole(role)
                    val dest = if (role == "ADMIN") NavRoutes.ADMIN_REPORT else NavRoutes.DASHBOARD
                    navController.navigate(dest) {
                        popUpTo("face_registration/{authData}") { inclusive = true }
                    }
                },
                onCancel = { navController.popBackStack() },
                viewModel = viewModel,
                token = token
            )
        }
        composable(
            "set_pin?requireFace={requireFace}&authData={authData}",
            arguments = listOf(
                navArgument("requireFace") { type = NavType.BoolType; defaultValue = false },
                navArgument("authData") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            val requireFace = backStackEntry.arguments?.getBoolean("requireFace") ?: false
            val authData = backStackEntry.arguments?.getString("authData") ?: ""
            SetPinScreen(
                onPinSet = { pin ->
                    securityManager.savePin(pin)
                    if (requireFace) {
                        navController.navigate("face_registration/${android.net.Uri.encode(authData)}") {
                            popUpTo("set_pin?requireFace={requireFace}&authData={authData}") { inclusive = true }
                        }
                    } else {
                        val role = securityManager.getRole()
                        val dest = if (role == "ADMIN") NavRoutes.ADMIN_REPORT else NavRoutes.DASHBOARD
                        navController.navigate(dest) {
                            popUpTo("set_pin?requireFace={requireFace}&authData={authData}") { inclusive = true }
                        }
                    }
                }
            )
        }
        composable(NavRoutes.LOGIN) {
            LoginScreen(
                onNavigateToDashboard = {
                    val role = securityManager.getRole()
                    val dest = if (role == "ADMIN") NavRoutes.ADMIN_REPORT else NavRoutes.DASHBOARD
                    navController.navigate(dest) {
                        popUpTo(NavRoutes.LOGIN) { inclusive = true }
                    }
                },
                onNavigateToInitialLogin = {
                    securityManager.clearAll()
                    sharedDashboardViewModel.clearState()
                    navController.navigate(NavRoutes.INITIAL_LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        composable(
            "employee_selection/{action}?isCheckOut={isCheckOut}",
            arguments = listOf(
                navArgument("action") { type = NavType.StringType; defaultValue = "camera" },
                navArgument("isCheckOut") { type = NavType.BoolType; defaultValue = false }
            )
        ) { backStackEntry ->
            val action = backStackEntry.arguments?.getString("action") ?: "camera"
            val isCheckOutParam = backStackEntry.arguments?.getBoolean("isCheckOut") ?: false
            KaryawanSelectionScreen(
                action = action,
                isCheckOutParam = isCheckOutParam,
                onEmployeeSelected = { targetUserId, isCheckOut, targetUserName, hasFotoReferensi ->
                    when (action) {
                        "camera" -> {
                            if (!hasFotoReferensi) {
                                navController.navigate("face_registration_target?targetUserId=$targetUserId&targetUserName=${android.net.Uri.encode(targetUserName)}")
                            } else {
                                navController.navigate("camera?isCheckOut=$isCheckOut&targetUserId=$targetUserId")
                            }
                        }
                        "izin" -> navController.navigate("izin?targetUserId=$targetUserId&targetUserName=${android.net.Uri.encode(targetUserName)}")
                        "riwayat" -> navController.navigate("riwayat?targetUserId=$targetUserId&targetUserName=${android.net.Uri.encode(targetUserName)}")
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            "face_registration_target?targetUserId={targetUserId}&targetUserName={targetUserName}",
            arguments = listOf(
                navArgument("targetUserId") { type = NavType.StringType; defaultValue = "-1" },
                navArgument("targetUserName") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            val targetUserIdStr = backStackEntry.arguments?.getString("targetUserId") ?: "-1"
            val targetUserId = if (targetUserIdStr == "-1") null else targetUserIdStr.toIntOrNull()
            val token = securityManager.getToken() ?: ""
            val viewModel: AuthViewModel = viewModel()

            FaceRegistrationScreen(
                onRegistrationSuccess = {
                    navController.navigate("camera?isCheckOut=false&targetUserId=$targetUserId") {
                        popUpTo("face_registration_target?targetUserId={targetUserId}&targetUserName={targetUserName}") { inclusive = true }
                    }
                },
                onCancel = { navController.popBackStack() },
                viewModel = viewModel,
                token = token,
                targetUserId = targetUserId
            )
        }
        composable(NavRoutes.DASHBOARD) {
            DashboardScreen(
                viewModel = sharedDashboardViewModel,
                onNavigateToAdmin = { navController.navigateBottomTab(NavRoutes.ADMIN_REPORT) },
                onNavigateToRiwayat = {
                    if (securityManager.getRole() == "SCANNER") navController.navigate("employee_selection/riwayat")
                    else navController.navigateBottomTab("riwayat?targetUserId=-1")
                },
                onNavigateToProfil = { navController.navigateBottomTab(NavRoutes.PROFIL) },
                onNavigateToCamera = { isCheckOut ->
                    if (securityManager.getRole() == "SCANNER") {
                        navController.navigate("employee_selection/camera?isCheckOut=$isCheckOut")
                    } else {
                        val now = java.time.LocalDateTime.now()
                        val shiftDate = if (now.hour < 5) now.minusDays(1) else now
                        val todayStr = shiftDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                        if (securityManager.getLastCompletedAttendanceDate() == todayStr) {
                            Toast.makeText(context, "Anda sudah absen masuk dan keluar hari ini.", Toast.LENGTH_LONG).show()
                        } else {
                            navController.navigate("camera?isCheckOut=$isCheckOut&targetUserId=-1")
                        }
                    }
                },
                onNavigateToLocation = {
                    if (securityManager.getRole() == "SCANNER") navController.navigate("employee_selection/izin")
                    else navController.navigateBottomTab("izin?targetUserId=-1")
                },
                onNavigateToFaceRegistration = { authData -> navController.navigate("face_registration/${android.net.Uri.encode(authData)}") },
                onNavigateToPosWeb = { url -> navController.navigate("pos_web?ssoUrl=${android.net.Uri.encode(url)}") },
                onNavigateToCourierRoute = { navController.navigate(NavRoutes.COURIER_ROUTE) }
            )
        }
        composable(NavRoutes.COURIER_ROUTE) {
            CourierRouteScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(
            "pos_web?ssoUrl={ssoUrl}",
            arguments = listOf(
                navArgument("ssoUrl") { type = NavType.StringType; defaultValue = "https://pos.poncafood.com/login" }
            )
        ) { backStackEntry ->
            val ssoUrlEncoded = backStackEntry.arguments?.getString("ssoUrl") ?: ""
            val ssoUrl = android.net.Uri.decode(ssoUrlEncoded)
            PosWebViewScreen(
                ssoUrl = ssoUrl,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            "riwayat?targetUserId={targetUserId}&targetUserName={targetUserName}",
            arguments = listOf(
                navArgument("targetUserId") { type = NavType.StringType; defaultValue = "-1" },
                navArgument("targetUserName") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            val targetUserIdStr = backStackEntry.arguments?.getString("targetUserId") ?: "-1"
            val targetUserId = if (targetUserIdStr == "-1") null else targetUserIdStr.toIntOrNull()
            val targetUserName = backStackEntry.arguments?.getString("targetUserName")
            RiwayatScreen(
                viewModel = sharedDashboardViewModel,
                targetUserId = targetUserId,
                targetUserName = targetUserName,
                onNavigateToDashboard = { navController.navigateBottomTab(NavRoutes.DASHBOARD) },
                onNavigateToProfil = { navController.navigateBottomTab(NavRoutes.PROFIL) },
                onNavigateToCamera = { isCheckOut ->
                    if (securityManager.getRole() == "SCANNER") {
                        navController.navigate("employee_selection/camera?isCheckOut=$isCheckOut")
                    } else {
                        val now = java.time.LocalDateTime.now()
                        val shiftDate = if (now.hour < 5) now.minusDays(1) else now
                        val todayStr = shiftDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                        if (securityManager.getLastCompletedAttendanceDate() == todayStr) {
                            Toast.makeText(context, "Anda sudah absen masuk dan keluar hari ini.", Toast.LENGTH_LONG).show()
                        } else {
                            navController.navigate("camera?isCheckOut=$isCheckOut&targetUserId=-1")
                        }
                    }
                },
                onNavigateToLocation = {
                    if (securityManager.getRole() == "SCANNER") navController.navigate("employee_selection/izin")
                    else navController.navigateBottomTab("izin?targetUserId=-1")
                },
                onNavigateToAdmin = { navController.navigateBottomTab(NavRoutes.ADMIN_REPORT) }
            )
        }
        composable(NavRoutes.PROFIL) {
            ProfilScreen(
                viewModel = sharedDashboardViewModel,
                onNavigateToDashboard = { navController.navigateBottomTab(NavRoutes.DASHBOARD) },
                onNavigateToRiwayat = {
                    if (securityManager.getRole() == "SCANNER") navController.navigate("employee_selection/riwayat")
                    else navController.navigateBottomTab("riwayat?targetUserId=-1")
                },
                onNavigateToCamera = { isCheckOut ->
                    if (securityManager.getRole() == "SCANNER") {
                        navController.navigate("employee_selection/camera?isCheckOut=$isCheckOut")
                    } else {
                        val now = java.time.LocalDateTime.now()
                        val shiftDate = if (now.hour < 5) now.minusDays(1) else now
                        val todayStr = shiftDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                        if (securityManager.getLastCompletedAttendanceDate() == todayStr) {
                            Toast.makeText(context, "Anda sudah absen masuk dan keluar hari ini.", Toast.LENGTH_LONG).show()
                        } else {
                            navController.navigate("camera?isCheckOut=$isCheckOut&targetUserId=-1")
                        }
                    }
                },
                onNavigateToLocation = {
                    if (securityManager.getRole() == "SCANNER") navController.navigate("employee_selection/izin")
                    else navController.navigateBottomTab("izin?targetUserId=-1")
                },
                onNavigateToAdmin = { navController.navigateBottomTab(NavRoutes.ADMIN_REPORT) },
                onNavigateToSetPin = { navController.navigate("set_pin?requireFace=false") },
                onNavigateToFaceRegistration = { authData -> navController.navigate("face_registration/${android.net.Uri.encode(authData)}") },
                onLogout = {
                    securityManager.clearAll()
                    sharedDashboardViewModel.clearState()
                    navController.navigate(NavRoutes.INITIAL_LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        composable(
            "camera?isCheckOut={isCheckOut}&targetUserId={targetUserId}",
            arguments = listOf(
                navArgument("isCheckOut") { type = NavType.BoolType; defaultValue = false },
                navArgument("targetUserId") { type = NavType.StringType; defaultValue = "-1" }
            )
        ) { backStackEntry ->
            val isCheckOut = backStackEntry.arguments?.getBoolean("isCheckOut") ?: false
            val targetUserIdStr = backStackEntry.arguments?.getString("targetUserId") ?: "-1"
            val targetUserId = if (targetUserIdStr == "-1") null else targetUserIdStr.toIntOrNull()

            CameraScreen(
                isCheckOut = isCheckOut,
                targetUserId = targetUserId,
                onPhotoTaken = {
                    navController.navigate("status_absensi") {
                        popUpTo("camera?isCheckOut={isCheckOut}&targetUserId={targetUserId}") { inclusive = true }
                    }
                },
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("status_absensi") {
            StatusAbsensiScreen(
                onNavigateBack = {
                    val role = securityManager.getRole()
                    val homeRoute = if (role == "ADMIN") NavRoutes.ADMIN_REPORT else NavRoutes.DASHBOARD
                    val popped = navController.popBackStack(homeRoute, inclusive = false)
                    if (!popped) {
                        navController.navigate(homeRoute) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }
        composable(NavRoutes.ADMIN_REPORT) {
            AdminReportScreen(
                onNavigateToGeofencing = { navController.navigate("admin_geofence") },
                onNavigateToDashboard = { navController.navigateBottomTab(NavRoutes.DASHBOARD) },
                onNavigateToRiwayat = {
                    if (securityManager.getRole() == "SCANNER") navController.navigate("employee_selection/riwayat")
                    else navController.navigateBottomTab("riwayat?targetUserId=-1")
                },
                onNavigateToProfil = { navController.navigateBottomTab(NavRoutes.PROFIL) },
                onNavigateToCamera = { isCheckOut ->
                    if (securityManager.getRole() == "SCANNER") {
                        navController.navigate("employee_selection/camera?isCheckOut=$isCheckOut")
                    } else {
                        val now = java.time.LocalDateTime.now()
                        val shiftDate = if (now.hour < 5) now.minusDays(1) else now
                        val todayStr = shiftDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                        if (securityManager.getLastCompletedAttendanceDate() == todayStr) {
                            Toast.makeText(context, "Anda sudah absen masuk dan keluar hari ini.", Toast.LENGTH_LONG).show()
                        } else {
                            navController.navigate("camera?isCheckOut=$isCheckOut&targetUserId=-1")
                        }
                    }
                },
                onNavigateToLocation = {
                    if (securityManager.getRole() == "SCANNER") navController.navigate("employee_selection/izin")
                    else navController.navigateBottomTab("izin?targetUserId=-1")
                }
            )
        }
        composable("admin_geofence") {
            AdminGeofencingScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            "izin?targetUserId={targetUserId}&targetUserName={targetUserName}",
            arguments = listOf(
                navArgument("targetUserId") { type = NavType.StringType; defaultValue = "-1" },
                navArgument("targetUserName") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            val targetUserIdStr = backStackEntry.arguments?.getString("targetUserId") ?: "-1"
            val targetUserId = if (targetUserIdStr == "-1") null else targetUserIdStr.toIntOrNull()
            val targetUserName = backStackEntry.arguments?.getString("targetUserName")
            IzinScreen(
                dashboardViewModel = sharedDashboardViewModel,
                targetUserId = targetUserId,
                targetUserName = targetUserName,
                onNavigateToDashboard = { navController.navigateBottomTab(NavRoutes.DASHBOARD) },
                onNavigateToRiwayat = {
                    if (securityManager.getRole() == "SCANNER") navController.navigate("employee_selection/riwayat")
                    else navController.navigateBottomTab("riwayat?targetUserId=-1")
                },
                onNavigateToCamera = { isCheckOut ->
                    if (securityManager.getRole() == "SCANNER") {
                        navController.navigate("employee_selection/camera")
                    } else {
                        val now = java.time.LocalDateTime.now()
                        val shiftDate = if (now.hour < 5) now.minusDays(1) else now
                        val todayStr = shiftDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                        if (securityManager.getLastCompletedAttendanceDate() == todayStr) {
                            Toast.makeText(context, "Anda sudah absen masuk dan keluar hari ini.", Toast.LENGTH_LONG).show()
                        } else {
                            navController.navigate("camera?isCheckOut=$isCheckOut&targetUserId=-1")
                        }
                    }
                },
                onNavigateToProfil = { navController.navigateBottomTab(NavRoutes.PROFIL) },
                onNavigateToAdmin = { navController.navigateBottomTab(NavRoutes.ADMIN_REPORT) }
            )
        }
    }
}
