package com.tnblogspud.com.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.tnblogspud.com.data.api.JobListing
import com.tnblogspud.com.ui.BlogspudViewModel
import com.tnblogspud.com.ui.theme.TagCategory
import com.tnblogspud.com.ui.theme.TagJobType
import com.tnblogspud.com.ui.theme.TagSalary
import com.tnblogspud.com.ui.theme.WhatsAppGreen
import com.tnblogspud.com.ui.components.AdMobNativeAdView
import com.tnblogspud.com.ui.components.AppHeader
import com.tnblogspud.com.ui.components.HtmlContentView
import com.tnblogspud.com.ui.components.JobApplyBottomSheet
import com.tnblogspud.com.ui.components.WhatsAppHeaderIconButton
import com.tnblogspud.com.ui.components.WhatsAppJobPostBanner
import com.tnblogspud.com.util.AdMobConfig
import com.tnblogspud.com.util.RecruiterContactHelper

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun JobDetailScreen(
    jobId: Long,
    viewModel: BlogspudViewModel,
    onBackClick: () -> Unit,
    onNavigateToApply: ((Long) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val jobsState by viewModel.jobsState.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()

    var resolvedJob by remember(jobId) { mutableStateOf(viewModel.getJobById(jobId)) }
    var isFetchingJob by remember(jobId) { mutableStateOf(resolvedJob == null) }

    LaunchedEffect(jobId) {
        if (resolvedJob == null) {
            resolvedJob = viewModel.getJobById(jobId)
        }
        val current = resolvedJob
        if (current == null || current.contentHtml.isBlank()) {
            isFetchingJob = current == null
            viewModel.fetchJobById(jobId) { fetched ->
                if (fetched != null) {
                    resolvedJob = fetched
                }
                isFetchingJob = false
            }
        }
    }

    val job = resolvedJob
    val employersState by viewModel.employersState.collectAsStateWithLifecycle()
    val recruiterPhone = remember(job, employersState.employers) {
        RecruiterContactHelper.getRecruiterPhone(job, employersState.employers)
    }
    val isBookmarked = job?.let { viewModel.isBookmarked(it.id, "JOB", bookmarks) } ?: false
    val isApplied = job?.let { viewModel.isJobApplied(it.id) } ?: false
    var showApplyBottomSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            AppHeader(
                title = "Job Details",
                subtitle = job?.title?.ifBlank { "Tiruppur Jobs" } ?: "Tiruppur Jobs",
                showJobsBadge = false,
                showThemeToggle = false,
                showLogo = false,
                onBackClick = onBackClick,
                backButtonTestTag = "job_detail_back_button",
                actions = {
                    WhatsAppHeaderIconButton()
                    job?.let { j ->
                        IconButton(
                            onClick = { viewModel.toggleJobBookmark(j) },
                            modifier = Modifier.testTag("job_detail_bookmark_button")
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = if (isBookmarked) "Saved" else "Save Job",
                                tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (j.hasValidEmail) {
                            IconButton(
                                onClick = {
                                    val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                        data = Uri.parse("mailto:${j.contactEmail.trim()}")
                                        putExtra(Intent.EXTRA_SUBJECT, "Application for ${j.title}")
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Dear Hiring Team,\n\nI am applying for the position of ${j.title} at ${j.companyName}.\n\nThank you."
                                        )
                                    }
                                    try {
                                        context.startActivity(Intent.createChooser(emailIntent, "Email Employer"))
                                    } catch (_: Exception) {
                                        Toast.makeText(context, "No email client app found", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.testTag("job_detail_email_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Email,
                                    contentDescription = "Email Employer",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "${j.title} at ${j.companyName}\n${j.link}"
                                    )
                                    type = "text/plain"
                                }
                                try {
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Job"))
                                } catch (_: Exception) {
                                    Toast.makeText(context, "No app available to share", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.testTag("job_detail_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share Job"
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            job?.let { j ->
                val hasPhone = recruiterPhone != null

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // [ 📞 Call HR ]
                        if (recruiterPhone != null) {
                            OutlinedButton(
                                onClick = {
                                    try {
                                        val dialTarget = RecruiterContactHelper.cleanPhoneForDialer(recruiterPhone) ?: recruiterPhone
                                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialTarget"))
                                        context.startActivity(intent)
                                    } catch (_: Exception) {
                                        Toast.makeText(context, "No dialer app available", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("job_call_button"),
                                shape = RoundedCornerShape(0.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Call,
                                    contentDescription = "Call HR",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Call HR",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else if (j.hasValidEmail) {
                            OutlinedButton(
                                onClick = {
                                    val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                        data = Uri.parse("mailto:${j.contactEmail.trim()}")
                                        putExtra(Intent.EXTRA_SUBJECT, "Application for ${j.title}")
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Dear Hiring Team,\n\nI am applying for the position of ${j.title} advertised on BlogSpud.\n\nPlease find my details attached.\n\nThank you."
                                        )
                                    }
                                    try {
                                        context.startActivity(Intent.createChooser(emailIntent, "Send Application Email"))
                                    } catch (_: Exception) {
                                        Toast.makeText(context, "No email app found on device", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("job_email_button"),
                                shape = RoundedCornerShape(0.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Email,
                                    contentDescription = "Email HR",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Email HR",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        // [ ⚡ Apply Now (WordPress Form / Dedicated Screen) ]
                        Button(
                            onClick = {
                                if (onNavigateToApply != null) {
                                    onNavigateToApply(j.id)
                                } else {
                                    showApplyBottomSheet = true
                                }
                            },
                            modifier = Modifier
                                .weight(if (hasPhone) 1.2f else 1f)
                                .height(48.dp)
                                .testTag("job_apply_button"),
                            shape = RoundedCornerShape(0.dp),
                            colors = if (isApplied) {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary
                                )
                            } else {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            }
                        ) {
                            Icon(
                                imageVector = if (isApplied) Icons.Filled.CheckCircle else Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Apply Now",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isApplied) "Applied ✓" else "Apply Now",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        when {
            isFetchingJob -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            job == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Job not found or removed.")
                }
            }
            else -> {
                val j = job
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    // Details Native Advanced Ad
                    AdMobNativeAdView(
                        adUnitId = AdMobConfig.nativeListDetailAdUnitId,
                        modifier = Modifier
                            .padding(bottom = 8.dp)
                    )

                    // Header card with company banner/logo
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(0.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (!j.companyLogoUrl.isNullOrBlank()) {
                                var bannerLoadFailed by remember(j.companyLogoUrl) { mutableStateOf(false) }
                                if (!bannerLoadFailed) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(j.companyLogoUrl)
                                            .crossfade(true)
                                            .diskCachePolicy(CachePolicy.ENABLED)
                                            .build(),
                                        contentDescription = j.title,
                                        onError = { bannerLoadFailed = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp)
                                            .clip(RoundedCornerShape(0.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Text(
                                    text = j.title,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Business,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = j.companyName,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                if (j.location.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = j.location,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Chips row for Salary & Job Type
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (j.salary.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(0.dp),
                                            color = TagSalary.copy(alpha = 0.12f)
                                        ) {
                                            Text(
                                                text = com.tnblogspud.com.data.api.WpParserUtils.formatSalaryToRupees(j.salary),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp
                                                ),
                                                color = TagSalary,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    if (j.jobType.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(0.dp),
                                            color = TagJobType.copy(alpha = 0.12f)
                                        ) {
                                            Text(
                                                text = j.jobType,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp
                                                ),
                                                color = TagJobType,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    if (j.category.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(0.dp),
                                            color = TagCategory.copy(alpha = 0.12f)
                                        ) {
                                            Text(
                                                text = j.category,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp
                                                ),
                                                color = TagCategory,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Direct Recruiter & Interview Contact Card (Single source of truth)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("direct_recruiter_contact_card"),
                        shape = RoundedCornerShape(0.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Call,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Direct Recruiter & Interview Contact",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )

                            if (recruiterPhone != null) {
                                DetailRow(label = "Recruiter Phone", value = recruiterPhone)
                            } else {
                                DetailRow(label = "Recruiter Phone", value = RecruiterContactHelper.RECRUITER_UNAVAILABLE_MESSAGE)
                            }

                            if (j.contactEmail.isNotBlank()) {
                                DetailRow(label = "Recruiter Email", value = j.contactEmail)
                            }

                            if (j.companyName.isNotBlank()) {
                                DetailRow(label = "Company / Unit", value = j.companyName)
                            }

                            if (recruiterPhone != null) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            try {
                                                val dialTarget = RecruiterContactHelper.cleanPhoneForDialer(recruiterPhone) ?: recruiterPhone
                                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialTarget"))
                                                context.startActivity(intent)
                                            } catch (_: Exception) {
                                                Toast.makeText(context, "No dialer app available", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("recruiter_card_call_button"),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Icon(imageVector = Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Call Recruiter",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            val msg = "Hello ${j.companyName.ifBlank { "Hiring Team" }}, I am inquiring about the '${j.title}' position posted on BlogSpud."
                                            RecruiterContactHelper.openWhatsAppChat(context, recruiterPhone, msg)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("recruiter_card_whatsapp_button"),
                                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Icon(imageVector = Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "WhatsApp HR",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Job Details Summary Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(0.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "Job Overview",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )

                            if (j.category.isNotBlank()) {
                                DetailRow(label = "Category", value = j.category)
                            }
                            if (j.experience.isNotBlank()) {
                                DetailRow(label = "Experience", value = j.experience)
                            }
                            if (j.qualification.isNotBlank()) {
                                DetailRow(label = "Qualification", value = j.qualification)
                            }
                            if (j.skills.isNotBlank()) {
                                DetailRow(label = "Required Skills", value = j.skills)
                            }
                            if (j.positions.isNotBlank() && j.positions != "0") {
                                DetailRow(label = "Open Positions", value = j.positions)
                            }
                            if (j.datePosted.isNotBlank()) {
                                DetailRow(label = "Posted On", value = j.datePosted)
                            }
                            if (recruiterPhone != null) {
                                DetailRow(label = "Contact Phone", value = recruiterPhone)
                            }
                            if (j.contactEmail.isNotBlank()) {
                                DetailRow(label = "Contact Email", value = j.contactEmail)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Job Description Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(0.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "Job Description",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )

                            if (j.contentHtml.isNotBlank()) {
                                HtmlContentView(
                                    html = j.contentHtml,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Text(
                                    text = j.excerpt.ifBlank { "No detailed description provided." },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // WhatsApp Job Posting Enquiry Banner
                    WhatsAppJobPostBanner()

                    // Footer Details Native Advanced Ad
                    AdMobNativeAdView(
                        adUnitId = AdMobConfig.nativeListDetailAdUnitId,
                        modifier = Modifier
                            .padding(top = 16.dp, bottom = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(60.dp))
                }
            }
        }
    }

    if (showApplyBottomSheet && job != null) {
        JobApplyBottomSheet(
            job = job,
            viewModel = viewModel,
            onDismiss = { showApplyBottomSheet = false }
        )
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}
