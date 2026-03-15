package com.example.myapplication

import android.os.Bundle
import android.content.Intent
import android.graphics.Color as AndroidColor
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.myapplication.ui.components.AppBottomNavBar
import com.example.myapplication.ui.components.GlobalNewOrderPopup
import com.example.myapplication.ui.navigation.AppNavGraph
import com.example.myapplication.ui.navigation.LocalNavController
import com.example.myapplication.ui.navigation.bottomNavItems
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.utils.AuthManager
import com.example.myapplication.utils.NotificationHelper
import com.example.myapplication.utils.AudioManager

class MainActivity : ComponentActivity() {

    private var pendingNavigationRoute by mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra("navigate_to")?.let {
            pendingNavigationRoute = it
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        NotificationHelper.createNotificationChannel(this)

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 100)
        }

        pendingNavigationRoute = intent?.getStringExtra("navigate_to")

        AuthManager.init(this)

        // 开启真正的边缘到边缘沉浸式
        enableEdgeToEdge()

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightNavigationBars = true
        }
        window.navigationBarColor = AndroidColor.TRANSPARENT
        // 👈 状态栏完全透明，让页面的渐变色和图片自己透上来！
        window.statusBarColor = AndroidColor.TRANSPARENT

        setContent {
            MyApplicationTheme {
                MaterialTheme(
                    colorScheme = lightColorScheme(
                        background = Color.White, surface = Color.White, onSurface = Color.Black
                    )
                ) {
                    val navController = rememberNavController()

                    LaunchedEffect(pendingNavigationRoute) {
                        pendingNavigationRoute?.let { route ->
                            navController.navigate(route) {
                                popUpTo("home") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                            if (route == "orders") {
                                com.example.myapplication.utils.OrderEventBus.triggerRefresh()
                            }
                            pendingNavigationRoute = null
                        }
                    }

                    LaunchedEffect(Unit) {
                        while (true) {
                            if (AuthManager.isLoggedIn()) {
                                try {
                                    val rawParams = mutableMapOf<String, String>()
                                    val signedParams = com.example.myapplication.network.SignUtils.signParams(rawParams, "60601")
                                    val response = com.example.myapplication.network.ApiClient.api.checkToken(signedParams)

                                    if (response.code != 200) {
                                        AuthManager.logout()
                                        navController.navigate("login") {
                                            popUpTo(navController.graph.id) { inclusive = true }
                                        }
                                    }
                                } catch (e: Exception) { e.printStackTrace() }
                            }
                            kotlinx.coroutines.delay(60_000)
                        }
                    }

                    CompositionLocalProvider(LocalNavController provides navController) {
                        val currentBackStackEntry by navController.currentBackStackEntryAsState()
                        val currentDestination = currentBackStackEntry?.destination
                        val currentRoute = currentDestination?.route

                        val startRoute = remember { if (AuthManager.isLoggedIn()) "home" else "login" }
                        val showBottomBar = currentDestination?.route in bottomNavItems.map { it.route }

                        val view = LocalView.current
                        val window = this@MainActivity.window

                        SideEffect {
                            val insetsController = WindowCompat.getInsetsController(window, view)

                            // 切换页面停掉声音
                            if (currentRoute != "home" && currentRoute != "orders" && currentRoute != "login") {
                                AudioManager.stopAll()
                            }

                            // 👈 这里只改状态栏字体颜色（白字/黑字），绝不改背景色，彻底告别闪烁！
                            if (currentRoute == "distribute" || currentRoute == "profile") {
                                insetsController.isAppearanceLightStatusBars = false // 顶部显示白色时间/电池
                            } else {
                                insetsController.isAppearanceLightStatusBars = true  // 顶部显示黑色时间/电池
                            }
                        }

                        Box(modifier = Modifier.fillMaxSize()) {
                            Scaffold(
                                containerColor = Color.White,
                                bottomBar = {
                                    AnimatedVisibility(
                                        visible = showBottomBar,
                                        enter = slideInVertically { it },
                                        exit = slideOutVertically { it }
                                    ) {
                                        AppBottomNavBar(
                                            items = bottomNavItems,
                                            selectedIndex = bottomNavItems.indexOfFirst {
                                                it.route == currentDestination?.route
                                            }.takeIf { it >= 0 } ?: 0,
                                            onItemSelected = { index ->
                                                val targetRoute = bottomNavItems[index].route
                                                if (currentDestination?.route != targetRoute) {
                                                    navController.navigate(targetRoute) {
                                                        popUpTo("home") { saveState = true }
                                                        launchSingleTop = true
                                                        restoreState = true
                                                    }
                                                }
                                            }
                                        )
                                    }
                                },
                                // ！！！核心修改 1：取消 Scaffold 默认的顶部占位 ！！！
                                contentWindowInsets = WindowInsets(0, 0, 0, 0)
                            ) { paddingValues ->
                                AppNavGraph(
                                    navController = navController,
                                    // ！！！核心修改 2：只保留底部导航栏的高度 padding，顶部完全释放 ！！！
                                    modifier = Modifier.padding(bottom = paddingValues.calculateBottomPadding()),
                                    startDestination = startRoute
                                )
                            }

                            if (currentDestination?.route != "login" && AuthManager.isLoggedIn()) {
                                GlobalNewOrderPopup()
                            }
                        }
                    }
                }
            }
        }
    }
}