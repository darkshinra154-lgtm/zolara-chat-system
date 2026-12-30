package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.createLocalizedContext
import com.example.data.preferences.resolveLocale
import com.example.data.repository.ZolaraAiRepository
import com.example.data.repository.ZolaraRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.navigation.ZolaraApp
import com.example.ui.theme.ZolaraTheme
import com.example.ui.viewmodel.ZolaraViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // Mandatory: configure App Check before any Firebase SDK call or setContent
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val appContext = applicationContext
        val prefsRepository = AppPreferencesRepository(appContext)
        val activityLocaleLang = resources.configuration.locales.get(0)?.language ?: "en"

        setContent {
            val preferences by prefsRepository.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = UserPreferences())
            val scope = rememberCoroutineScope()

            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (preferences.themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            val resolvedLocale = remember(preferences.languageMode) {
                resolveLocale(preferences.languageMode)
            }
            val isArabic = resolvedLocale.language == "ar"
            val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            val effectiveContext = remember(resolvedLocale, activityLocaleLang) {
                if (resolvedLocale.language == activityLocaleLang) {
                    this@MainActivity
                } else {
                    this@MainActivity.createLocalizedContext(resolvedLocale)
                }
            }

            CompositionLocalProvider(
                LocalLayoutDirection provides layoutDirection,
                LocalContext provides effectiveContext,
                LocalActivityResultRegistryOwner provides this@MainActivity,
                LocalOnBackPressedDispatcherOwner provides this@MainActivity
            ) {
                ZolaraTheme(darkTheme = darkTheme, isArabic = isArabic) {
                    val auth = remember { Firebase.auth }
                    var currentUser by remember { mutableStateOf(auth.currentUser) }

                    DisposableEffect(auth) {
                        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                            currentUser = firebaseAuth.currentUser
                        }
                        auth.addAuthStateListener(listener)
                        onDispose { auth.removeAuthStateListener(listener) }
                    }

                    val activeUser = currentUser
                    if (activeUser == null) {
                        AuthScreen(
                            activity = this@MainActivity,
                            onAuthSuccess = {
                                currentUser = auth.currentUser
                            }
                        )
                    } else {
                        val uid = activeUser.uid
                        key(uid) {
                            val vm: ZolaraViewModel = viewModel(
                                key = uid,
                                factory = object : ViewModelProvider.Factory {
                                    @Suppress("UNCHECKED_CAST")
                                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                        return ZolaraViewModel(
                                            currentUserId = uid,
                                            repository = ZolaraRepository(appContext),
                                            aiRepository = ZolaraAiRepository()
                                        ) as T
                                    }
                                }
                            )

                            val lifecycleOwner = LocalLifecycleOwner.current
                            DisposableEffect(lifecycleOwner, vm) {
                                var isOnline = false
                                val observer = LifecycleEventObserver { _, event ->
                                    when (event) {
                                        Lifecycle.Event.ON_START -> {
                                            if (!isOnline) {
                                                isOnline = true
                                                vm.setOnlineStatus(true)
                                            }
                                        }
                                        Lifecycle.Event.ON_STOP -> {
                                            if (isOnline) {
                                                isOnline = false
                                                vm.setOnlineStatus(false)
                                            }
                                        }
                                        else -> Unit
                                    }
                                }
                                lifecycleOwner.lifecycle.addObserver(observer)
                                onDispose {
                                    lifecycleOwner.lifecycle.removeObserver(observer)
                                    if (isOnline) {
                                        isOnline = false
                                        vm.setOnlineStatus(false)
                                    }
                                }
                            }

                            ZolaraApp(
                                vm = vm,
                                preferences = preferences,
                                onLanguageChange = { mode ->
                                    scope.launch { prefsRepository.setLanguageMode(mode) }
                                },
                                onThemeChange = { mode ->
                                    scope.launch { prefsRepository.setThemeMode(mode) }
                                },
                                onNotificationsChange = { enabled ->
                                    scope.launch { prefsRepository.setNotificationsEnabled(enabled) }
                                },
                                onSignOut = {
                                    vm.setOnlineStatus(false)
                                    signOutUser(
                                        context = this@MainActivity,
                                        scope = scope,
                                        onComplete = { currentUser = null }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
