package com.example.ui.reminders

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Customer
import com.example.data.model.ReminderChannel
import com.example.localization.LocalStrings
import com.example.ui.theme.LocalBookColors
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import com.example.util.ReminderLauncher

@Composable
fun ReminderPreviewDialog(
    customer: Customer,
    onDismiss: () -> Unit,
    onConfirmLaunched: (ReminderChannel, String) -> Unit
) {
    val strings = LocalStrings.current
    val bookColors = LocalBookColors.current
    val context = LocalContext.current

    val pendingPaise = customer.netBalancePaise.coerceAtLeast(0L)
    val amountFormatted = CurrencyUtils.formatPaise(pendingPaise, includeSymbol = false)
    var selectedChannel by remember { mutableStateOf(ReminderChannel.WHATSAPP) }
    var message by remember(customer.id, strings.languageCode) {
        mutableStateOf(strings.defaultReminderMessage(amountFormatted))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.previewAndConfirm,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "${customer.name} (${customer.mobileNumber})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${strings.pendingAmountLabel}: ${CurrencyUtils.formatPaise(pendingPaise)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = bookColors.gaveRed
                        )
                        if (customer.dueDateMillis != null) {
                            Text(
                                text = "${strings.dueDateOptionalLabel}: ${DateUtils.formatDate(customer.dueDateMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedChannel == ReminderChannel.WHATSAPP,
                        onClick = { selectedChannel = ReminderChannel.WHATSAPP },
                        label = { Text("WhatsApp") },
                        leadingIcon = { Icon(Icons.Rounded.Chat, contentDescription = null) }
                    )
                    FilterChip(
                        selected = selectedChannel == ReminderChannel.SMS,
                        onClick = { selectedChannel = ReminderChannel.SMS },
                        label = { Text("SMS") },
                        leadingIcon = { Icon(Icons.Rounded.Sms, contentDescription = null) }
                    )
                    FilterChip(
                        selected = selectedChannel == ReminderChannel.SHARE,
                        onClick = { selectedChannel = ReminderChannel.SHARE },
                        label = { Text("Share") },
                        leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) }
                    )
                }

                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(1000) },
                    label = { Text(strings.reminderMessageLabel) },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reminder_message_input")
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bookColors.warningAmberContainer,
                    border = BorderStroke(1.dp, bookColors.warningAmber.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.reminderLaunchDisclaimer,
                        style = MaterialTheme.typography.bodySmall,
                        color = bookColors.warningAmber,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pendingPaise > 0L && message.isNotBlank()) {
                        val launched = ReminderLauncher.launchReminderIntent(
                            context = context,
                            channel = selectedChannel,
                            mobile = customer.mobileNumber,
                            message = message
                        )
                        if (launched) {
                            onConfirmLaunched(selectedChannel, message)
                        }
                    }
                },
                enabled = pendingPaise > 0L && message.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("confirm_send_reminder_button")
            ) {
                Text(strings.confirmAndSend)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
