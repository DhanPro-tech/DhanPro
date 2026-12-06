package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.configureAppCheck
import com.example.data.preferences.WorkspaceSettings
import com.example.data.preferences.WorkspaceSettingsStore
import com.example.ui.DhanProAppShell
import com.example.ui.DhanProViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.theme.DhanProTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory: Configure Firebase App Check with launch intent BEFORE setContent, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val settingsStore = WorkspaceSettingsStore(applicationContext)

        setContent {
            val settings by settingsStore.settingsFlow.collectAsStateWithLifecycle(
                initialValue = WorkspaceSettings()
            )
            DhanProTheme(themeMode = settings.themeMode) {
                DhanProRoot(settingsStore = settingsStore)
            }
        }
    }
}

@Composable
private fun DhanProRoot(
    settingsStore: WorkspaceSettingsStore
) {
    val context = LocalContext.current
    val firebaseReady = remember(context) { FirebaseApp.getApps(context).isNotEmpty() }
    var currentUser by remember {
        mutableStateOf<FirebaseUser?>(if (firebaseReady) Firebase.auth.currentUser else null)
    }

    DisposableEffect(firebaseReady) {
        if (!firebaseReady) {
            onDispose {}
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            Firebase.auth.addAuthStateListener(listener)
            onDispose {
                Firebase.auth.removeAuthStateListener(listener)
            }
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = if (firebaseReady) Firebase.auth.currentUser else null
            }
        )
    } else {
        val uid = user.uid
        // Key by uid so account switches cleanly dispose old Firestore listeners & ViewModel state.
        key(uid) {
            val workspaceViewModel: DhanProViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        DhanProViewModel(
                            context = context.applicationContext,
                            settingsStore = settingsStore
                        )
                    }
                }
            )
            DhanProAppShell(
                viewModel = workspaceViewModel,
                onSignedOut = {
                    currentUser = Firebase.auth.currentUser
                }
            )
        }
    }
}
