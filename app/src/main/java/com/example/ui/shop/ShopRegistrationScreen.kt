package com.example.ui.shop

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.Shop
import com.example.localization.LocalStrings
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.LanguageToggleChip
import com.example.ui.theme.LocalBookColors
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShopRegistrationScreen(
    existingShop: Shop? = null,
    currentLanguage: String,
    isSubmitting: Boolean,
    onLanguageChange: (String) -> Unit,
    onSaveShop: (
        shopName: String,
        ownerName: String,
        mobileNumber: String,
        shopAddress: String,
        businessCategory: String,
        gstNumber: String?,
        logoUri: String?
    ) -> Unit,
    onLogout: (() -> Unit)? = null
) {
    val strings = LocalStrings.current
    val bookColors = LocalBookColors.current
    val context = LocalContext.current
    val authUser = Firebase.auth.currentUser
    val googleEmail = authUser?.email.orEmpty()
    val googleName = remember(authUser?.displayName, googleEmail) {
        authUser?.displayName?.trim()?.takeIf { it.isNotEmpty() }
            ?: googleEmail.substringBefore('@')
                .replace('.', ' ')
                .replace('_', ' ')
                .split(' ')
                .filter { it.isNotBlank() }
                .joinToString(" ") { part ->
                    part.replaceFirstChar { ch -> ch.uppercase() }
                }
    }
    val suggestedStoreName = remember(googleName) {
        if (googleName.isNotBlank()) "$googleName Store" else ""
    }
    val googlePhoto = authUser?.photoUrl?.toString()

    var shopName by remember(existingShop, suggestedStoreName) {
        mutableStateOf(existingShop?.shopName ?: suggestedStoreName)
    }
    var ownerName by remember(existingShop, googleName) {
        mutableStateOf(existingShop?.ownerName ?: googleName)
    }
    var mobileNumber by remember(existingShop) {
        mutableStateOf(
            existingShop?.mobileNumber
                ?: authUser?.phoneNumber?.filter { it.isDigit() }?.takeLast(10).orEmpty()
        )
    }
    var shopAddress by remember(existingShop) { mutableStateOf(existingShop?.shopAddress ?: "") }
    var selectedCategory by remember(existingShop) {
        mutableStateOf(existingShop?.businessCategory ?: strings.shopCategories.first())
    }
    var gstNumber by remember(existingShop) { mutableStateOf(existingShop?.gstNumber ?: "") }
    var logoUri by remember(existingShop) { mutableStateOf(existingShop?.logoUri) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            logoUri = uri.toString()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(bookColors.heroGradientStart, bookColors.heroGradientEnd)
                        ),
                        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
                    )
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .align(Alignment.Center)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BrandLogoBadge(showTagline = false, lightOnDark = true)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LanguageToggleChip(
                                currentLanguage = currentLanguage,
                                onToggle = onLanguageChange,
                                lightOnDark = true
                            )
                            if (existingShop == null && onLogout != null) {
                                Spacer(modifier = Modifier.width(6.dp))
                                IconButton(
                                    onClick = onLogout,
                                    modifier = Modifier.testTag("shop_setup_logout_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = strings.logoutButton,
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (existingShop == null) strings.shopSetupTitle else strings.updateShopDetails,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.shopSetupSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                    if (googleName.isNotBlank() || googleEmail.isNotBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!googlePhoto.isNullOrBlank()) {
                                    AsyncImage(
                                        model = googlePhoto,
                                        contentDescription = googleName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    InitialsAvatar(
                                        name = googleName.ifBlank { googleEmail },
                                        containerColor = Color.White.copy(alpha = 0.24f),
                                        contentColor = Color.White,
                                        modifier = Modifier.size(40.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = googleName.ifBlank { strings.signedInGoogleAccountLabel },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (googleEmail.isNotBlank()) {
                                        Text(
                                            text = googleEmail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.86f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (shopName.isNotBlank()) {
                                        Text(
                                            text = shopName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.92f),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(20.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, bookColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Optional Shop Logo via Zero-Permission Photo Picker
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .padding(vertical = 6.dp)
                                .testTag("pick_shop_logo_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(64.dp)
                            ) {
                                if (!logoUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = logoUri,
                                        contentDescription = strings.pickShopLogo,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.AddAPhoto,
                                            contentDescription = strings.pickShopLogo,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = if (logoUri == null) strings.pickShopLogo else strings.changeShopLogo,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = strings.appBrandName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        OutlinedTextField(
                            value = shopName,
                            onValueChange = { shopName = it; validationError = null },
                            label = { Text(strings.shopNameLabel) },
                            leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shop_name_input")
                        )

                        OutlinedTextField(
                            value = ownerName,
                            onValueChange = { ownerName = it; validationError = null },
                            label = { Text(strings.ownerNameLabel) },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("owner_name_input")
                        )

                        OutlinedTextField(
                            value = mobileNumber,
                            onValueChange = { mobileNumber = it.filter { ch -> ch.isDigit() }.take(12); validationError = null },
                            label = { Text(strings.mobileNumberLabel) },
                            leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shop_mobile_input")
                        )

                        OutlinedTextField(
                            value = shopAddress,
                            onValueChange = { shopAddress = it; validationError = null },
                            label = { Text(strings.shopAddressLabel) },
                            leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                            maxLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shop_address_input")
                        )

                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Business,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.businessCategoryLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                strings.shopCategories.forEach { category ->
                                    FilterChip(
                                        selected = selectedCategory == category,
                                        onClick = { selectedCategory = category },
                                        label = { Text(category, style = MaterialTheme.typography.labelMedium) }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = gstNumber,
                            onValueChange = { gstNumber = it.uppercase().take(20) },
                            label = { Text(strings.gstNumberOptionalLabel) },
                            leadingIcon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (!validationError.isNullOrBlank()) {
                            Text(
                                text = validationError!!,
                                color = bookColors.gaveRed,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Button(
                            onClick = {
                                if (shopName.isBlank() || ownerName.isBlank() || mobileNumber.length < 6 || shopAddress.isBlank()) {
                                    validationError = strings.fillRequiredShopFields
                                    return@Button
                                }
                                onSaveShop(
                                    shopName,
                                    ownerName,
                                    mobileNumber,
                                    shopAddress,
                                    selectedCategory,
                                    gstNumber.takeIf { it.isNotBlank() },
                                    logoUri
                                )
                            },
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("save_shop_button")
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                            } else {
                                Text(
                                    text = if (existingShop == null) strings.saveShopAndContinue else strings.updateShopDetails,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
