package com.tnblogspud.com.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.tnblogspud.com.data.api.Employer
import com.tnblogspud.com.data.api.JobListing

/**
 * Single source of truth for recruiter and interview contact information in BlogSpud Jobs.
 *
 * Resolves contact numbers dynamically from:
 * 1. The selected job listing's contact phone (top priority)
 * 2. Associated employer profile phone (fallback when job phone is blank)
 *
 * Formats phone numbers into standard international format for WhatsApp and direct dial,
 * validating them properly and strictly guarding against hardcoded or administrative fallbacks.
 */
object RecruiterContactHelper {

    const val RECRUITER_UNAVAILABLE_MESSAGE = "Recruiter contact number is currently unavailable."

    /**
     * Resolves the recruiter phone number for a given job.
     * Checks the job's contactPhone first, then falls back to employer profile phone if needed.
     * Returns null if no valid recruiter phone number exists.
     */
    fun getRecruiterPhone(job: JobListing?, employers: List<Employer> = emptyList()): String? {
        if (job == null) return null

        val directPhone = job.contactPhone.trim()
        if (directPhone.isNotBlank() && directPhone.any { it.isDigit() }) {
            return directPhone
        }

        // Check employer profile linked to this job by ID
        if (job.employerId.isNotBlank()) {
            val matchingEmployer = employers.firstOrNull { it.id.toString() == job.employerId }
            val empPhone = matchingEmployer?.phone?.trim()
            if (!empPhone.isNullOrBlank() && empPhone.any { it.isDigit() }) {
                return empPhone
            }
        }

        // Check employer profile linked to this job by Company Name
        if (job.companyName.isNotBlank()) {
            val matchingByName = employers.firstOrNull { it.name.equals(job.companyName, ignoreCase = true) }
            val empPhone = matchingByName?.phone?.trim()
            if (!empPhone.isNullOrBlank() && empPhone.any { it.isDigit() }) {
                return empPhone
            }
        }

        return null
    }

    /**
     * Formats a phone number for international WhatsApp deep linking.
     *
     * Rules:
     * - Strips all non-digit characters.
     * - Validates minimum length of 10 digits.
     * - If original number starts with '+', returns pure digits.
     * - If 10 digits (standard Indian mobile), prefixes '91'.
     * - If 11 digits starting with '0', strips '0' and prefixes '91'.
     * - If 12 digits starting with '91', keeps as is.
     * - If invalid (< 10 digits), returns null.
     */
    fun formatToInternationalWhatsAppNumber(rawPhone: String?): String? {
        if (rawPhone.isNullOrBlank()) return null

        val trimmed = rawPhone.trim()
        val digitsOnly = trimmed.filter { it.isDigit() }

        if (digitsOnly.length < 10) return null

        return when {
            trimmed.startsWith("+") -> digitsOnly
            digitsOnly.length == 10 -> "91$digitsOnly"
            digitsOnly.length == 11 && digitsOnly.startsWith("0") -> "91${digitsOnly.substring(1)}"
            digitsOnly.length == 12 && digitsOnly.startsWith("91") -> digitsOnly
            else -> digitsOnly
        }
    }

    /**
     * Cleans phone number for Android tel: dialer URI.
     */
    fun cleanPhoneForDialer(rawPhone: String?): String? {
        if (rawPhone.isNullOrBlank()) return null
        val cleaned = rawPhone.replace(Regex("[^0-9+]"), "").trim()
        return cleaned.ifBlank { null }
    }

    /**
     * Generates a validated WhatsApp deep link URL for the recruiter.
     * Returns null if the recruiter phone is unavailable or invalid.
     */
    fun buildWhatsAppUrl(
        recruiterPhone: String?,
        messageText: String
    ): String? {
        val cleanNumber = formatToInternationalWhatsAppNumber(recruiterPhone) ?: return null
        val encodedMessage = Uri.encode(messageText)
        return "https://api.whatsapp.com/send?phone=$cleanNumber&text=$encodedMessage"
    }

    /**
     * Launches WhatsApp with the recruiter's conversation.
     * If recruiter phone is invalid/unavailable, shows a Toast and does NOT redirect.
     */
    fun openWhatsAppChat(
        context: Context,
        recruiterPhone: String?,
        messageText: String
    ): Boolean {
        val url = buildWhatsAppUrl(recruiterPhone, messageText)
        if (url == null) {
            Toast.makeText(context, RECRUITER_UNAVAILABLE_MESSAGE, Toast.LENGTH_SHORT).show()
            return false
        }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to launch WhatsApp on this device.", Toast.LENGTH_SHORT).show()
            false
        }
    }
}
