package com.mailsphere.app.ui

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mailsphere.app.ads.AdManager
import com.mailsphere.app.data.AccountStore
import com.mailsphere.app.data.Bi

private data class Tab(val route: String, val icon: ImageVector, val label: Bi)

@Composable
fun MailSphereApp(themeMode: Int, onThemeMode: (Int) -> Unit) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route

    val tabs = listOf(
        Tab("inbox", Icons.Filled.Email, Bi("البريد", "Mail")),
        Tab("folders", Icons.Filled.Folder, Bi("المجلدات", "Folders")),
        Tab("vault", Icons.Filled.AttachFile, Bi("المرفقات", "Attachments")),
        Tab("settings", Icons.Filled.MoreHoriz, Bi("المزيد", "More"))
    )

    // Status/navigation bar icon colors: light icons over the dark gradient screens and in dark theme.
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val onGradient = route == "splash" || route == "welcome"
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val c = WindowCompat.getInsetsController(window, view)
        c.isAppearanceLightStatusBars = !dark && !onGradient
        c.isAppearanceLightNavigationBars = !dark && !onGradient
    }

    // Leaving a task screen = natural pause where an ad is allowed (limits are enforced in AdManager).
    val leaveTask = { nav.popBackStack(); AdManager.maybeShow() }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (tabs.any { it.route == route }) {
                NavigationBar {
                    tabs.forEach { t ->
                        NavigationBarItem(
                            selected = route == t.route,
                            onClick = {
                                nav.navigate(t.route) {
                                    popUpTo("inbox") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(t.icon, contentDescription = null) },
                            label = { Text(t.label.t()) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(nav, startDestination = "splash", modifier = Modifier.padding(padding)) {
            composable("splash") {
                val ctx = LocalContext.current
                SplashScreen {
                    // A saved account goes straight to the inbox; otherwise show the welcome / add-account screen.
                    val target = if (AccountStore.list(ctx).isNotEmpty()) "inbox" else "welcome"
                    nav.navigate(target) { popUpTo("splash") { inclusive = true } }
                }
            }
            composable("welcome") {
                WelcomeScreen(
                    canGoBack = nav.previousBackStackEntry != null,
                    onBack = { nav.popBackStack() },
                    onExplore = { nav.navigate("inbox") { popUpTo(nav.graph.id) { inclusive = true } } },
                    onAddAccount = { nav.navigate("addaccount") }
                )
            }
            composable("inbox") {
                InboxScreen(
                    onOpenSearch = { nav.navigate("search") },
                    onOpenMessage = { email, uid -> nav.navigate("message/" + Uri.encode(email) + "/" + uid) },
                    onCompose = { nav.navigate("compose") }
                )
            }
            composable(
                "message/{email}/{uid}?folder={folder}",
                arguments = listOf(
                    navArgument("email") { type = NavType.StringType },
                    navArgument("uid") { type = NavType.LongType },
                    navArgument("folder") { type = NavType.StringType; defaultValue = "INBOX" }
                )
            ) { entry2 ->
                MessageScreen(
                    email = entry2.arguments?.getString("email") ?: "",
                    uid = entry2.arguments?.getLong("uid") ?: 0L,
                    folder = entry2.arguments?.getString("folder") ?: "INBOX",
                    onBack = { nav.popBackStack() },
                    onCompose = { nav.navigate("compose") }
                )
            }
            composable("compose") {
                ComposeScreen(onBack = { nav.popBackStack() }, onSent = { nav.popBackStack() })
            }
            composable("guide") { GuideScreen(onBack = { nav.popBackStack() }) }
            composable("addaccount") {
                AddAccountScreen(
                    onBack = { nav.popBackStack() },
                    onDone = { nav.navigate("inbox") { popUpTo(nav.graph.id) { inclusive = true } } },
                    onOpenGuide = { nav.navigate("guide") }
                )
            }
            composable("folders") {
                FoldersScreen(
                    onOpenTree = { type, key -> nav.navigate("tree/" + type + "/" + Uri.encode(key)) },
                    onOpenMonth = { type, key, ym -> nav.navigate("msgs/" + type + "/" + Uri.encode(key) + "/" + ym) },
                    onOpenOrganize = { nav.navigate("organize") },
                    onOpenBox = { e, f -> nav.navigate("box/" + Uri.encode(e) + "/" + Uri.encode(f)) }
                )
            }
            composable(
                "box/{email}/{folder}",
                arguments = listOf(
                    navArgument("email") { type = NavType.StringType },
                    navArgument("folder") { type = NavType.StringType }
                )
            ) { entry2 ->
                MailboxScreen(
                    email = entry2.arguments?.getString("email") ?: "",
                    folder = entry2.arguments?.getString("folder") ?: "INBOX",
                    onBack = { nav.popBackStack() },
                    onOpenMessage = { e, u, f -> nav.navigate("message/" + Uri.encode(e) + "/" + u + "?folder=" + Uri.encode(f)) }
                )
            }
            composable(
                "tree/{type}/{key}",
                arguments = listOf(
                    navArgument("type") { type = NavType.StringType },
                    navArgument("key") { type = NavType.StringType }
                )
            ) { entry2 ->
                val t = entry2.arguments?.getString("type") ?: ""
                val k = entry2.arguments?.getString("key") ?: ""
                TreeScreen(
                    type = t, key = k,
                    onBack = { nav.popBackStack() },
                    onOpenTree = { t2, k2 -> nav.navigate("tree/" + t2 + "/" + Uri.encode(k2)) },
                    onOpenMonth = { ym -> nav.navigate("msgs/" + t + "/" + Uri.encode(k) + "/" + ym) }
                )
            }
            composable(
                "msgs/{type}/{key}/{ym}",
                arguments = listOf(
                    navArgument("type") { type = NavType.StringType },
                    navArgument("key") { type = NavType.StringType },
                    navArgument("ym") { type = NavType.StringType }
                )
            ) { entry2 ->
                MonthMessagesScreen(
                    type = entry2.arguments?.getString("type") ?: "",
                    key = entry2.arguments?.getString("key") ?: "",
                    ym = entry2.arguments?.getString("ym") ?: "",
                    onBack = { nav.popBackStack() },
                    onOpenMessage = { e, u -> nav.navigate("message/" + Uri.encode(e) + "/" + u) }
                )
            }
            composable("vault") { VaultScreen() }
            composable("search") {
                BackHandler(onBack = leaveTask)
                SearchScreen(
                    onBack = leaveTask,
                    onOpenMessage = { e, u -> nav.navigate("message/" + Uri.encode(e) + "/" + u) }
                )
            }
            composable("organize") {
                BackHandler(onBack = leaveTask)
                OrganizeScreen(
                    onBack = leaveTask,
                    onOpenFolders = {
                        nav.navigate("folders") {
                            popUpTo("inbox") { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
            composable("settings") {
                SettingsScreen(
                    themeMode = themeMode,
                    onThemeMode = onThemeMode,
                    onAddAccount = { nav.navigate("addaccount") },
                    onOpenSearch = { nav.navigate("search") },
                    onOpenOrganize = { nav.navigate("organize") },
                    onOpenImportant = { nav.navigate("important") },
                    onOpenSubscriptions = { nav.navigate("subscriptions") }
                )
            }
            composable("subscriptions") { SubscriptionsScreen(onBack = { nav.popBackStack() }) }
            composable("important") { ImportantSendersScreen(onBack = { nav.popBackStack() }) }
        }
    }
}
