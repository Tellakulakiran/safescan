package com.safescan.medicalid

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.safescan.medicalid.data.MedicalProfile
import com.safescan.medicalid.ui.components.NavTab
import com.safescan.medicalid.ui.components.SafeScanBottomBar
import com.safescan.medicalid.ui.components.SafeScanTopBar
import com.safescan.medicalid.ui.components.dialPhoneNumber
import com.safescan.medicalid.ui.screens.CreateEditProfileScreen
import com.safescan.medicalid.ui.screens.HomeScreen
import com.safescan.medicalid.ui.screens.NearbyCareScreen
import com.safescan.medicalid.ui.screens.ProfileViewerScreen
import com.safescan.medicalid.ui.screens.QrScannerScreen
import com.safescan.medicalid.ui.theme.SafeScanColors
import com.safescan.medicalid.ui.theme.SafeScanTheme
import kotlinx.coroutines.launch

sealed class Screen {
    data object Home : Screen()
    data object Create : Screen()
    data class Edit(val profile: MedicalProfile) : Screen()
    data class ViewProfile(val profile: MedicalProfile, val isOwnSaved: Boolean) : Screen()
    data object Scan : Screen()
    data object Nearby : Screen()
}

class MainActivity : ComponentActivity() {
    private val pendingDeepLinkUri = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        pendingDeepLinkUri.value = intent?.data

        val store = (application as SafeScanApplication).profileStore
        setContent {
            SafeScanTheme {
                SafeScanAppRoot(
                    store = store,
                    deepLinkUri = pendingDeepLinkUri.value,
                    onConsumeDeepLink = { pendingDeepLinkUri.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLinkUri.value = intent.data
    }
}

@Composable
private fun SafeScanAppRoot(
    store: com.safescan.medicalid.data.ProfileStore,
    deepLinkUri: Uri?,
    onConsumeDeepLink: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var profiles by remember { mutableStateOf(store.loadAllProfiles()) }
    var primaryId by remember { mutableStateOf(store.getPrimaryProfileId() ?: profiles.firstOrNull()?.id) }
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Home) }

    // Route deep links opened from Chrome / WhatsApp / Camera QR scan directly to native UI
    LaunchedEffect(deepLinkUri) {
        if (deepLinkUri != null) {
            val raw = deepLinkUri.toString()
            val parsed = MedicalProfile.parseFromScannedPayload(raw)
            if (parsed != null) {
                val savedMatch = profiles.firstOrNull { it.id == parsed.id }
                currentScreen = Screen.ViewProfile(savedMatch ?: parsed, savedMatch != null)
            } else if (deepLinkUri.path?.startsWith("/create") == true) {
                currentScreen = Screen.Create
            }
            onConsumeDeepLink()
        }
    }

    BackHandler(enabled = currentScreen !is Screen.Home) {
        currentScreen = when (val s = currentScreen) {
            is Screen.Edit -> Screen.ViewProfile(s.profile, isOwnSaved = true)
            else -> Screen.Home
        }
    }

    fun toast(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val activeTab = when (currentScreen) {
        is Screen.Home -> NavTab.HOME
        is Screen.Create, is Screen.Edit, is Screen.ViewProfile -> NavTab.MY_ID
        is Screen.Scan -> NavTab.SCAN
        is Screen.Nearby -> NavTab.NEARBY
    }

    Scaffold(
        containerColor = SafeScanColors.BgDeep,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            SafeScanTopBar(onSosClick = { dialPhoneNumber(context, "112") })
        },
        bottomBar = {
            SafeScanBottomBar(
                activeTab = activeTab,
                hasSavedProfile = profiles.isNotEmpty(),
                onHome = { currentScreen = Screen.Home },
                onMyId = {
                    val primary = profiles.firstOrNull { it.id == primaryId } ?: profiles.firstOrNull()
                    currentScreen = if (primary != null) {
                        Screen.ViewProfile(primary, isOwnSaved = true)
                    } else {
                        Screen.Create
                    }
                },
                onScan = { currentScreen = Screen.Scan },
                onNearby = { currentScreen = Screen.Nearby },
                onSos = { dialPhoneNumber(context, "112") }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val screen = currentScreen) {
                is Screen.Home -> HomeScreen(
                    profiles = profiles,
                    activeProfileId = primaryId,
                    onSelectProfile = { id ->
                        primaryId = id
                        store.setPrimaryProfileId(id)
                    },
                    onCreateNew = { currentScreen = Screen.Create },
                    onViewProfile = { profile ->
                        currentScreen = Screen.ViewProfile(profile, isOwnSaved = true)
                    },
                    onOpenScanner = { currentScreen = Screen.Scan },
                    onOpenNearby = { currentScreen = Screen.Nearby },
                    onShowMessage = ::toast
                )

                is Screen.Create -> CreateEditProfileScreen(
                    existingProfile = null,
                    onBack = { currentScreen = Screen.Home },
                    onSaved = { saved ->
                        profiles = store.upsertProfile(saved, makePrimary = true)
                        primaryId = saved.id
                        currentScreen = Screen.ViewProfile(saved, isOwnSaved = true)
                        toast(
                            if (saved.syncedToCloud) "Emergency QR synced & saved!"
                            else "Saved offline Emergency QR!"
                        )
                    },
                    onShowError = ::toast
                )

                is Screen.Edit -> CreateEditProfileScreen(
                    existingProfile = screen.profile,
                    onBack = { currentScreen = Screen.ViewProfile(screen.profile, isOwnSaved = true) },
                    onSaved = { saved ->
                        profiles = store.replaceTemporaryId(screen.profile.id, saved)
                        primaryId = saved.id
                        currentScreen = Screen.ViewProfile(saved, isOwnSaved = true)
                        toast("Emergency Medical ID updated!")
                    },
                    onShowError = ::toast
                )

                is Screen.ViewProfile -> ProfileViewerScreen(
                    initialProfile = screen.profile,
                    isOwnSavedProfile = screen.isOwnSaved,
                    isPrimary = screen.profile.id == primaryId,
                    onBack = { currentScreen = Screen.Home },
                    onSetPrimary = { profile ->
                        profiles = store.upsertProfile(profile, makePrimary = true)
                        primaryId = profile.id
                    },
                    onEdit = { profile -> currentScreen = Screen.Edit(profile) },
                    onDelete = { profile ->
                        profiles = store.deleteProfile(profile.id)
                        primaryId = store.getPrimaryProfileId() ?: profiles.firstOrNull()?.id
                        currentScreen = Screen.Home
                        toast("Emergency ID deleted")
                    },
                    onOpenNearby = { currentScreen = Screen.Nearby },
                    onShowMessage = ::toast
                )

                is Screen.Scan -> QrScannerScreen(
                    onProfileScanned = { scanned ->
                        val localMatch = profiles.firstOrNull { it.id == scanned.id }
                        currentScreen = Screen.ViewProfile(localMatch ?: scanned, isOwnSaved = localMatch != null)
                    },
                    onShowMessage = ::toast
                )

                is Screen.Nearby -> NearbyCareScreen()
            }
        }
    }
}
