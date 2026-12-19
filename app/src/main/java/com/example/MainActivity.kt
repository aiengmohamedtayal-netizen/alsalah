package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.system.location.DeviceLocationHelper
import com.example.ui.screens.AzkarTasbihScreen
import com.example.ui.screens.PrayerHubScreen
import com.example.ui.screens.QiblaCompassScreen
import com.example.ui.screens.QuranWirdScreen
import com.example.ui.screens.SettingsPermissionsScreen
import com.example.ui.theme.AlSalahTheme
import com.example.ui.viewmodel.AlSalahViewModel

const val ROUTE_PRAYERS = "prayers"
const val ROUTE_AZKAR = "azkar"
const val ROUTE_QIBLA = "qibla"
const val ROUTE_QURAN = "quran"
const val ROUTE_SETTINGS = "settings"

private data class NavDestination(
    val route: String,
    val labelResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val APP_DESTINATIONS = listOf(
    NavDestination(ROUTE_PRAYERS, R.string.nav_prayers, Icons.Filled.AccessTime, Icons.Outlined.AccessTime),
    NavDestination(ROUTE_AZKAR, R.string.nav_azkar, Icons.Filled.AutoStories, Icons.Outlined.AutoStories),
    NavDestination(ROUTE_QIBLA, R.string.nav_qibla, Icons.Filled.Explore, Icons.Outlined.Explore),
    NavDestination(ROUTE_QURAN, R.string.nav_quran, Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
    NavDestination(ROUTE_SETTINGS, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AlSalahAppRoot()
        }
    }
}

@Composable
fun AlSalahAppRoot(
    viewModel: AlSalahViewModel = viewModel()
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val schedule by viewModel.schedule.collectAsStateWithLifecycle()
    val azkarProgress by viewModel.azkarProgress.collectAsStateWithLifecycle()
    val tasbihStats by viewModel.tasbihStats.collectAsStateWithLifecycle()
    val khatmahJuz by viewModel.khatmahJuz.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val isDetectingLocation by viewModel.isDetectingLocation.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val promptOpenLocationSettings by viewModel.promptOpenLocationSettings.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_PRAYERS

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.showMessage("تم تفعيل إذن الإشعارات بنجاح")
        } else {
            viewModel.showMessage("لم يتم منح إذن الإشعارات — يمكنك تفعيله من إعدادات الهاتف")
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.detectGpsLocation()
        } else {
            viewModel.showMessage("يمكنك اختيار مدينتك من القائمة دون الحاجة لإذن الموقع")
        }
    }

    val requestLocationFlow: () -> Unit = {
        if (DeviceLocationHelper.hasLocationPermission(context)) {
            viewModel.detectGpsLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val requestNotificationFlow: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.showMessage("الإشعارات مفعّلة تلقائيًا على هذا الإصدار")
        }
    }

    LaunchedEffect(snackbarMessage, promptOpenLocationSettings) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        val actionLabel = if (promptOpenLocationSettings) "تفعيل GPS" else null
        val result = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = actionLabel,
            duration = androidx.compose.material3.SnackbarDuration.Long
        )
        if (result == androidx.compose.material3.SnackbarResult.ActionPerformed && promptOpenLocationSettings) {
            try {
                context.startActivity(
                    android.content.Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            } catch (_: Exception) {
            }
        }
        viewModel.consumeSnackbar()
    }

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    AlSalahTheme(themeMode = settings.themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp
                        ) {
                            APP_DESTINATIONS.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    modifier = Modifier.testTag("nav_${dest.route}"),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelResId)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelResId)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            APP_DESTINATIONS.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    modifier = Modifier.testTag("rail_${dest.route}"),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelResId)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelResId)) }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_PRAYERS,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable(ROUTE_PRAYERS) {
                                PrayerHubScreen(
                                    settings = settings,
                                    schedule = schedule,
                                    isDetectingLocation = isDetectingLocation,
                                    onRequestGpsLocation = requestLocationFlow,
                                    onSelectCity = viewModel::selectCity,
                                    onAdjustHijriOffset = viewModel::adjustHijriOffset,
                                    onUpdatePrayerAlert = viewModel::updatePerPrayerConfig,
                                    onPreviewAdhan = viewModel::previewAdhan,
                                    onPreviewVoiceOver = viewModel::previewVoiceOver
                                )
                            }
                            composable(ROUTE_AZKAR) {
                                AzkarTasbihScreen(
                                    azkarProgress = azkarProgress,
                                    tasbihStats = tasbihStats,
                                    onIncrementZikr = viewModel::incrementZikr,
                                    onResetZikr = viewModel::resetZikr,
                                    onTapTasbih = viewModel::tapTasbih,
                                    onResetTasbih = viewModel::resetTasbih,
                                    onSetTasbihTarget = viewModel::setTasbihTarget
                                )
                            }
                            composable(ROUTE_QIBLA) {
                                QiblaCompassScreen(city = settings.city)
                            }
                            composable(ROUTE_QURAN) {
                                QuranWirdScreen(
                                    khatmahJuz = khatmahJuz,
                                    bookmarks = bookmarks,
                                    onToggleJuzCompletion = viewModel::toggleJuzCompletion,
                                    onAdjustJuzPages = viewModel::adjustJuzPages,
                                    onResetKhatmah = viewModel::resetKhatmah,
                                    onToggleBookmark = viewModel::toggleBookmark
                                )
                            }
                            composable(ROUTE_SETTINGS) {
                                SettingsPermissionsScreen(
                                    settings = settings,
                                    onRequestNotificationPermission = requestNotificationFlow,
                                    onRequestLocationPermission = requestLocationFlow,
                                    onUpdateCalculationMethod = viewModel::updateCalculationMethod,
                                    onUpdateAsrMadhab = viewModel::updateAsrMadhab,
                                    onAdjustHijriOffset = viewModel::adjustHijriOffset,
                                    onUpdateMuezzinProfile = viewModel::updateMuezzinProfile,
                                    onUpdateVolumeFadeIn = viewModel::updateVolumeFadeIn,
                                    onUpdateRespectDnd = viewModel::updateRespectDnd,
                                    onUpdateUseAlarmStream = viewModel::updateUseAlarmStream,
                                    onUpdateTtsSpeechRate = viewModel::updateTtsSpeechRate,
                                    onUpdateThemeMode = viewModel::updateThemeMode,
                                    onPreviewAdhan = viewModel::previewAdhan,
                                    onPreviewVoiceOver = viewModel::previewVoiceOver
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
