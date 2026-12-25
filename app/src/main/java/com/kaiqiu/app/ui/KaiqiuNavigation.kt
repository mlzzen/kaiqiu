package com.kaiqiu.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kaiqiu.app.KaiqiuApp
import com.kaiqiu.app.data.ThemeMode
import com.kaiqiu.app.ui.screens.ArenaDetailScreen
import com.kaiqiu.app.ui.screens.EventDetailScreen
import com.kaiqiu.app.ui.screens.FollowingScreen
import com.kaiqiu.app.ui.screens.GameDetailScreen
import com.kaiqiu.app.ui.screens.HomeScreen
import com.kaiqiu.app.ui.screens.LoginScreen
import com.kaiqiu.app.ui.screens.MembersScreen
import com.kaiqiu.app.ui.screens.ProfileScreen
import com.kaiqiu.app.ui.screens.RankingScreen
import com.kaiqiu.app.ui.screens.SearchScreen
import com.kaiqiu.app.ui.screens.UserProfileScreen

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val BottomTabs = listOf(
    BottomTab("home", "首页", Icons.Filled.Home),
    BottomTab("search", "搜索", Icons.Filled.Search),
    BottomTab("ranking", "排行", Icons.Rounded.Leaderboard),
    BottomTab("profile", "我的", Icons.Filled.Person),
)

private val TabRoutes = BottomTabs.map { it.route }.toSet()

@Composable
fun KaiqiuRoot() {
    val context = LocalContext.current
    val container = (context.applicationContext as KaiqiuApp).container
    val themeMode by container.session.themeMode.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }

    KaiqiuTheme(darkTheme = darkTheme) {
        SystemBarsAppearance(darkTheme = darkTheme)
        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route
        val showBottomBar = currentRoute in TabRoutes

        CompositionLocalProvider(LocalKaiqiuSnackbarHostState provides snackbarHostState) {
            Scaffold(
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.navigationBarsPadding(),
                    )
                },
                bottomBar = {
                    if (showBottomBar) {
                        KaiqiuBottomBar(
                            currentRoute = currentRoute,
                            onSelect = { route -> navController.navigateToTab(route) },
                        )
                    }
                },
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = "home",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding()),
                ) {
                    composable("home") {
                        HomeScreen(
                            onOpenEvent = { eventId -> navController.navigate("event/$eventId") },
                            onOpenSearch = { navController.navigateToTab("search") },
                        )
                    }
                    composable("search") {
                        SearchScreen(
                            onOpenEvent = { eventId -> navController.navigate("event/$eventId") },
                            onOpenArena = { arenaId -> navController.navigate("arena/$arenaId") },
                            onOpenUser = { uid -> navController.navigate("user/$uid") },
                        )
                    }
                    composable("ranking") {
                        RankingScreen(
                            onOpenUser = { uid -> navController.navigate("user/$uid") },
                        )
                    }
                    composable("profile") {
                        ProfileScreen(
                            onOpenLogin = { navController.navigate("login") },
                            onOpenUser = { uid -> navController.navigate("user/$uid") },
                            onOpenFollowing = { navController.navigate("following") },
                            onOpenRanking = { navController.navigateToTab("ranking") },
                            onOpenSearch = { navController.navigateToTab("search") },
                            onOpenEvent = { eventId -> navController.navigate("event/$eventId") },
                        )
                    }
                    composable("login") {
                        LoginScreen(
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate("home")
                                }
                            },
                            onLoginSuccess = {
                                if (!navController.popBackStack()) {
                                    navController.navigate("home")
                                }
                            },
                        )
                    }
                    composable(
                        route = "event/{eventId}",
                        arguments = listOf(navArgument("eventId") { type = NavType.StringType }),
                    ) { entry ->
                        val eventId = entry.arguments?.getString("eventId").orEmpty()
                        EventDetailScreen(
                            eventId = eventId,
                            onBack = { navController.popBackStack() },
                            onOpenMembers = { itemId ->
                                if (container.session.account.value != null) {
                                    navController.navigate("event/$eventId/members/$itemId")
                                } else {
                                    navController.navigate("login")
                                }
                            },
                            onOpenUser = { uid -> navController.navigate("user/$uid") },
                            onOpenGame = { gameId -> navController.navigate("game/$gameId") },
                        )
                    }
                    composable(
                        route = "event/{eventId}/members/{itemId}",
                        arguments = listOf(
                            navArgument("eventId") { type = NavType.StringType },
                            navArgument("itemId") { type = NavType.StringType },
                        ),
                    ) { entry ->
                        MembersScreen(
                            eventId = entry.arguments?.getString("eventId").orEmpty(),
                            itemId = entry.arguments?.getString("itemId").orEmpty(),
                            onBack = { navController.popBackStack() },
                            onOpenUser = { uid -> navController.navigate("user/$uid") },
                            onLogin = { navController.navigate("login") },
                        )
                    }
                    composable(
                        route = "arena/{arenaId}",
                        arguments = listOf(navArgument("arenaId") { type = NavType.StringType }),
                    ) { entry ->
                        ArenaDetailScreen(
                            arenaId = entry.arguments?.getString("arenaId").orEmpty(),
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable(
                        route = "game/{gameId}",
                        arguments = listOf(navArgument("gameId") { type = NavType.StringType }),
                    ) { entry ->
                        GameDetailScreen(
                            gameId = entry.arguments?.getString("gameId").orEmpty(),
                            onBack = { navController.popBackStack() },
                            onOpenEvent = { eventId -> navController.navigate("event/$eventId") },
                            onOpenGame = { gameId -> navController.navigate("game/$gameId") },
                        )
                    }
                    composable(
                        route = "user/{uid}",
                        arguments = listOf(navArgument("uid") { type = NavType.StringType }),
                    ) { entry ->
                        UserProfileScreen(
                            uid = entry.arguments?.getString("uid").orEmpty(),
                            onBack = { navController.popBackStack() },
                            onOpenLogin = { navController.navigate("login") },
                            onOpenEvent = { eventId -> navController.navigate("event/$eventId") },
                            onOpenGame = { gameId -> navController.navigate("game/$gameId") },
                            onOpenUser = { uid -> navController.navigate("user/$uid") },
                        )
                    }
                    composable("following") {
                        FollowingScreen(
                            onBack = { navController.popBackStack() },
                            onOpenLogin = { navController.navigate("login") },
                            onOpenUser = { uid -> navController.navigate("user/$uid") },
                            onOpenEvent = { eventId -> navController.navigate("event/$eventId") },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KaiqiuBottomBar(
    currentRoute: String?,
    onSelect: (String) -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(52.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomTabs.forEach { tab ->
                val selected = currentRoute == tab.route
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            onClick = { onSelect(tab.route) },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(25.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) extra.brandSoft else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) extra.brand else extra.textMuted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                        color = if (selected) extra.brand else extra.textMuted,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
