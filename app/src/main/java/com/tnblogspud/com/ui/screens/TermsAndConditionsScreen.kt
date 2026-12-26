package com.tnblogspud.com.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Terms and Conditions Screen
 *
 * Full official legal document of BlogSpud Job Portal (blogspud.com/terms/).
 * Preserves all official sections completely.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TermsAndConditionsScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Terms and Conditions",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.testTag("terms_screen_title")
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("terms_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://blogspud.com/terms/"))
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.testTag("terms_open_browser_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open in Browser",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            // Header Badge
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(0.dp)
                ) {
                    Text(
                        text = "LEGAL DOCUMENT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Effective Immediately",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Terms and Conditions",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "Last Updated: September 16, 2026 | blogspud.com/terms/",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // ⚠️ Important Safety Notice for Job Seekers Callout
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(0.dp),
                color = Color(0xFFFFFBEB),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFDE68A))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = "Safety Notice",
                        tint = Color(0xFFD97706),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Important Safety Notice for Job Seekers:",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF92400E)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "BlogSpud is completely free for job seekers. Never pay any money, registration fees, processing charges, or uniform/laptop deposits for a job interview or offer. BlogSpud strictly prohibits fee collection by employers or recruitment agents.",
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                            color = Color(0xFF78350F)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section 1
            LegalSection(
                title = "1. Introduction & Acceptance of Terms",
                content = "Welcome to BlogSpud (accessible at https://blogspud.com/, referred to as \"the Platform\", \"Website\", \"We\", \"Us\", or \"Our\"). By accessing, browsing, registering, or using our job board, classifieds, or automated notification services, you (\"User\", \"Job Seeker\", \"Employer\", or \"Recruiter\") agree to be bound by these Terms and Conditions and our Privacy Policy.\n\nIf you do not agree with any part of these terms, you must immediately discontinue use of the Platform."
            )

            // Section 2
            LegalSection(
                title = "2. Nature of Platform & Intermediary Status",
                content = "BlogSpud operates strictly as an online intermediary and job discovery platform under Section 79 of the Information Technology Act, 2000. Our role is limited to providing a digital medium where:\n\n• Employers and industrial units publish recruitment notices and circulars.\n• Job seekers discover employment vacancies and contact recruiters directly.\n\nBlogSpud is NOT an employment agency, staffing consultant, or recruitment broker. We do not participate in employment agreements, salary negotiations, background verifications, or interviews, nor do we guarantee employment to job seekers or candidate suitability to employers."
            )

            // Section 3
            LegalSection(
                title = "3. Strict Prohibition on Fraudulent & Paid Hiring (Zero-Tolerance)",
                content = "To protect workers in the garment, textile, and manufacturing sectors, BlogSpud enforces strict anti-scam regulations. Any listing demanding payment in any form is prohibited.\n\nYou agree NOT to post, promote, or circulate notices involving:\n\n• Fee Extortion / Advance Charges: Demands for registration fees, processing fees, security deposits, gate pass charges, laptop/tool deposits, or training charges.\n• Work-from-Home / Data Entry Scams: SMS sending, captcha typing, envelope packing, pen assembly, or task-based fraud (e.g., Telegram channels paying for YouTube likes or Google reviews).\n• Unrealistic Earnings: Claims of \"Earn ₹2,000–₹5,000 daily with no investment or qualification.\"\n• Financial Schemes: Multi-Level Marketing (MLM), pyramid structures, cryptocurrency, or binary trading schemes.\n• Adult & Illegal Content: Escort services, sensual massage parlors, adult chats, color prediction games, lottery, or online betting apps.\n\nViolation of this section results in immediate and permanent blacklisting, removal of all associated posts, and potential reporting to cybercrime authorities."
            )

            // Section 4
            LegalSection(
                title = "4. Employer & Job Posting Rules",
                content = "Any individual or organization posting a vacancy on BlogSpud warrants that:\n\n• All job details (designation, salary, working hours, unit address) are authentic and currently open.\n• The contact mobile number provided is a genuine 10-digit Indian telephone number authorized to conduct hiring for the unit.\n• The hiring organization holds necessary trade and business licenses to operate legally in Tamil Nadu or the respective jurisdiction.\n• Recruitment notices must clearly state a recognized job designation (e.g., Line QC, Merchandiser, Tailor, Cutting Master, CAD Operator).\n\nBlogSpud reserves the absolute right to edit, reformat, decline, or delete any job posting that fails our content moderation standards."
            )

            // Section 5
            LegalSection(
                title = "5. Candidate & Job Seeker Guidelines",
                content = "As a candidate utilizing BlogSpud:\n\n• You agree to provide true and accurate qualifications, experience, and contact details to prospective employers.\n• You acknowledge that you are solely responsible for verifying the authenticity, physical premises, and working conditions of any employer prior to accepting an offer.\n• You agree to report any recruiter who demands fees or engages in inappropriate behavior to BlogSpud support immediately."
            )

            // Section 6
            LegalSection(
                title = "6. Intellectual Property Rights",
                content = "All content created by BlogSpud—including the website design, logos, graphics, automated poster templates, code, and compilations—is the exclusive intellectual property of BlogSpud and is protected under Indian copyright and trademark laws.\n\nUsers may not scrape, crawl, reproduce, or redistribute our database of job vacancies or graphics for commercial purposes without prior written authorization."
            )

            // Section 7
            LegalSection(
                title = "7. Limitation of Liability",
                content = "To the fullest extent permitted by Indian law, BlogSpud, its owners, and operators shall not be liable for:\n\n• Any loss of money, data, goodwill, or reputation resulting from interactions between candidates and recruiters.\n• Failure of an employer to honor commitments regarding salary, bonuses, accommodation, or employment contracts.\n• Direct, indirect, incidental, or consequential damages arising out of your inability to access or use the Platform."
            )

            // Section 8
            LegalSection(
                title = "8. Governing Law & Dispute Jurisdiction",
                content = "These Terms and Conditions shall be governed by and construed in accordance with the laws of the Republic of India. Any dispute, controversy, or claim arising out of or relating to the use of BlogSpud shall be subject to the exclusive jurisdiction of the competent courts located in Tiruppur, Tamil Nadu, India."
            )

            // Section 9
            LegalSection(
                title = "9. Grievance Officer & Contact Information",
                content = "In accordance with Rule 3(2) of the Information Technology (Intermediary Guidelines and Digital Media Ethics Code) Rules, 2021, the contact details of the Grievance Officer for BlogSpud are provided below:\n\n• Grievance Officer: Legal & Compliance Officer\n• Platform: BlogSpud (blogspud.com)\n• Official Email: hello@blogspud.com\n• Official Phone / WhatsApp: +91 7667966888\n• Registered Address: Tiruppur, Tamil Nadu — 641607, India\n\nResponse Time: Grievance complaints regarding prohibited content, intellectual property, or fraudulent listings will be acknowledged within 24 hours and addressed within 15 days."
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Action Button
            Button(
                onClick = {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://blogspud.com/terms/"))
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(0.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("View Official Terms on Website", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun LegalSection(
    title: String,
    content: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = content,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }
}
