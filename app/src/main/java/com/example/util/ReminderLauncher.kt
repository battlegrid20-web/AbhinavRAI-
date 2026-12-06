package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.model.ReminderChannel

object ReminderLauncher {

    fun formatIndianPhoneForWhatsApp(mobile: String): String {
        val digits = mobile.filter { it.isDigit() }
        return when {
            digits.length == 10 -> "91$digits"
            digits.startsWith("91") && digits.length == 12 -> digits
            else -> digits
        }
    }

    fun launchReminderIntent(
        context: Context,
        channel: ReminderChannel,
        mobile: String,
        message: String
    ): Boolean {
        return try {
            when (channel) {
                ReminderChannel.WHATSAPP -> {
                    val waNumber = formatIndianPhoneForWhatsApp(mobile)
                    val uri = Uri.parse("https://wa.me/$waNumber?text=${Uri.encode(message)}")
                    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    true
                }
                ReminderChannel.SMS -> {
                    val uri = Uri.parse("smsto:${mobile.filter { it.isDigit() || it == '+' }}")
                    val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                        putExtra("sms_body", message)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    true
                }
                ReminderChannel.SHARE -> {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, message)
                    }
                    context.startActivity(Intent.createChooser(intent, "Send Payment Reminder"))
                    true
                }
            }
        } catch (_: Exception) {
            try {
                val fallback = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                }
                context.startActivity(Intent.createChooser(fallback, "Send Payment Reminder"))
                true
            } catch (_: Exception) {
                false
            }
        }
    }
}
