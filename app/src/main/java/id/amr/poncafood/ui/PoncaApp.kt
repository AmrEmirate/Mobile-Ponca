package id.amr.poncafood.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavHostController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import id.amr.poncafood.ui.auth.LoginScreen
import id.amr.poncafood.ui.auth.InitialLoginScreen
import id.amr.poncafood.ui.auth.SetPinScreen
import id.amr.poncafood.ui.auth.FaceRegistrationScreen
import id.amr.poncafood.ui.auth.SplashScreen
import id.amr.poncafood.ui.dashboard.DashboardScreen
import id.amr.poncafood.ui.admin.AdminReportScreen
import id.amr.poncafood.ui.admin.AdminGeofencingScreen
import id.amr.poncafood.ui.izin.IzinScreen
import id.amr.poncafood.ui.riwayat.RiwayatScreen
import id.amr.poncafood.ui.profil.ProfilScreen
import id.amr.poncafood.ui.status.StatusAbsensiScreen
import id.amr.poncafood.ui.camera.CameraScreen
import id.amr.poncafood.data.local.SecurityManager
import androidx.compose.ui.platform.LocalContext
import id.amr.poncafood.ui.scanner.KaryawanSelectionScreen
import id.amr.poncafood.ui.dashboard.DashboardViewModel
import androidx.lifecycle.viewmodel.compose.viewModel

fun NavHostController.navigateBottomTab(route: String) {
    this.navigate(route) {
        popUpTo("dashboard") {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun PoncaApp() {
    val context = LocalContext.current
    val securityManager = SecurityManager(context)
    val loginDestination = if (securityManager.hasPin() && securityManager.getToken() != null) "login" else "initial_login"
    val navController = rememberNavController()
    // Shared ViewModel: di-scope ke Activity supaya data tidak di-fetch ulang saat pindah halaman
    val sharedDashboardViewModel: DashboardViewModel = viewModel()

    NavHost(
        navController = navController, 
        startDestination = "splash",
        enterTransition = { androidx.compose.animation.EnterTransition.None },
        exitTransition = { androidx.compose.animation.ExitTransition.None }
    ) {
        composable("splash") {
            SplashScreen(
                onSplashFinished = {
                    val currentRoute = navController.currentBackStackEntry?.destination?.route
                    if (currentRoute == "splash") {
                        navController.navigate(loginDestination) {
                            popUpTo("splash") { inclusive = true }
                        }
                    }
                }
            )
        }
        composable("initial_login") {
            InitialLoginScreen(
                onLoginSuccess = {
                    navController.navigate("set_pin?requireFace=false") {
                        popUpTo("initial_login") { inclusive = true }
                    }
                },
                onNavigateToFaceRegistration = { authData ->
                    navController.navigate("set_pin?requireFace=true&authData=${android.net.Uri.encode(authData)}") {
                        popUpTo("initial_login") { inclusive = true }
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
            val viewModel: id.amr.poncafood.ui.auth.AuthViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
            
            FaceRegistrationScreen(
                onRegistrationSuccess = {
                    securityManager.saveToken(token)
                    securityManager.saveRole(role)
                    val dest = if (role == "ADMIN") "admin_report" else "dashboard"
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
                        val dest = if (role == "ADMIN") "admin_report" else "dashboard"
                        navController.navigate(dest) {
                            popUpTo("set_pin?requireFace={requireFace}&authData={authData}") { inclusive = true }
                        }
                    }
                }
            )
        }
        composable("login") {
            LoginScreen(
                onNavigateToDashboard = {
                    val role = securityManager.getRole()
                    val dest = if (role == "ADMIN") "admin_report" else "dashboard"
                    navController.navigate(dest) {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onNavigateToInitialLogin = {
                    securityManager.clearAll()
                    sharedDashboardViewModel.clearState()
                    navController.navigate("initial_login") {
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
            val viewModel: id.amr.poncafood.ui.auth.AuthViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
            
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
        composable("dashboard") {
            DashboardScreen(
                viewModel = sharedDashboardViewModel,
                onNavigateToAdmin = { navController.navigateBottomTab("admin_report") },
                onNavigateToRiwayat = { 
                    if (securityManager.getRole() == "SCANNER") navController.navigate("employee_selection/riwayat") 
                    else navController.navigateBottomTab("riwayat?targetUserId=-1") 
                },
                onNavigateToProfil = { navController.navigateBottomTab("profil") },
                onNavigateToCamera = { isCheckOut -> 
                    if (securityManager.getRole() == "SCANNER") {
                        navController.navigate("employee_selection/camera?isCheckOut=$isCheckOut")
                    } else {
                        val now = java.time.LocalDateTime.now()
                        val shiftDate = if (now.hour < 5) now.minusDays(1) else now
                        val todayStr = shiftDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                        if (securityManager.getLastCompletedAttendanceDate() == todayStr) {
                            android.widget.Toast.makeText(context, "Anda sudah absen masuk dan keluar hari ini.", android.widget.Toast.LENGTH_LONG).show()
                        } else {
                            navController.navigate("camera?isCheckOut=$isCheckOut&targetUserId=-1") 
                        }
                    }
                },
                onNavigateToLocation = { 
                    if (securityManager.getRole() == "SCANNER") navController.navigate("employee_selection/izin")
                    else navController.navigateBottomTab("izin?targetUserId=-1") 
                },
                onNavigateToFaceRegistration = { authData -> navController.navigate("face_registration/${android.net.Uri.encode(authData)}") }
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
                onNavigateToDashboard = { navController.navigateBottomTab("dashboard") },
                onNavigateToProfil = { navController.navigateBottomTab("profil") },
                onNavigateToCamera = { isCheckOut ->
                    if (securityManager.getRole() == "SCANNER") {
                        navController.navigate("employee_selection/camera?isCheckOut=$isCheckOut")
                    } else {
                        val now = java.time.LocalDateTime.now()
                        val shiftDate = if (now.hour < 5) now.minusDays(1) else now
                        val todayStr = shiftDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                        if (securityManager.getLastCompletedAttendanceDate() == todayStr) {
                            android.widget.Toast.makeText(context, "Anda sudah absen masuk dan keluar hari ini.", android.widget.Toast.LENGTH_LONG).show()
                        } else {
                            navController.navigate("camera?isCheckOut=$isCheckOut&targetUserId=-1") 
                        }
                    }
                },
                onNavigateToLocation = { 
                    if (securityManager.getRole() == "SCANNER") navController.navigate("employee_selection/izin")
                    else navController.navigateBottomTab("izin?targetUserId=-1") 
                },
                onNavigateToAdmin = { navController.navigateBottomTab("admin_report") }
            )
        }
        composable("profil") {
            ProfilScreen(
                viewModel = sharedDashboardViewModel,
                onNavigateToDashboard = { navController.navigateBottomTab("dashboard") },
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
                            android.widget.Toast.makeText(context, "Anda sudah absen masuk dan keluar hari ini.", android.widget.Toast.LENGTH_LONG).show()
                        } else {
                            navController.navigate("camera?isCheckOut=$isCheckOut&targetUserId=-1") 
                        }
                    }
                },
                onNavigateToLocation = { 
                    if (securityManager.getRole() == "SCANNER") navController.navigate("employee_selection/izin")
                    else navController.navigateBottomTab("izin?targetUserId=-1") 
                },
                onNavigateToAdmin = { navController.navigateBottomTab("admin_report") },
                onNavigateToSetPin = { navController.navigate("set_pin?requireFace=false") },
                onNavigateToFaceRegistration = { authData -> navController.navigate("face_registration/${android.net.Uri.encode(authData)}") },
                onLogout = {
                    securityManager.clearAll()
                    sharedDashboardViewModel.clearState()
                    navController.navigate("initial_login") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        composable(
            "camera?isCheckOut={isCheckOut}&targetUserId={targetUserId}",
            arguments = listOf(
                navArgument("isCheckOut") {
                    type = NavType.BoolType
                    defaultValue = false
                },
                navArgument("targetUserId") {
                    type = NavType.StringType // Parse as String, convert to Int?
                    defaultValue = "-1"
                }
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
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
        composable("status_absensi") {
            StatusAbsensiScreen(
                onNavigateBack = {
                    val role = securityManager.getRole()
                    val homeRoute = if (role == "ADMIN") "admin_report" else "dashboard"
                    val popped = navController.popBackStack(homeRoute, inclusive = false)
                    if (!popped) {
                        navController.navigate(homeRoute) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }
        composable("admin_report") {
            AdminReportScreen(
                onNavigateToGeofencing = { navController.navigate("admin_geofence") },
                onNavigateToDashboard = { navController.navigateBottomTab("dashboard") },
                onNavigateToRiwayat = { 
                    if (securityManager.getRole() == "SCANNER") navController.navigate("employee_selection/riwayat")
                    else navController.navigateBottomTab("riwayat?targetUserId=-1") 
                },
                onNavigateToProfil = { navController.navigateBottomTab("profil") },
                onNavigateToCamera = { isCheckOut -> 
                    if (securityManager.getRole() == "SCANNER") {
                        navController.navigate("employee_selection/camera?isCheckOut=$isCheckOut")
                    } else {
                        val now = java.time.LocalDateTime.now()
                        val shiftDate = if (now.hour < 5) now.minusDays(1) else now
                        val todayStr = shiftDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                        if (securityManager.getLastCompletedAttendanceDate() == todayStr) {
                            android.widget.Toast.makeText(context, "Anda sudah absen masuk dan keluar hari ini.", android.widget.Toast.LENGTH_LONG).show()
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
                onNavigateToDashboard = { navController.navigateBottomTab("dashboard") },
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
                            android.widget.Toast.makeText(context, "Anda sudah absen masuk dan keluar hari ini.", android.widget.Toast.LENGTH_LONG).show()
                        } else {
                            navController.navigate("camera?isCheckOut=$isCheckOut&targetUserId=-1") 
                        }
                    }
                },
                onNavigateToProfil = { navController.navigateBottomTab("profil") },
                onNavigateToAdmin = { navController.navigateBottomTab("admin_report") }
            )
        }
    }
}
