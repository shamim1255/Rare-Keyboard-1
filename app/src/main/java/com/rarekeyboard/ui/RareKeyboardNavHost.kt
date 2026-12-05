package com.rarekeyboard.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.theme.RareKeyboardTheme
import com.rarekeyboard.ui.navigation.Routes
import com.rarekeyboard.ui.screens.AnnouncementsScreen
import com.rarekeyboard.ui.screens.ClipboardManagerScreen
import com.rarekeyboard.ui.screens.CustomThemeStudioScreen
import com.rarekeyboard.ui.screens.EmojiAndSymbolsScreen
import com.rarekeyboard.ui.screens.HomeDashboardScreen
import com.rarekeyboard.ui.screens.KeyboardSettingsScreen
import com.rarekeyboard.ui.screens.KeyboardSetupScreen
import com.rarekeyboard.ui.screens.LanguageSettingsScreen
import com.rarekeyboard.ui.screens.OnboardingScreen
import com.rarekeyboard.ui.screens.PaymentHistoryScreen
import com.rarekeyboard.ui.screens.PrivacySettingsScreen
import com.rarekeyboard.ui.screens.SplashScreen
import com.rarekeyboard.ui.screens.SubscriptionScreen
import com.rarekeyboard.ui.screens.TextShortcutsScreen
import com.rarekeyboard.ui.screens.ThemeDetailsScreen
import com.rarekeyboard.ui.screens.ThemeStoreScreen
import com.rarekeyboard.ui.screens.TranslationSettingsScreen
import com.rarekeyboard.ui.screens.UserProfileScreen

private data class TopNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RareKeyboardRoot(
    viewModel: RareKeyboardViewModel,
    initialDeepLinkRoute: String? = null
) {
    val context = LocalContext.current
    val config by viewModel.keyboardConfig.collectAsStateWithLifecycle()
    val onboardingCompleted by viewModel.onboardingCompleted.collectAsStateWithLifecycle()
    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.refreshImeStatus(context)
        viewModel.attemptAutoGoogleSignIn(context)
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    val navItems = remember {
        listOf(
            TopNavItem(Routes.HOME, "Home", Icons.Default.Home),
            TopNavItem(Routes.THEME_STORE, "Themes", Icons.Default.Storefront),
            TopNavItem(Routes.THEME_STUDIO, "Studio", Icons.Default.Palette),
            TopNavItem(Routes.KEYBOARD_SETTINGS, "Customize", Icons.Default.Tune),
            TopNavItem(Routes.USER_PROFILE, "Profile", Icons.Default.Person)
        )
    }

    val topLevelRoutes = remember { navItems.map { it.route }.toSet() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showChrome = currentRoute != Routes.SPLASH && currentRoute != Routes.ONBOARDING
    val showTopLevelNav = currentRoute in topLevelRoutes

    val screenTitle = when (currentRoute) {
        Routes.KEYBOARD_SETUP -> "Keyboard Setup"
        Routes.THEME_DETAILS -> "Theme Details"
        Routes.LANGUAGE_SETTINGS -> "Language Settings"
        Routes.TRANSLATION_SETTINGS -> "Translation Mode"
        Routes.CLIPBOARD_MANAGER -> "Clipboard Manager"
        Routes.EMOJI_SYMBOLS -> "Emoji & Symbols"
        Routes.TEXT_SHORTCUTS -> "Text Shortcuts"
        Routes.SUBSCRIPTION -> "Subscription"
        Routes.PAYMENT_HISTORY -> "Payment History"
        Routes.PRIVACY_SETTINGS -> "Privacy Settings"
        Routes.ANNOUNCEMENTS -> "Announcements"
        else -> null
    }

    RareKeyboardTheme(brightnessMode = config.brightnessMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (showChrome && !showTopLevelNav && screenTitle != null) {
                        TopAppBar(
                            title = { Text(screenTitle) },
                            navigationIcon = {
                                IconButton(
                                    onClick = { navController.navigateUp() },
                                    modifier = Modifier.testTag("top_bar_back_button")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back"
                                    )
                                }
                            }
                        )
                    }
                },
                bottomBar = {
                    if (showChrome && showTopLevelNav && !useRail) {
                        NavigationBar {
                            navItems.forEach { item ->
                                NavigationBarItem(
                                    selected = currentRoute == item.route,
                                    onClick = {
                                        navController.navigate(item.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label) },
                                    modifier = Modifier.testTag("nav_${item.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showChrome && showTopLevelNav && useRail) {
                        NavigationRail {
                            navItems.forEach { item ->
                                NavigationRailItem(
                                    selected = currentRoute == item.route,
                                    onClick = {
                                        navController.navigate(item.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label) }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = initialDeepLinkRoute?.takeIf { it.isNotBlank() } ?: Routes.SPLASH,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 720.dp)
                        ) {
                            composable(Routes.SPLASH) {
                                SplashScreen(
                                    onboardingCompleted = onboardingCompleted,
                                    imeStatus = imeStatus,
                                    onNavigateNext = { target ->
                                        navController.navigate(target) {
                                            popUpTo(Routes.SPLASH) { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable(Routes.ONBOARDING) {
                                OnboardingScreen(
                                    onFinished = {
                                        viewModel.completeOnboarding()
                                        navController.navigate(Routes.KEYBOARD_SETUP) {
                                            popUpTo(Routes.ONBOARDING) { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable(Routes.KEYBOARD_SETUP) {
                                KeyboardSetupScreen(
                                    viewModel = viewModel,
                                    imeStatus = imeStatus,
                                    onContinueToHome = {
                                        navController.navigate(Routes.HOME) {
                                            popUpTo(Routes.KEYBOARD_SETUP) { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable(Routes.HOME) {
                                HomeDashboardScreen(
                                    viewModel = viewModel,
                                    imeStatus = imeStatus,
                                    onNavigate = { route -> navController.navigate(route) }
                                )
                            }

                            composable(Routes.THEME_STORE) {
                                ThemeStoreScreen(
                                    viewModel = viewModel,
                                    onOpenThemeDetails = { id ->
                                        navController.navigate(Routes.themeDetails(id))
                                    },
                                    onOpenThemeStudio = {
                                        navController.navigate(Routes.THEME_STUDIO)
                                    }
                                )
                            }

                            composable(
                                route = Routes.THEME_DETAILS,
                                arguments = listOf(navArgument("themeId") { type = NavType.StringType })
                            ) { entry ->
                                val themeId = entry.arguments?.getString("themeId").orEmpty()
                                ThemeDetailsScreen(themeId = themeId, viewModel = viewModel)
                            }

                            composable(Routes.THEME_STUDIO) {
                                CustomThemeStudioScreen(viewModel = viewModel)
                            }

                            composable(Routes.LANGUAGE_SETTINGS) {
                                LanguageSettingsScreen(viewModel = viewModel)
                            }

                            composable(Routes.TRANSLATION_SETTINGS) {
                                TranslationSettingsScreen(viewModel = viewModel)
                            }

                            composable(Routes.CLIPBOARD_MANAGER) {
                                ClipboardManagerScreen(viewModel = viewModel)
                            }

                            composable(Routes.EMOJI_SYMBOLS) {
                                EmojiAndSymbolsScreen(viewModel = viewModel)
                            }

                            composable(Routes.TEXT_SHORTCUTS) {
                                TextShortcutsScreen(viewModel = viewModel)
                            }

                            composable(Routes.SUBSCRIPTION) {
                                SubscriptionScreen(
                                    viewModel = viewModel,
                                    onOpenPaymentHistory = { navController.navigate(Routes.PAYMENT_HISTORY) },
                                    onOpenProfile = { navController.navigate(Routes.USER_PROFILE) }
                                )
                            }

                            composable(Routes.PAYMENT_HISTORY) {
                                PaymentHistoryScreen(viewModel = viewModel)
                            }

                            composable(Routes.USER_PROFILE) {
                                UserProfileScreen(
                                    viewModel = viewModel,
                                    onOpenSubscription = { navController.navigate(Routes.SUBSCRIPTION) },
                                    onOpenPaymentHistory = { navController.navigate(Routes.PAYMENT_HISTORY) }
                                )
                            }

                            composable(Routes.PRIVACY_SETTINGS) {
                                PrivacySettingsScreen(viewModel = viewModel)
                            }

                            composable(Routes.KEYBOARD_SETTINGS) {
                                KeyboardSettingsScreen(viewModel = viewModel)
                            }

                            composable(Routes.ANNOUNCEMENTS) {
                                AnnouncementsScreen(viewModel = viewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}
