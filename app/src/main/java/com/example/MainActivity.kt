package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.NakanoAiRepository
import com.example.ai.configureAppCheck
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.billing.EntitlementPreferences
import com.example.billing.NakanoBillingManager
import com.example.data.cloud.NakanoCloudRepository
import com.example.model.NakanoRoster
import com.example.model.SubscriptionTier
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.NakanoChatTheme
import com.example.ui.viewmodel.StageViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf

class MainActivity : ComponentActivity() {
  private lateinit var billingManager: NakanoBillingManager
  private val playOwnedTier = MutableStateFlow(SubscriptionTier.FREE)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // Configure Firebase App Check with launch intent before rendering UI or creating ViewModels.
    configureAppCheck(this, intent)

    billingManager = NakanoBillingManager(
      context = applicationContext,
      onTierUnlocked = { unlockedTier ->
        playOwnedTier.value = unlockedTier
      },
    )
    billingManager.connectAndRefresh()

    enableEdgeToEdge()

    setContent {
      NakanoStudioRoot(
        billingManager = billingManager,
        playOwnedTierFlow = playOwnedTier,
      )
    }
  }

  override fun onResume() {
    super.onResume()
    if (::billingManager.isInitialized) {
      billingManager.queryOwnedPurchases()
    }
  }

  override fun onDestroy() {
    if (::billingManager.isInitialized) {
      billingManager.endConnection()
    }
    super.onDestroy()
  }
}

@Composable
private fun NakanoStudioRoot(
  billingManager: NakanoBillingManager,
  playOwnedTierFlow: StateFlow<SubscriptionTier>,
) {
  val rootContext = LocalContext.current
  val entitlementPrefs = remember(rootContext) { EntitlementPreferences(rootContext) }
  val billingState by billingManager.state.collectAsStateWithLifecycle()

  val isFirebaseConfigured = remember(rootContext) {
    FirebaseApp.getApps(rootContext).isNotEmpty()
  }
  val auth = remember(isFirebaseConfigured) {
    if (isFirebaseConfigured) Firebase.auth else null
  }
  val currentUser by (auth?.authStateFlow() ?: remember { flowOf(null) })
    .collectAsStateWithLifecycle(initialValue = auth?.currentUser)
  val user = currentUser
  var isDemoActive by remember { mutableStateOf(false) }

  LaunchedEffect(user?.uid) {
    if (user != null) {
      isDemoActive = false
    }
  }

  when {
    user != null -> {
      val uid = user.uid
      val context = LocalContext.current
      val scope = rememberCoroutineScope()
      val credentialManager = remember(context) { CredentialManager.create(context) }

      key(uid) {
        val stageViewModel: StageViewModel = viewModel(
          key = uid,
          factory = viewModelFactory {
            initializer {
              val app = checkNotNull(this[APPLICATION_KEY]) {
                "APPLICATION_KEY missing from CreationExtras"
              }
              val databaseId = app.getString(R.string.firestore_database_id)
              val db = FirebaseFirestore.getInstance(databaseId)
              StageViewModel(
                cloudRepository = NakanoCloudRepository(db = db),
                aiRepository = NakanoAiRepository(),
                currentUserId = uid,
                currentUserEmail = user.email,
                entitlementPrefs = entitlementPrefs,
                playOwnedTierFlow = playOwnedTierFlow,
              )
            }
          },
        )

        LaunchedEffect(billingState.ownedTier) {
          if (billingState.ownedTier != SubscriptionTier.FREE) {
            stageViewModel.onPlayTierUnlocked(billingState.ownedTier)
          }
        }

        val selectedId by stageViewModel.selectedSisterId.collectAsStateWithLifecycle()
        val activeSister = NakanoRoster.findById(selectedId)

        NakanoChatTheme(accentOverride = activeSister.accentColor) {
          StudioScreen(
            viewModel = stageViewModel,
            userEmail = user.email,
            userDisplayName = user.displayName,
            billingState = billingState,
            onLaunchPlayBilling = { activity, tier ->
              billingManager.launchUpgradeFlow(activity, tier)
            },
            onRestorePlayPurchases = {
              billingManager.queryOwnedPurchases()
            },
            onDismissBillingMessages = {
              billingManager.clearMessages()
            },
            onSignOut = {
              signOutUser(credentialManager = credentialManager, scope = scope)
            },
          )
        }
      }
    }

    isDemoActive -> {
      BackHandler {
        isDemoActive = false
      }

      key("live_demo") {
        val demoViewModel: StageViewModel = viewModel(
          key = "live_demo",
          factory = viewModelFactory {
            initializer {
              StageViewModel(
                cloudRepository = null,
                aiRepository = NakanoAiRepository(),
                currentUserId = null,
                currentUserEmail = null,
                entitlementPrefs = entitlementPrefs,
                playOwnedTierFlow = playOwnedTierFlow,
              )
            }
          },
        )

        val selectedId by demoViewModel.selectedSisterId.collectAsStateWithLifecycle()
        val activeSister = NakanoRoster.findById(selectedId)

        NakanoChatTheme(accentOverride = activeSister.accentColor) {
          StudioScreen(
            viewModel = demoViewModel,
            userEmail = null,
            userDisplayName = null,
            billingState = billingState,
            onLaunchPlayBilling = { activity, tier ->
              billingManager.launchUpgradeFlow(activity, tier)
            },
            onRestorePlayPurchases = {
              billingManager.queryOwnedPurchases()
            },
            onDismissBillingMessages = {
              billingManager.clearMessages()
            },
            onSignOut = {
              isDemoActive = false
            },
          )
        }
      }
    }

    else -> {
      NakanoChatTheme {
        AuthScreen(
          onAuthSuccess = { isDemoActive = false },
          onEnterDemo = { isDemoActive = true },
        )
      }
    }
  }
}
