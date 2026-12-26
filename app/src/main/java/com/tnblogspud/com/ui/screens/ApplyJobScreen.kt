package com.tnblogspud.com.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import android.util.Patterns
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tnblogspud.com.data.api.JobListing
import com.tnblogspud.com.ui.BlogspudViewModel
import com.tnblogspud.com.ui.components.AppHeader
import com.tnblogspud.com.ui.theme.WhatsAppGreen
import com.tnblogspud.com.util.RecruiterContactHelper

@Composable
fun ApplyJobScreen(
    jobId: Long,
    viewModel: BlogspudViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }

    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val jobsState by viewModel.jobsState.collectAsState()
    val employersState by viewModel.employersState.collectAsState()
    val applicationState by viewModel.applicationState.collectAsState()
    val appliedJobIds by viewModel.appliedJobIds.collectAsState()

    var resolvedJob by remember(jobId) { mutableStateOf(viewModel.getJobById(jobId)) }
    var isFetchingJob by remember(jobId) { mutableStateOf(resolvedJob == null) }

    LaunchedEffect(jobId) {
        viewModel.resetApplicationState()
        if (resolvedJob == null) {
            resolvedJob = viewModel.getJobById(jobId)
        }
        if (resolvedJob == null) {
            isFetchingJob = true
            viewModel.fetchJobById(jobId) { fetched ->
                resolvedJob = fetched
                isFetchingJob = false
            }
        } else {
            isFetchingJob = false
        }
    }

    val job: JobListing? = resolvedJob

    val recruiterPhone = remember(job, employersState.employers) {
        RecruiterContactHelper.getRecruiterPhone(job, employersState.employers)
    }

    val alreadyApplied = appliedJobIds.contains(jobId)

    val savedProfile = remember { viewModel.getSavedApplicantProfile() }
    val userAccount by viewModel.userAccount.collectAsState()

    var fullName by remember {
        mutableStateOf(
            if (userAccount.isLoggedIn && userAccount.name.isNotBlank()) userAccount.name
            else savedProfile.fullName
        )
    }
    var email by remember {
        mutableStateOf(
            if (userAccount.isLoggedIn && userAccount.email.isNotBlank()) userAccount.email
            else savedProfile.email
        )
    }
    var phone by remember {
        mutableStateOf(
            if (userAccount.isLoggedIn && userAccount.phone.isNotBlank()) userAccount.phone
            else savedProfile.phone
        )
    }
    var experience by remember {
        mutableStateOf(
            if (userAccount.isLoggedIn && userAccount.experience.isNotBlank()) userAccount.experience
            else savedProfile.experience
        )
    }
    var expectedSalary by remember { mutableStateOf("") }
    var resumeUrl by remember { mutableStateOf(savedProfile.resumeUrl) }
    var coverMessage by remember { mutableStateOf("") }
    var immediateJoiner by remember { mutableStateOf(true) }

    var localError by remember { mutableStateOf<String?>(null) }
    var submitSuccess by remember { mutableStateOf(alreadyApplied) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppHeader(
            title = "APPLY FOR JOB",
            subtitle = job?.title ?: "Vacancy #$jobId",
            onBackClick = onBackClick,
            showJobsBadge = true,
            badgeText = "APPLICATION",
            showLogo = false
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            if (isFetchingJob) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                }
            }
            // Target Job Overview Card
            if (job != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(8.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = job.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Business,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = job.companyName,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = " • ${job.location}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Salary: ${com.tnblogspud.com.data.api.WpParserUtils.formatSalaryToRupees(job.salary)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = WhatsAppGreen
                            )
                            if (job.jobType.isNotBlank()) {
                                Text(
                                    text = "Type: ${job.jobType}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            if (submitSuccess || (applicationState.isSuccess && applicationState.submittedJobId == jobId)) {
                // Success banner
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("apply_success_card"),
                    colors = CardDefaults.cardColors(
                        containerColor = WhatsAppGreen.copy(alpha = 0.12f)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = WhatsAppGreen,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Application Submitted!",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Your application was recorded on BlogSpud Job Portal. The employer has been notified.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Dynamic Recruiter WhatsApp connect
                        if (recruiterPhone != null) {
                            Button(
                                onClick = {
                                    val company = job?.companyName?.ifBlank { "Hiring Team" } ?: "Hiring Team"
                                    val text = "Hello $company, I have submitted my application for '${job?.title ?: "Job #$jobId"}' (Applicant: $fullName, Phone: $phone). Please review my profile."
                                    RecruiterContactHelper.openWhatsAppChat(context, recruiterPhone, text)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("confirm_whatsapp_hr_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Chat,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Confirm via WhatsApp HR ($recruiterPhone)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        } else {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recruiter_unavailable_card"),
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = RecruiterContactHelper.RECRUITER_UNAVAILABLE_MESSAGE,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = onBackClick,
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("Back to Jobs")
                        }
                    }
                }
            } else {
                // Application Form Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Candidate Details",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Fill in your profile details to submit directly to the employer.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text("Full Name *") },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("apply_input_name")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email Address *") },
                            leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier.fillMaxWidth().testTag("apply_input_email")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Mobile Number (+91) *") },
                            leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth().testTag("apply_input_phone")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = experience,
                            onValueChange = { experience = it },
                            label = { Text("Total Experience (e.g. 3 Years) *") },
                            leadingIcon = { Icon(Icons.Filled.Work, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("apply_input_exp")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = expectedSalary,
                            onValueChange = { expectedSalary = it },
                            label = { Text("Expected Salary in ₹ INR (Optional)") },
                            leadingIcon = { Icon(Icons.Filled.CurrencyRupee, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("apply_input_salary")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = resumeUrl,
                            onValueChange = { resumeUrl = it },
                            label = { Text("Resume Link (Google Drive / LinkedIn / PDF)") },
                            leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("apply_input_resume")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = coverMessage,
                            onValueChange = { coverMessage = it },
                            label = { Text("Cover Note / Key Strengths (Optional)") },
                            leadingIcon = { Icon(Icons.Filled.Message, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("apply_input_message")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = immediateJoiner,
                                onCheckedChange = { immediateJoiner = it },
                                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Available to join immediately",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (localError != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = localError ?: "",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        if (applicationState.errorMessage != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = applicationState.errorMessage ?: "",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                val trimmedName = fullName.trim()
                                val trimmedEmail = email.trim()
                                val trimmedResumeUrl = resumeUrl.trim()
                                val phoneDigits = phone.filter { it.isDigit() }
                                val isResumeUrlValid = trimmedResumeUrl.isBlank() ||
                                    trimmedResumeUrl.startsWith("https://", ignoreCase = true) ||
                                    trimmedResumeUrl.startsWith("http://", ignoreCase = true)
                                when {
                                    trimmedName.isBlank() || trimmedEmail.isBlank() || phone.isBlank() -> {
                                        localError = "Please complete all required fields (*)."
                                    }
                                    !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() -> {
                                        localError = "Please enter a valid email address."
                                    }
                                    phoneDigits.length < 10 -> {
                                        localError = "Please enter a valid 10-digit mobile number."
                                    }
                                    !isResumeUrlValid -> {
                                        localError = "Resume link must start with https:// or http://."
                                    }
                                    job == null -> {
                                        localError = "Job details could not be loaded. Please go back and try again."
                                    }
                                    else -> {
                                        localError = null
                                        val fullMsg = buildString {
                                            if (expectedSalary.isNotBlank()) append("Expected Salary: ₹$expectedSalary. ")
                                            if (immediateJoiner) append("Immediate Joiner. ")
                                            if (coverMessage.isNotBlank()) append("Note: $coverMessage")
                                        }
                                        viewModel.submitJobApplication(
                                            job = job,
                                            fullName = trimmedName,
                                            email = trimmedEmail,
                                            phone = phone.trim(),
                                            experience = experience,
                                            message = fullMsg,
                                            resumeUrl = trimmedResumeUrl
                                        ) { success, _ ->
                                            if (success) {
                                                submitSuccess = true
                                                Toast.makeText(context, "Application submitted successfully!", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    }
                                }
                            },
                            enabled = !applicationState.isSubmitting && !isFetchingJob,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_submit_job_application"),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            if (applicationState.isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Submitting to BlogSpud...")
                            } else {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Submit Application", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
