package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.preferences.AppSettingsManager
import com.example.ui.components.AdvancedIslamicNavigationBar
import com.example.ui.components.AppDrawer
import com.example.ui.navigation.Screen
import com.example.ui.screens.*
import com.example.ui.theme.QuranAppTheme
import com.example.ui.viewmodel.QuranViewModel
import com.example.ui.viewmodel.StudyViewModel
import com.example.ui.viewmodel.IslamicAgentViewModel
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.launch

private const val TAG = "AppCheckInit"

// App Check contract keys. These strings are defined by the Firebase SDK and
// the runtime harness, so do not rename them.
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        // 1. Ensure FirebaseApp is initialized
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            // 2. Debug: Read debug token from Intent extra
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // CRITICAL: MUST use commit() instead of apply() so the secret is written
                // synchronously before DebugAppCheckProviderFactory reads it.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            // 3. Release: reference the key through R directly. A getIdentifier() lookup by name is
            //    invisible to the R8 resource shrinker (isShrinkResources = true), which then deleted
            //    recaptcha_site_key from the release APK — App Check was never installed and every
            //    Gemini request failed with "App Check token is invalid".
            val resId = R.string.recaptcha_site_key
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        // Log explicitly to keep App Check attestation failures visible
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

data class BottomNavItem(
    val screen: Screen,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val label: String
)

class MainActivity : ComponentActivity() {

    private val quranViewModel: QuranViewModel by viewModels()
    private val studyViewModel: StudyViewModel by viewModels()
    private val agentViewModel: IslamicAgentViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        com.example.data.local.QuranOfflineDataLoader.init(this)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val settingsManager = remember { AppSettingsManager(context) }
            val settings by settingsManager.settings.collectAsState()

            QuranAppTheme(
                themeName = settings.selectedTheme,
                autoNightMode = settings.autoNightMode
            ) {
                QuranAppMain(
                    quranViewModel = quranViewModel,
                    studyViewModel = studyViewModel,
                    agentViewModel = agentViewModel,
                    settingsManager = settingsManager
                )
            }
        }
    }
}

@Composable
fun QuranAppMain(
    quranViewModel: QuranViewModel,
    studyViewModel: StudyViewModel,
    agentViewModel: IslamicAgentViewModel,
    settingsManager: AppSettingsManager
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val playbackState by quranViewModel.audioPlayer.playbackState.collectAsState()
    val readingProgress by quranViewModel.readingProgress.collectAsState()
    val bookmarks by studyViewModel.bookmarks.collectAsState()
    val notes by studyViewModel.notes.collectAsState()
    val appSettings by settingsManager.settings.collectAsState()

    val navItems = remember {
        listOf(
            BottomNavItem(
                screen = Screen.Home,
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                label = "Home"
            ),
            BottomNavItem(
                screen = Screen.Paras,
                selectedIcon = Icons.Filled.AutoStories,
                unselectedIcon = Icons.Outlined.AutoStories,
                label = "30 Paras"
            ),
            BottomNavItem(
                screen = Screen.Library,
                selectedIcon = Icons.Filled.LocalLibrary,
                unselectedIcon = Icons.Outlined.LocalLibrary,
                label = "Library"
            ),
            BottomNavItem(
                screen = Screen.Stats,
                selectedIcon = Icons.Filled.BarChart,
                unselectedIcon = Icons.Outlined.BarChart,
                label = "Stats"
            )
        )
    }

    val density = LocalDensity.current
    val isImeOpen = WindowInsets.ime.getBottom(density) > 0

    val bottomBarRoutes = remember {
        setOf(
            Screen.Home.route,
            Screen.Paras.route,
            Screen.MushafPage.route,
            Screen.Agent.route,
            Screen.Library.route,
            Screen.Stats.route,
            Screen.Surahs.route,
            Screen.LearningHub.route,
            Screen.SavedItems.route,
            Screen.Scholars.route,
            Screen.Tasbeeh.route,
            Screen.Qibla.route,
            Screen.Duas.route
        )
    }
    val showBottomBar = !isImeOpen && currentRoute in bottomBarRoutes

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    val navigateBackSafe: () -> Unit = {
        if (!navController.popBackStack()) {
            navController.navigate(Screen.Home.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = true,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Color(0xFFFDFBF7),
                windowInsets = WindowInsets(0, 0, 0, 0),
                modifier = Modifier.width(324.dp)
            ) {
                AppDrawer(
                    settingsManager = settingsManager,
                    allSurahs = quranViewModel.allSurahs,
                    readingProgress = readingProgress,
                    onNavigateToSurah = { surah, ayah ->
                        navController.navigate(Screen.Reader.createRoute(surah, ayah))
                    },
                    onNavigateToAgent = {
                        navController.navigate(Screen.Agent.route)
                    },
                    onNavigateToTasbeeh = {
                        navController.navigate(Screen.Tasbeeh.route)
                    },
                    onNavigateToDuas = {
                        navController.navigate(Screen.Duas.route)
                    },
                    onNavigateToQibla = {
                        navController.navigate(Screen.Qibla.route)
                    },
                    onNavigateToScholars = {
                        navController.navigate(Screen.Scholars.route)
                    },
                    onNavigateToParas = {
                        navController.navigate(Screen.Paras.route)
                    },
                    onNavigateToLearning = {
                        navController.navigate(Screen.LearningHub.route)
                    },
                    onNavigateToSaved = {
                        navController.navigate(Screen.SavedItems.route)
                    },
                    onNavigateToStats = {
                        navController.navigate(Screen.Stats.route)
                    },
                    onNavigateToThemes = {
                        navController.navigate(Screen.Theme.route)
                    },
                    onCloseDrawer = {
                        coroutineScope.launch { drawerState.close() }
                    }
                )
            }
        }
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                AnimatedVisibility(
                    visible = showBottomBar,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    AdvancedIslamicNavigationBar(
                        navItems = navItems,
                        currentRoute = currentRoute,
                        playbackState = playbackState,
                        readingProgress = readingProgress,
                        bookmarksCount = bookmarks.size,
                        notesCount = notes.size,
                        allSurahs = quranViewModel.allSurahs,
                        navBarStyle = appSettings.navBarStyle,
                        onSelectNavBarStyle = { style ->
                            settingsManager.setNavBarStyle(style)
                        },
                        navBarPalette = appSettings.navBarPalette,
                        onSelectNavBarPalette = { paletteId ->
                            settingsManager.setNavBarPalette(paletteId)
                        },
                        onNavigate = { screen ->
                            if (currentRoute != screen.route) {
                                if (screen == Screen.Home) {
                                    val popped = navController.popBackStack(Screen.Home.route, inclusive = false)
                                    if (!popped) {
                                        navController.navigate(Screen.Home.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                inclusive = true
                                            }
                                            launchSingleTop = true
                                        }
                                    }
                                } else {
                                    navController.navigate(screen.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                        },
                        onResumeReading = { surahNum, ayahNum ->
                            navController.navigate(Screen.Reader.createRoute(surahNum, ayahNum))
                        },
                        onToggleAudio = {
                            quranViewModel.audioPlayer.togglePlayPause()
                        },
                        onStopAudio = {
                            quranViewModel.audioPlayer.stop()
                        },
                        onPreviousAudio = {
                            quranViewModel.audioPlayer.playPreviousAyah()
                        },
                        onNextAudio = {
                            quranViewModel.audioPlayer.playNextAyah()
                        },
                        onSeekAudio = { frac ->
                            quranViewModel.audioPlayer.seekToFraction(frac)
                        },
                        onSelectReciter = { reciterId ->
                            settingsManager.setReciterId(reciterId)
                            quranViewModel.audioPlayer.setReciter(reciterId)
                        },
                        onCycleSpeed = {
                            quranViewModel.audioPlayer.cyclePlaybackSpeed()
                        },
                        onCycleRepeat = {
                            quranViewModel.audioPlayer.cycleRepeatMode()
                            settingsManager.setRepeatMode(quranViewModel.audioPlayer.playbackState.value.repeatMode)
                        },
                        onPlaySurahAudio = { surahNum, ayahNum ->
                            val totalAyahs = quranViewModel.allSurahs.find { it.number == surahNum }?.numberOfAyahs ?: 7
                            quranViewModel.audioPlayer.playSurahContinuous(
                                surahNumber = surahNum,
                                startAyah = ayahNum,
                                totalAyahsInSurah = totalAyahs
                            )
                        },
                        onOpenTasbeeh = {
                            if (currentRoute != Screen.Tasbeeh.route) {
                                navController.navigate(Screen.Tasbeeh.route) { launchSingleTop = true }
                            }
                        },
                        onOpenQibla = {
                            if (currentRoute != Screen.Qibla.route) {
                                navController.navigate(Screen.Qibla.route) { launchSingleTop = true }
                            }
                        },
                        onOpenDuas = {
                            if (currentRoute != Screen.Duas.route) {
                                navController.navigate(Screen.Duas.route) { launchSingleTop = true }
                            }
                        },
                        onOpenScholars = {
                            if (currentRoute != Screen.Scholars.route) {
                                navController.navigate(Screen.Scholars.route) { launchSingleTop = true }
                            }
                        },
                        onOpenSaved = {
                            if (currentRoute != Screen.SavedItems.route) {
                                navController.navigate(Screen.SavedItems.route) { launchSingleTop = true }
                            }
                        },
                        onOpenAgent = {
                            if (currentRoute != Screen.Agent.route) {
                                navController.navigate(Screen.Agent.route) { launchSingleTop = true }
                            }
                        },
                        onOpenDrawer = {
                            coroutineScope.launch { drawerState.open() }
                        }
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route,
                enterTransition = { fadeIn(animationSpec = tween(65)) },
                exitTransition = { fadeOut(animationSpec = tween(55)) },
                popEnterTransition = { fadeIn(animationSpec = tween(65)) },
                popExitTransition = { fadeOut(animationSpec = tween(55)) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    quranViewModel = quranViewModel,
                    studyViewModel = studyViewModel,
                    onOpenDrawer = {
                        coroutineScope.launch { drawerState.open() }
                    },
                    onNavigateToSurah = { surahNum, ayahNum ->
                        navController.navigate(Screen.Reader.createRoute(surahNum, ayahNum))
                    },
                    onNavigateToSurahList = {
                        navController.navigate(Screen.Surahs.route)
                    },
                    onNavigateToLearning = {
                        navController.navigate(Screen.LearningHub.route)
                    },
                    onNavigateToSaved = {
                        navController.navigate(Screen.SavedItems.route)
                    },
                    onNavigateToScholars = {
                        navController.navigate(Screen.Scholars.route)
                    },
                    onNavigateToTasbeeh = {
                        navController.navigate(Screen.Tasbeeh.route)
                    },
                    onNavigateToDuas = {
                        navController.navigate(Screen.Duas.route)
                    },
                    onNavigateToQibla = {
                        navController.navigate(Screen.Qibla.route)
                    },
                    onNavigateToParas = {
                        navController.navigate(Screen.Paras.route)
                    },
                    onNavigateToMushafPage = { pageNum ->
                        navController.navigate(Screen.MushafPage.createRoute(pageNum))
                    },
                    onNavigateToAgent = { query ->
                        if (!query.isNullOrBlank()) {
                            agentViewModel.askQuestion(query)
                        }
                        navController.navigate(Screen.Agent.route)
                    }
                )
            }

            composable(Screen.Paras.route) {
                MushafParaScreen(
                    quranViewModel = quranViewModel,
                    initialPage = 1,
                    startInMushafView = true,
                    onNavigateToSurahReader = { surahNum, ayahNum ->
                        navController.navigate(Screen.Reader.createRoute(surahNum, ayahNum))
                    },
                    onNavigateBack = navigateBackSafe
                )
            }

            composable(
                route = Screen.MushafPage.route,
                arguments = listOf(
                    navArgument("pageNumber") {
                        type = NavType.IntType
                        defaultValue = 1
                    }
                )
            ) { backStackEntry ->
                val pageNumber = backStackEntry.arguments?.getInt("pageNumber") ?: 1
                MushafParaScreen(
                    quranViewModel = quranViewModel,
                    initialPage = pageNumber,
                    startInMushafView = true,
                    onNavigateToSurahReader = { surahNum, ayahNum ->
                        navController.navigate(Screen.Reader.createRoute(surahNum, ayahNum))
                    },
                    onNavigateBack = navigateBackSafe
                )
            }

            composable(Screen.Agent.route) {
                IslamicAgentScreen(
                    agentViewModel = agentViewModel,
                    audioPlayer = quranViewModel.audioPlayer,
                    onNavigateBack = navigateBackSafe,
                    onNavigateToSurah = { surahNum, ayahNum ->
                        navController.navigate(Screen.Reader.createRoute(surahNum, ayahNum))
                    },
                    onPlayAyahAudio = { surahNum, ayahNum ->
                        val state = quranViewModel.audioPlayer.playbackState.value
                        if (state.currentSurah == surahNum && state.currentAyah == ayahNum && state.isPlaying) {
                            quranViewModel.audioPlayer.togglePlayPause()
                        } else {
                            quranViewModel.audioPlayer.playSurahContinuous(surahNum, ayahNum)
                        }
                    },
                    onOpenMushafPage = { pageNum ->
                        navController.navigate(Screen.MushafPage.createRoute(pageNum))
                    }
                )
            }

            composable(Screen.Topics.route) {
                TopicsScreen(
                    studyViewModel = studyViewModel,
                    onNavigateToSurah = { surahNum, ayahNum ->
                        navController.navigate(Screen.Reader.createRoute(surahNum, ayahNum))
                    },
                    onNavigateBack = navigateBackSafe
                )
            }

            composable(Screen.Library.route) {
                LibraryScreen(
                    quranViewModel = quranViewModel,
                    studyViewModel = studyViewModel,
                    onNavigateToSurah = { surahNum, ayahNum ->
                        navController.navigate(Screen.Reader.createRoute(surahNum, ayahNum))
                    },
                    onNavigateBack = navigateBackSafe,
                    onOpenDrawer = {
                        coroutineScope.launch { drawerState.open() }
                    }
                )
            }

            composable(Screen.Stats.route) {
                StatsScreen(
                    quranViewModel = quranViewModel,
                    studyViewModel = studyViewModel,
                    onNavigateToSurah = { surahNum, ayahNum ->
                        navController.navigate(Screen.Reader.createRoute(surahNum, ayahNum))
                    },
                    onNavigateToQuiz = {
                        navController.navigate(Screen.LearningHub.route)
                    },
                    onNavigateBack = navigateBackSafe
                )
            }

            composable(Screen.Surahs.route) {
                SurahListScreen(
                    quranViewModel = quranViewModel,
                    onNavigateToSurah = { surahNum, ayahNum ->
                        navController.navigate(Screen.Reader.createRoute(surahNum, ayahNum))
                    },
                    onNavigateBack = navigateBackSafe,
                    onNavigateToMushafPage = { pageNum ->
                        navController.navigate(Screen.MushafPage.createRoute(pageNum))
                    }
                )
            }

            composable(
                route = Screen.Reader.route,
                arguments = listOf(
                    navArgument("surahNumber") { type = NavType.IntType },
                    navArgument("ayahNumber") {
                        type = NavType.IntType
                        defaultValue = 1
                    }
                )
            ) { backStackEntry ->
                val surahNumber = backStackEntry.arguments?.getInt("surahNumber") ?: 1
                val ayahNumber = backStackEntry.arguments?.getInt("ayahNumber") ?: 1

                SurahReaderScreen(
                    surahNumber = surahNumber,
                    targetAyahNumber = ayahNumber,
                    quranViewModel = quranViewModel,
                    onNavigateBack = navigateBackSafe,
                    onNavigateToSurah = { newSurah, newAyah ->
                        navController.navigate(Screen.Reader.createRoute(newSurah, newAyah)) {
                            popUpTo(Screen.Reader.route) { inclusive = true }
                        }
                    },
                    onNavigateToAgent = { query ->
                        agentViewModel.askQuestion(query)
                        navController.navigate(Screen.Agent.route)
                    },
                    onOpenMushafPage = { pageNum ->
                        navController.navigate(Screen.MushafPage.createRoute(pageNum))
                    }
                )
            }

            composable(Screen.LearningHub.route) {
                LearningHubScreen(
                    studyViewModel = studyViewModel,
                    onNavigateToSurah = { surahNum, ayahNum ->
                        navController.navigate(Screen.Reader.createRoute(surahNum, ayahNum))
                    },
                    onNavigateBack = navigateBackSafe,
                    initialTab = 0
                )
            }

            composable(Screen.SavedItems.route) {
                SavedItemsScreen(
                    studyViewModel = studyViewModel,
                    onNavigateToSurah = { surahNum, ayahNum ->
                        navController.navigate(Screen.Reader.createRoute(surahNum, ayahNum))
                    },
                    onNavigateBack = navigateBackSafe
                )
            }

            composable(Screen.Scholars.route) {
                TafsirScreen(
                    quranViewModel = quranViewModel,
                    studyViewModel = studyViewModel,
                    onNavigateToSurah = { surahNum, ayahNum ->
                        navController.navigate(Screen.Reader.createRoute(surahNum, ayahNum))
                    },
                    onNavigateToAgent = { query ->
                        agentViewModel.askQuestion(query)
                        navController.navigate(Screen.Agent.route)
                    },
                    onNavigateBack = navigateBackSafe
                )
            }

            composable(Screen.Theme.route) {
                ThemeScreen(
                    settingsManager = settingsManager,
                    onBack = navigateBackSafe
                )
            }

            composable(Screen.Tasbeeh.route) {
                TasbeehScreen(
                    onNavigateBack = navigateBackSafe
                )
            }

            composable(Screen.Duas.route) {
                DuasScreen(
                    audioPlayer = quranViewModel.audioPlayer,
                    onNavigateBack = navigateBackSafe,
                    onNavigateToAyah = { surahNum, ayahNum ->
                        navController.navigate(Screen.Reader.createRoute(surahNum, ayahNum))
                    }
                )
            }

            composable(Screen.Qibla.route) {
                QiblaAndPrayerScreen(
                    onNavigateBack = navigateBackSafe
                )
            }
        }
    }
}
}

@Composable
fun ModernIslamicBottomBar(
    navItems: List<BottomNavItem>,
    currentRoute: String?,
    onNavigate: (Screen) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                spotColor = Color(0xFF0F3E22).copy(alpha = 0.55f)
            ),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0x33D4AF37),
                    Color(0x99D4AF37),
                    Color(0xFFE5C158),
                    Color(0x99D4AF37),
                    Color(0x33D4AF37)
                )
            )
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF124727),
                            Color(0xFF0A2B17),
                            Color(0xFF061B0E)
                        )
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                navItems.forEach { item ->
                    val isSelected = currentRoute == item.screen.route
                    val animatedScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.08f else 1.0f,
                        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
                        label = "nav_scale"
                    )

                    val pillBgColor by animateColorAsState(
                        targetValue = if (isSelected) Color(0xFFD4AF37).copy(alpha = 0.22f) else Color.Transparent,
                        label = "nav_pill_bg"
                    )
                    val pillBorderColor by animateColorAsState(
                        targetValue = if (isSelected) Color(0xFFE5C158).copy(alpha = 0.50f) else Color.Transparent,
                        label = "nav_pill_border"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true, color = Color(0xFFFFD54F)),
                                onClick = { onNavigate(item.screen) }
                            )
                            .testTag("nav_${item.label.lowercase().replace(" ", "_")}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(pillBgColor)
                                .border(
                                    BorderStroke(if (isSelected) 0.8.dp else 0.dp, pillBorderColor),
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.TopEnd,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = animatedScale
                                    scaleY = animatedScale
                                }
                            ) {
                                Icon(
                                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label,
                                    tint = if (isSelected) Color(0xFFFFDF7A) else Color.White.copy(alpha = 0.72f),
                                    modifier = Modifier.size(24.dp)
                                )

                                if (item.screen == Screen.Agent) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 10.dp, y = (-4).dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    colors = listOf(Color(0xFFFFD54F), Color(0xFFFFA000))
                                                )
                                            )
                                            .padding(horizontal = 3.5.dp, vertical = 0.5.dp)
                                    ) {
                                        Text(
                                            text = "AI",
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF0F3E22)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = item.label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.75f),
                                maxLines = 1
                            )

                            // Active gold dot
                            AnimatedVisibility(
                                visible = isSelected,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFFD54F))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


