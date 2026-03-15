package com.example.myapplication.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.myapplication.ui.home.HomeScreen
import com.example.myapplication.ui.orders.OrdersScreen
import com.example.myapplication.ui.distribute.DistributeScreen
import com.example.myapplication.ui.login.RegisterScreen
import com.example.myapplication.ui.profile.ProfileScreen
import com.example.myapplication.ui.receive.ReceiveManagementScreen
import com.example.myapplication.ui.profile.TutorialScreen
import com.example.myapplication.ui.login.LoginScreen
import com.example.myapplication.ui.record.TransactionRecordScreen
import com.example.myapplication.ui.record.CommissionRecordScreen
import com.example.myapplication.ui.notice.NoticeScreen

// 定义一个安全区包裹器，专门用来把不需要沉浸式的页面推下状态栏
@Composable
fun SafeArea(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        content()
    }
}

@Composable
fun AppNavGraph(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    startDestination: String
) {
    val bottomRoutes = remember { bottomNavItems.map { it.route } }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,

        // 动画配置：底部菜单淡入淡出，二级页面丝滑推拉
        enterTransition = {
            if (initialState.destination.route in bottomRoutes && targetState.destination.route in bottomRoutes) fadeIn(tween(300))
            else slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(300, easing = FastOutSlowInEasing))
        },
        exitTransition = {
            if (initialState.destination.route in bottomRoutes && targetState.destination.route in bottomRoutes) fadeOut(tween(300))
            else slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(300, easing = FastOutSlowInEasing), targetOffset = { it / 8 })
        },
        popEnterTransition = {
            slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(300, easing = FastOutSlowInEasing), initialOffset = { it / 8 })
        },
        popExitTransition = {
            slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(300, easing = FastOutSlowInEasing))
        }
    ) {
        // ⚠️ 注意看下面：普通的页面套上了 SafeArea，它们就不会顶到电量上面了。
        composable("login") { SafeArea { LoginScreen(navController) } }
        composable("register") { SafeArea { RegisterScreen(navController) } }

        composable(bottomNavItems[0].route) { SafeArea { HomeScreen() } }
        composable(bottomNavItems[1].route) { SafeArea { OrdersScreen() } }

        // ✨✨✨ 终极核心：分销 和 我的 页面，不套安全区！让它们完全铺满全屏！ ✨✨✨
        composable(bottomNavItems[2].route) { DistributeScreen() }
        composable(bottomNavItems[3].route) { ProfileScreen() }



        composable(route = "notice_list") { SafeArea { NoticeScreen(navController) } }
        composable("receive_management") { SafeArea { ReceiveManagementScreen() } }
        composable("tutorial_screen") { SafeArea { TutorialScreen() } }
        composable("transaction_record") { SafeArea { TransactionRecordScreen() } }
        composable("commission_record") { SafeArea { CommissionRecordScreen() } }
    }
}