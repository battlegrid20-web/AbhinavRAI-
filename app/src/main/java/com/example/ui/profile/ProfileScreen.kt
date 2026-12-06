package com.example.ui.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.Shop
import com.example.data.model.UserProfile
import com.example.localization.LocalStrings
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.LegalDocumentDialog
import com.example.ui.theme.LocalBookColors
import com.example.util.PdfAndCsvExporter
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    shop: Shop,
    userProfile: UserProfile?,
    currentLanguage: String,
    darkMode: Boolean,
    notificationsEnabled: Boolean,
    onEditShop: () -> Unit,
    onOpenReports: () -> Unit,
    onLanguageChange: (String) -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onExportBackup: suspend () -> Result<String>,
    onRestoreBackup: (String) -> Unit,
    onPostMessage: (String) -> Unit,
    onRequestDeletion: () -> Unit,
    onLogout: () -> Unit
) {
    val strings = LocalStrings.current
    val bookColors = LocalBookColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showTerms by remember { mutableStateOf(false) }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!content.isNullOrBlank()) {
                    onRestoreBackup(content)
                }
            } catch (e: Exception) {
                onPostMessage(e.localizedMessage ?: "Failed to read backup file")
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = strings.profileTitle,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (userProfile?.deletionRequested == true) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = bookColors.warningAmberContainer,
                    border = BorderStroke(1.dp, bookColors.warningAmber),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.deletionRequestedBanner,
                        style = MaterialTheme.typography.bodyMedium,
                        color = bookColors.warningAmber,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Shop & Owner Profile Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, bookColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val authUser = Firebase.auth.currentUser
                    val avatarUri = shop.logoUri?.takeIf { it.isNotBlank() }
                        ?: authUser?.photoUrl?.toString()
                    val linkedEmail = userProfile?.email?.takeIf { it.isNotBlank() } ?: authUser?.email
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!avatarUri.isNullOrBlank()) {
                            AsyncImage(
                                model = avatarUri,
                                contentDescription = shop.shopName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            InitialsAvatar(
                                name = shop.shopName,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(56.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(shop.shopName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("${shop.ownerName} • ${shop.mobileNumber}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!linkedEmail.isNullOrBlank()) {
                                Text(linkedEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                            Text("${shop.businessCategory} • ${shop.shopAddress}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!shop.gstNumber.isNullOrBlank()) {
                                Text("GSTIN: ${shop.gstNumber}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onEditShop,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_shop_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.updateShopDetails, style = MaterialTheme.typography.labelMedium)
                        }
                        Button(
                            onClick = onOpenReports,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_reports_button")
                        ) {
                            Icon(Icons.Rounded.Assessment, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.businessReports, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Preferences: Language, Dark Mode, Notifications
        item {
            Text(strings.preferencesSection, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, bookColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(strings.languageSetting, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = currentLanguage == "en",
                                onClick = { onLanguageChange("en") },
                                label = { Text(strings.englishLabel) },
                                modifier = Modifier.testTag("lang_en_chip")
                            )
                            FilterChip(
                                selected = currentLanguage == "hi",
                                onClick = { onLanguageChange("hi") },
                                label = { Text(strings.hindiLabel) },
                                modifier = Modifier.testTag("lang_hi_chip")
                            )
                        }
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(strings.darkModeSetting, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        }
                        Switch(
                            checked = darkMode,
                            onCheckedChange = onDarkModeChange,
                            modifier = Modifier.testTag("dark_mode_switch")
                        )
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(strings.notificationsSetting, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = onNotificationsChange,
                            modifier = Modifier.testTag("notifications_switch")
                        )
                    }
                }
            }
        }

        // Backup & Restore
        item {
            Text(strings.backupAndRestore, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, bookColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SettingsRow(
                        icon = Icons.Rounded.Backup,
                        title = strings.exportBackupJson,
                        onClick = {
                            scope.launch {
                                onExportBackup()
                                    .onSuccess { json ->
                                        val file = PdfAndCsvExporter.generateBackupJsonFile(context, json)
                                        PdfAndCsvExporter.shareFile(context, file, "application/json", strings.exportBackupJson)
                                    }
                                    .onFailure { err ->
                                        onPostMessage(err.localizedMessage ?: "Backup export failed")
                                    }
                            }
                        }
                    )
                    HorizontalDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Restore,
                        title = strings.restoreBackupJson,
                        onClick = { restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                    )
                }
            }
        }

        // Legal & Account
        item {
            Text(strings.legalAndAccountSection, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, bookColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SettingsRow(
                        icon = Icons.Rounded.PrivacyTip,
                        title = strings.privacyPolicy,
                        onClick = { showPrivacy = true }
                    )
                    HorizontalDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Description,
                        title = strings.termsAndConditions,
                        onClick = { showTerms = true }
                    )
                    HorizontalDivider()
                    SettingsRow(
                        icon = Icons.Rounded.DeleteForever,
                        title = strings.requestAccountDeletion,
                        tint = bookColors.warningAmber,
                        onClick = { showDeleteConfirm = true }
                    )
                    HorizontalDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Logout,
                        title = strings.logoutButton,
                        tint = bookColors.gaveRed,
                        onClick = { showLogoutConfirm = true }
                    )
                }
            }
        }
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text(strings.logoutButton, fontWeight = FontWeight.Bold) },
            text = { Text(strings.confirmLogoutMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirm = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = bookColors.gaveRed)
                ) {
                    Text(strings.logoutButton, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.requestAccountDeletion, fontWeight = FontWeight.Bold, color = bookColors.gaveRed) },
            text = { Text(strings.accountDeletionNotice) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onRequestDeletion()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = bookColors.gaveRed)
                ) {
                    Text(strings.confirm, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showPrivacy) LegalDocumentDialog(isPrivacyPolicy = true, onDismiss = { showPrivacy = false })
    if (showTerms) LegalDocumentDialog(isPrivacyPolicy = false, onDismiss = { showTerms = false })
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = if (tint == MaterialTheme.colorScheme.primary) MaterialTheme.colorScheme.onSurface else tint
        )
    }
}
