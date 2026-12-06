package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthManager
import com.example.auth.authStateFlow
import com.example.data.local.AppPreferences
import com.example.data.local.UserSettingsState
import com.example.data.model.UiState
import com.example.data.repository.BookRepository
import com.example.localization.LocalStrings
import com.example.localization.stringsForLanguage
import com.example.ui.auth.LoginScreen
import com.example.ui.navigation.MainAppScaffold
import com.example.ui.shop.ShopRegistrationScreen
import com.example.ui.theme.BookDigitalWorkTheme
import com.example.ui.viewmodel.BookViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BookDigitalWorkRoot()
        }
    }
}

@Composable
fun BookDigitalWorkRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember(context) { AppPreferences(context.applicationContext) }
    val settings by preferences.settingsFlow.collectAsStateWithLifecycle(initialValue = UserSettingsState())
    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val appStrings = remember(settings.languageCode) {
        stringsForLanguage(settings.languageCode)
    }

    CompositionLocalProvider(LocalStrings provides appStrings) {
        BookDigitalWorkTheme(darkTheme = settings.darkMode) {
            val user = currentUser
            if (user == null) {
                LoginScreen(
                    currentLanguage = settings.languageCode,
                    onLanguageChange = { code ->
                        scope.launch { preferences.setLanguage(code) }
                    },
                    onAuthSuccess = {}
                )
            } else {
                val uid = user.uid
                key(uid) {
                    val bookViewModel: BookViewModel = viewModel(
                        key = uid,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY]) {
                                    "APPLICATION_KEY missing from CreationExtras"
                                }
                                val databaseId = app.getString(R.string.firestore_database_id)
                                val db = FirebaseFirestore.getInstance(databaseId)
                                BookViewModel(
                                    repository = BookRepository(db),
                                    preferences = AppPreferences(app),
                                    currentUserId = uid
                                )
                            }
                        }
                    )

                    AuthenticatedShopGate(
                        viewModel = bookViewModel,
                        preferences = preferences,
                        currentLanguage = settings.languageCode,
                        darkMode = settings.darkMode,
                        notificationsEnabled = settings.notificationsEnabled
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedShopGate(
    viewModel: BookViewModel,
    preferences: AppPreferences,
    currentLanguage: String,
    darkMode: Boolean,
    notificationsEnabled: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val shopState by viewModel.shopState.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    // Sync Firestore user profile settings into local DataStore when loaded
    val loadedProfile = (userProfileState as? UiState.Success)?.data
    LaunchedEffect(loadedProfile?.language, loadedProfile?.darkMode, loadedProfile?.notificationsEnabled) {
        loadedProfile?.let { profile ->
            if (profile.language != currentLanguage) preferences.setLanguage(profile.language)
            if (profile.darkMode != darkMode) preferences.setDarkMode(profile.darkMode)
            if (profile.notificationsEnabled != notificationsEnabled) preferences.setNotificationsEnabled(profile.notificationsEnabled)
        }
    }

    when (val state = shopState) {
        UiState.Loading -> {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Box(contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(strings.loading, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        is UiState.Error -> {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${strings.errorPrefix}: ${state.message}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            AuthManager.signOut(credentialManager, scope)
                        }
                    ) {
                        Text(strings.logoutButton)
                    }
                }
            }
        }
        is UiState.Success -> {
            val shop = state.data
            if (shop == null) {
                ShopRegistrationScreen(
                    existingShop = null,
                    currentLanguage = currentLanguage,
                    isSubmitting = isSubmitting,
                    onLanguageChange = { viewModel.setLanguage(it) },
                    onSaveShop = { sName, oName, mob, addr, cat, gst, logo ->
                        viewModel.saveShop(sName, oName, mob, addr, cat, gst, logo, strings.saveShopAndContinue)
                    },
                    onLogout = {
                        AuthManager.signOut(credentialManager, scope)
                    }
                )
            } else {
                MainAppScaffold(
                    viewModel = viewModel,
                    shop = shop,
                    currentLanguage = currentLanguage,
                    darkMode = darkMode,
                    notificationsEnabled = notificationsEnabled,
                    onLogout = {
                        AuthManager.signOut(credentialManager, scope)
                    }
                )
            }
        }
    }
}
