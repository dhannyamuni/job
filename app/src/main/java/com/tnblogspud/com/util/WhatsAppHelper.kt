package com.tnblogspud.com.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.net.URLEncoder

/**
 * Utility for opening WhatsApp with pre-filled job posting enquiry template.
 *
 * WhatsApp behavior:
 * - Uses official WhatsApp deep-link method: whatsapp://send?phone=...&text=...
 * - Opens WhatsApp if installed.
 * - If WhatsApp is not installed, falls back to the official WhatsApp web/browser experience:
 *   https://api.whatsapp.com/send?phone=...&text=...
 * - Properly URL-encodes the pre-filled message.
 * - Does NOT automatically send the message; opens WhatsApp chat with the text in the input field
 *   so the user can review and edit before pressing Send.
 */
object WhatsAppHelper {
    const val WHATSAPP_PHONE_DISPLAY = "+91 6381111958"
    const val WHATSAPP_PHONE_CLEAN = "916381111958"

    /**
     * Exact required template format:
     *
     * Hire :
     *
     * Company Name & Location:
     * Job Role:
     * Salary:
     * Experience:
     * Contact Number:
     * Email Address:
     */
    val JOB_POSTING_TEMPLATE: String = buildString {
        appendLine("Hire :")
        appendLine()
        appendLine("Company Name & Location:")
        appendLine("Job Role:")
        appendLine("Salary:")
        appendLine("Experience:")
        appendLine("Contact Number:")
        append("Email Address:")
    }

    /**
     * Opens WhatsApp with +91 6381111958 and the pre-filled job enquiry message.
     */
    fun openWhatsAppForJobPosting(
        context: Context,
        phoneNumber: String = WHATSAPP_PHONE_CLEAN,
        message: String = JOB_POSTING_TEMPLATE
    ) {
        val sanitizedPhone = RecruiterContactHelper.formatToInternationalWhatsAppNumber(phoneNumber)
        if (sanitizedPhone == null) {
            Toast.makeText(context, "Invalid WhatsApp contact number", Toast.LENGTH_SHORT).show()
            return
        }

        val encodedText = try {
            URLEncoder.encode(message, "UTF-8").replace("+", "%20")
        } catch (e: Exception) {
            Uri.encode(message)
        }

        // 1. Try WhatsApp direct deep link
        val deepLinkUri = Uri.parse("whatsapp://send?phone=$sanitizedPhone&text=$encodedText")
        val appIntent = Intent(Intent.ACTION_VIEW, deepLinkUri).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

        val pm = context.packageManager
        val isResolvable = try {
            appIntent.resolveActivity(pm) != null
        } catch (_: Exception) {
            false
        }

        if (isResolvable) {
            try {
                context.startActivity(appIntent)
                return
            } catch (_: Exception) {
                // Fallback to web if intent launch fails
            }
        }

        // 2. Official WhatsApp Web / Universal Link fallback
        val webUri = Uri.parse("https://api.whatsapp.com/send?phone=$sanitizedPhone&text=$encodedText")
        val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

        try {
            context.startActivity(webIntent)
        } catch (browserEx: Exception) {
            // 3. Alternate wa.me short link fallback
            try {
                val waMeUri = Uri.parse("https://wa.me/$sanitizedPhone?text=$encodedText")
                val waMeIntent = Intent(Intent.ACTION_VIEW, waMeUri).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(waMeIntent)
            } catch (_: Exception) {
                Toast.makeText(context, "Unable to open WhatsApp or web browser", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * Opens WhatsApp to subscribe to job alerts for vacancies in Tamil Nadu & Tiruppur.
     */
    fun openWhatsAppForJobAlerts(
        context: Context,
        categoryOrRole: String = "Tamil Nadu & Tiruppur Vacancies"
    ) {
        val alertMessage = "Hello BlogSpud,\n\nPlease subscribe me to instant WhatsApp Job Alerts for $categoryOrRole.\n\nThank you!"
        openWhatsAppForJobPosting(context, WHATSAPP_PHONE_CLEAN, alertMessage)
    }
}

