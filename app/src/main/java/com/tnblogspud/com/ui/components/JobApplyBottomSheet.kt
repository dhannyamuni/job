package com.tnblogspud.com.ui.components

import android.app.Activity
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.util.Patterns
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tnblogspud.com.data.api.JobListing
import com.tnblogspud.com.ui.BlogspudViewModel
import com.tnblogspud.com.util.InterstitialAdHelper
import com.tnblogspud.com.util.RewardedAdHelper
import com.tnblogspud.com.util.WhatsAppHelper

/**
 * Modern Material 3 Job Application Bottom Sheet.
 * Directly connects with WordPress (`blogspud.com`) to submit candidate details,
 * provides persistent local auto-fill, and supports direct HR contact.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobApplyBottomSheet(
    job: JobListing,
    viewModel: BlogspudViewModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity ?: (context as? ContextWrapper)?.baseContext as? Activity
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val appState by viewModel.applicationState.collectAsStateWithLifecycle()
    val isJobAlreadyApplied = viewModel.isJobApplied(job.id)

    val savedProfile = remember { viewModel.getSavedApplicantProfile() }

    var fullName by remember { mutableStateOf(savedProfile.fullName) }
    var email by remember { mutableStateOf(savedProfile.email) }
    var phone by remember { mutableStateOf(savedProfile.phone) }
    var experience by remember { mutableStateOf(savedProfile.experience) }
    var resumeUrl by remember { mutableStateOf(savedProfile.resumeUrl) }
    var coverNote by remember { mutableStateOf("") }
    var agreeToTerms by remember { mutableStateOf(true) }

    var isVipPriorityEarned by remember { mutableStateOf(false) }
    var showRewardedConfirmDialog by remember { mutableStateOf(false) }

    var nameError by remember { mutableStateOf(false) }
    var emailError by remember { mutableStateOf(false) }
    var phoneError by remember { mutableStateOf(false) }

    var submissionSuccess by remember { mutableStateOf(false) }
    var submissionSuccessMsg by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.resetApplicationState()
        RewardedAdHelper.preload(context)
        activity?.let { InterstitialAdHelper.preload(it) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier.imePadding(),
        dragHandle = {
            Surface(
                modifier = Modifier.padding(top = 10.dp, bottom = 6.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(0.dp)
            ) {
                Box(modifier = Modifier.size(width = 36.dp, height = 4.dp))
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .navigationBarsPadding()
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Apply for Job",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Direct application to ${if (job.companyName.isNotBlank()) job.companyName else "Hiring Team"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_apply_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Job Summary Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(0.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = job.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (job.companyName.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Business,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = job.companyName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (job.location.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = job.location,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Already Applied Notice
            if (isJobAlreadyApplied && !submissionSuccess) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(0.dp),
                    color = Color(0xFFE8F5E9),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF81C784))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "You have already applied for this job via BlogSpud. You can update and resubmit if desired.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF1B5E20)
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Submission Success State View
            if (submissionSuccess) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE8F5E9)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Success",
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(48.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Application Submitted",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = submissionSuccessMsg.ifBlank { "Your application has been successfully submitted." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Structured Verification Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(0.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF2E7D32),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Application Confirmation",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF1B5E20)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "• Job ID: #${job.id} - ${job.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (job.companyName.isNotBlank()) {
                                Text(
                                    text = "• Linked Employer: ${job.companyName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "• Candidate: $fullName ($email, $phone)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isVipPriorityEarned) {
                                Text(
                                    text = "• Priority Review: ⭐ VIP FAST-TRACK BADGE ATTACHED",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF2E7D32)
                                )
                            }
                            Text(
                                text = "• Status: Saved & Linked in Employer Dashboard",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(0.dp),
                        color = Color(0xFFE8F5E9),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF81C784))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = null,
                                    tint = Color(0xFF2E7D32),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Employer & Candidate Notifications:",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF1B5E20)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "1. The employer can view your application directly from their BlogSpud dashboard under Job Applicants.\n2. A notification has been sent to the employer.\n3. An application confirmation notification has been dispatched to $email.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF2E7D32)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            viewModel.resetApplicationState()
                            InterstitialAdHelper.onActionCompleted(activity) {
                                onDismiss()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("application_done_button"),
                        shape = RoundedCornerShape(0.dp)
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                // Application Form Fields

                // 1. Full Name
                OutlinedTextField(
                    value = fullName,
                    onValueChange = {
                        fullName = it
                        if (it.isNotBlank()) nameError = false
                    },
                    label = { Text("Full Name *") },
                    placeholder = { Text("Enter your full name") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = if (nameError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    },
                    isError = nameError,
                    supportingText = {
                        if (nameError) {
                            Text("Please enter your name", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("applicant_name_field"),
                    shape = RoundedCornerShape(0.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                // 2. Email Address
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        if (Patterns.EMAIL_ADDRESS.matcher(it.trim()).matches()) emailError = false
                    },
                    label = { Text("Email Address *") },
                    placeholder = { Text("example@gmail.com") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Email,
                            contentDescription = null,
                            tint = if (emailError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    },
                    isError = emailError,
                    supportingText = {
                        if (emailError) {
                            Text("Please enter a valid email address", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("applicant_email_field"),
                    shape = RoundedCornerShape(0.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                // 3. Phone Number
                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it
                        if (it.trim().length >= 10) phoneError = false
                    },
                    label = { Text("Phone Number *") },
                    placeholder = { Text("9876543210") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Phone,
                            contentDescription = null,
                            tint = if (phoneError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    },
                    isError = phoneError,
                    supportingText = {
                        if (phoneError) {
                            Text("Please enter a valid 10-digit phone number", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("applicant_phone_field"),
                    shape = RoundedCornerShape(0.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                // 4. Qualification / Experience
                OutlinedTextField(
                    value = experience,
                    onValueChange = { experience = it },
                    label = { Text("Experience / Qualification (Optional)") },
                    placeholder = { Text("e.g. 2 Years Experience, B.Com") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Work,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("applicant_experience_field"),
                    shape = RoundedCornerShape(0.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 5. Resume / Portfolio Link
                OutlinedTextField(
                    value = resumeUrl,
                    onValueChange = { resumeUrl = it },
                    label = { Text("Resume / Portfolio Link (Optional)") },
                    placeholder = { Text("Google Drive link or portfolio URL") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Link,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("applicant_resume_field"),
                    shape = RoundedCornerShape(0.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 6. Cover Note / Message
                OutlinedTextField(
                    value = coverNote,
                    onValueChange = { coverNote = it },
                    label = { Text("Message to Employer (Optional)") },
                    placeholder = { Text("Why are you a great fit for this job?") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("applicant_note_field"),
                    shape = RoundedCornerShape(0.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Terms Checkbox
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(0.dp))
                        .clickable { agreeToTerms = !agreeToTerms }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = agreeToTerms,
                        onCheckedChange = { agreeToTerms = it },
                        modifier = Modifier.testTag("applicant_terms_checkbox")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "I confirm my application details and agree to submit this application.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Terms & Conditions and Privacy Policy links
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 48.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Terms & Conditions",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.primary,
                            textDecoration = TextDecoration.Underline
                        ),
                        modifier = Modifier
                            .clickable {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://blogspud.com/terms/"))
                                    context.startActivity(intent)
                                } catch (_: Exception) {}
                            }
                            .testTag("terms_link_in_apply")
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Privacy Policy",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.primary,
                            textDecoration = TextDecoration.Underline
                        ),
                        modifier = Modifier
                            .clickable {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://blogspud.com/privacy-policy/"))
                                    context.startActivity(intent)
                                } catch (_: Exception) {}
                            }
                            .testTag("privacy_link_in_apply")
                    )
                }

                // Error Banner from Server
                appState.errorMessage?.let { error ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(0.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Optional VIP Fast-Track HR Priority Application Feature (Google AdMob Rewarded Video)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rewarded_vip_priority_card"),
                    shape = RoundedCornerShape(0.dp),
                    color = if (isVipPriorityEarned) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isVipPriorityEarned) Color(0xFF81C784) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isVipPriorityEarned) Icons.Filled.CheckCircle else Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = if (isVipPriorityEarned) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isVipPriorityEarned) "VIP Fast-Track Priority Active" else "Fast-Track HR Priority (Optional)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isVipPriorityEarned) Color(0xFF1B5E20) else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (isVipPriorityEarned) {
                                Surface(
                                    shape = RoundedCornerShape(0.dp),
                                    color = Color(0xFF2E7D32)
                                ) {
                                    Text(
                                        text = "UNLOCKED",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isVipPriorityEarned)
                                "Your application will be marked with a VIP Fast-Track review priority badge for the employer's HR team."
                            else
                                "Watch a short sponsor video to unlock a VIP Priority badge for your application. Ordinary submission remains 100% free.",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = if (isVipPriorityEarned) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!isVipPriorityEarned) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { showRewardedConfirmDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .testTag("unlock_vip_priority_button"),
                                shape = RoundedCornerShape(0.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Unlock VIP Priority (Watch Video)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                }

                // Rewarded Ad Confirmation Dialog
                if (showRewardedConfirmDialog) {
                    AlertDialog(
                        onDismissRequest = { showRewardedConfirmDialog = false },
                        title = {
                            Text(
                                text = "Unlock VIP Priority Review?",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Text(
                                text = "Watch a short sponsored video to unlock a VIP Priority Review badge for your application to ${if (job.companyName.isNotBlank()) job.companyName else "the hiring team"}.\n\nThis optional perk highlights your submission in the employer's applicant pool. You choose whether to watch."
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showRewardedConfirmDialog = false
                                    RewardedAdHelper.showRewardedAd(
                                        activity = activity,
                                        onRewardEarned = {
                                            isVipPriorityEarned = true
                                            Toast.makeText(context, "VIP Priority Review Badge Unlocked!", Toast.LENGTH_LONG).show()
                                        },
                                        onAdDismissed = {
                                            // Video dismissed
                                        },
                                        onAdFailed = { error ->
                                            Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                },
                                shape = RoundedCornerShape(0.dp)
                            ) {
                                Text("Watch Video")
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = { showRewardedConfirmDialog = false },
                                shape = RoundedCornerShape(0.dp)
                            ) {
                                Text("Cancel")
                            }
                        },
                        shape = RoundedCornerShape(0.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Primary CTA: Send Application to Employer
                Button(
                    onClick = {
                        val validName = fullName.trim().isNotBlank()
                        val validEmail = email.trim().isNotBlank() && Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
                        val validPhone = phone.trim().length >= 10

                        nameError = !validName
                        emailError = !validEmail
                        phoneError = !validPhone

                        if (!agreeToTerms) {
                            Toast.makeText(context, "Please agree to the terms to proceed.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        if (validName && validEmail && validPhone) {
                            val finalMessage = if (isVipPriorityEarned) {
                                "[⭐ VIP FAST-TRACK HR PRIORITY APPLICANT]\n\n" + (coverNote.ifBlank { "Priority HR review requested." })
                            } else {
                                coverNote
                            }
                            viewModel.submitJobApplication(
                                job = job,
                                fullName = fullName,
                                email = email,
                                phone = phone,
                                experience = experience,
                                message = finalMessage,
                                resumeUrl = resumeUrl
                            ) { success, msg ->
                                if (success) {
                                    submissionSuccess = true
                                    submissionSuccessMsg = msg ?: "Application submitted successfully!"
                                }
                            }
                        }
                    },
                    enabled = !appState.isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("submit_application_button"),
                    shape = RoundedCornerShape(0.dp)
                ) {
                    if (appState.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Submitting Application…", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isJobAlreadyApplied) "Update & Resubmit" else "Apply Now",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
