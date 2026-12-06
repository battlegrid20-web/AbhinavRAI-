package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.localization.LocalStrings

@Composable
fun BrandLogoBadge(
    modifier: Modifier = Modifier,
    showTagline: Boolean = true,
    lightOnDark: Boolean = false
) {
    val strings = LocalStrings.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            shadowElevation = 4.dp,
            modifier = Modifier.size(48.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_launcher_mark),
                contentDescription = strings.appBrandName,
                contentScale = ContentScale.Crop
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = strings.appBrandName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (lightOnDark) Color.White else MaterialTheme.colorScheme.primary
            )
            if (showTagline) {
                Text(
                    text = strings.tagline,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (lightOnDark) Color.White.copy(alpha = 0.85f)
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun LanguageToggleChip(
    currentLanguage: String,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
    lightOnDark: Boolean = false
) {
    val strings = LocalStrings.current
    val nextLang = if (currentLanguage == "hi") "en" else "hi"
    Surface(
        shape = RoundedCornerShape(50),
        color = if (lightOnDark) Color.White.copy(alpha = 0.18f) else MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(
            1.dp,
            if (lightOnDark) Color.White.copy(alpha = 0.35f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
        ),
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable { onToggle(nextLang) }
            .testTag("language_toggle_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = strings.languageSetting,
                tint = if (lightOnDark) Color.White else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (currentLanguage == "hi") "हिंदी / EN" else "EN / हिंदी",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (lightOnDark) Color.White else MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_khata),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(136.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun InitialsAvatar(
    name: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    val initials = name.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "B" }

    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = contentColor
        )
    }
}

@Composable
fun LegalDocumentDialog(
    isPrivacyPolicy: Boolean,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val title = if (isPrivacyPolicy) strings.privacyPolicy else strings.termsAndConditions
    val body = if (strings.languageCode == "hi") {
        if (isPrivacyPolicy) {
            """
            BOOK DIGITAL WORK आपकी दुकान के डेटा की गोपनीयता का सम्मान करता है।
            
            1. डेटा अलगाव: प्रत्येक दुकान का खाता, ग्राहक, उधार प्रविष्टियां, इन्वेंटरी और बिल आपके प्रमाणित खाते (Firebase UID) से सुरक्षित रूप से अलग रखे जाते हैं।
            2. संवेदनशील जानकारी: ऐप कभी भी पासवर्ड या OTP कोड Firestore में सेव नहीं करता है।
            3. रिमाइंडर और शेयरिंग: WhatsApp/SMS रिमाइंडर केवल आपकी अनुमति और पूर्वावलोकन के बाद ही आपके डिवाइस के ऐप से खोले जाते हैं।
            4. बैकअप और हटाना: आप अपना JSON बैकअप निर्यात कर सकते हैं या प्रोफ़ाइल सेटिंग्स से खाता हटाने का अनुरोध कर सकते हैं।
            """.trimIndent()
        } else {
            """
            BOOK DIGITAL WORK का उपयोग करने के लिए शर्तें:
            
            1. खाता जिम्मेदारी: व्यापारी अपने उधार, ग्राहक विवरण, इन्वेंटरी और GST बिलों की सटीकता के लिए स्वयं जिम्मेदार हैं।
            2. वित्तीय ऑडिट: पारदर्शिता के लिए, उधार प्रविष्टियां चुपचाप डिलीट नहीं की जातीं; सुधार के लिए रिवर्सल/समायोजन का उपयोग करें।
            3. संदेश भेजना: रिमाइंडर भेजने की डिलीवरी आपके मोबाइल नेटवर्क या WhatsApp ऐप पर निर्भर करती है।
            """.trimIndent()
        }
    } else {
        if (isPrivacyPolicy) {
            """
            BOOK DIGITAL WORK respects your business and customer financial privacy.
            
            1. Shop Data Isolation: Your shop profile, customers, Udhar ledger, inventory, invoices, and reports are strictly scoped to your authenticated Firebase account.
            2. Credential Safety: Passwords, OTP codes, and payment credentials are never stored in Firestore.
            3. Reminders & Exports: WhatsApp/SMS reminders and PDF/CSV exports only launch after you review and confirm them.
            4. Data Control: You can export a full JSON backup or submit an account deletion request anytime in Profile Settings.
            """.trimIndent()
        } else {
            """
            Terms & Conditions for BOOK DIGITAL WORK:
            
            1. Merchant Responsibility: You are responsible for verifying customer balances, GST rates, and invoice accuracy before issuing bills.
            2. Audit Integrity: Financial Udhar transactions cannot be silently deleted; reversals create an official audit entry.
            3. Messaging Apps: Payment reminders open your device's SMS or WhatsApp app for final review and sending.
            """.trimIndent()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(body, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close)
            }
        }
    )
}
