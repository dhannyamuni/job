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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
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
 * Privacy Policy Screen
 *
 * Full official privacy policy document of BlogSpud Job Portal (blogspud.com/privacy-policy/).
 * Preserves all 12 required sections in full detail.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyScreen(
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
                        text = "Privacy Policy",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.testTag("privacy_screen_title")
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("privacy_back_button")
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
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://blogspud.com/privacy-policy/"))
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.testTag("privacy_open_browser_button")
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
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(0.dp)
                ) {
                    Text(
                        text = "DATA PROTECTION & PRIVACY",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Effective 2026",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Privacy Policy",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "Last Updated: 2026 | BlogSpud Job Portal (blogspud.com)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Trust Callout Banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(0.dp),
                color = Color(0xFFF0FDF4),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBBF7D0))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Security,
                        contentDescription = "Privacy Commitment",
                        tint = Color(0xFF16A34A),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Your Privacy is Protected:",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF14532D)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "BlogSpud never sells, rents, or monetizes candidate personal contact information to third-party data brokers. Candidate application details are securely transmitted solely to the employer of the specific job posting.",
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                            color = Color(0xFF166534)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section 1: Privacy Summary
            LegalSection(
                title = "1. Privacy Summary",
                content = "BlogSpud Job Portal (\"BlogSpud\", \"We\", \"Us\", \"Our\", accessible via https://blogspud.com and the official mobile application) is dedicated to safeguarding the privacy of job seekers, employers, and recruiters. This Privacy Policy outlines what information we collect, how it is processed to connect employers with talent, and the rigorous safeguards we implement to protect your personal data in accordance with the Information Technology Act, 2000 and the Digital Personal Data Protection Act (DPDP Act, India)."
            )

            // Section 2: Introduction & Scope
            LegalSection(
                title = "2. Introduction & Scope",
                content = "This Privacy Policy applies to all users of BlogSpud Job Portal across our web platform, mobile applications, and notification communication channels (including automated emails and WhatsApp notifications).\n\nBy accessing, browsing, registering, or submitting an application on BlogSpud, you consent to the collection, storage, and processing of your personal information as set forth in this Policy."
            )

            // Section 3: Information We Collect
            LegalSection(
                title = "3. Information We Collect",
                content = "We collect only information necessary to facilitate employment discovery and candidate applications:\n\n• Candidate Application Details: Full Name, email address, 10-digit telephone/WhatsApp contact number, educational qualifications, total years of work experience, portfolio/resume link, and optional cover message directed to the employer.\n• Employer & Recruiter Details: Company / Mill / Factory name, authorized recruiter contact name, official contact phone number, unit address, district, state, and job description specifications.\n• Notification & Local App Data: Push notification token and topic preferences (when Firebase Cloud Messaging is enabled with your POST_NOTIFICATIONS permission), saved bookmarks, and local notification history stored on your device.\n• Technical & SDK Metadata: Device model, operating system version, IP address, and standard network/diagnostic metadata processed when contacting the WordPress API (blogspud.com) or displaying Google AdMob ads."
            )

            // Section 4: How We Use Your Information
            LegalSection(
                title = "4. How We Use Your Information",
                content = "Collected data is utilized strictly for legitimate recruitment operations:\n\n• Delivering candidate applications directly into the prospective employer's WordPress dashboard.\n• Triggering automated application confirmation emails to candidates.\n• Triggering employer hiring notifications, including WhatsApp alerts when candidate status changes to \"Hiring\" or \"Selected\".\n• Displaying active employment openings and circulars in Tamil Nadu industrial corridors (Tiruppur, Coimbatore, Erode, Chennai, etc.).\n• Investigating and preventing fraudulent job scams, fee extortion, and spam listings."
            )

            // Section 5: Public Display of Employer & Job Information
            LegalSection(
                title = "5. Public Display of Employer & Job Information",
                content = "When an employer or admin posts an employment circular on BlogSpud, the job designation, salary range, qualification requirements, company title, and recruiter contact telephone/WhatsApp are published publicly to enable job seekers to discover and contact the employer.\n\nEmployers are responsible for ensuring that the contact information provided in circulars is authorized for public recruitment communication."
            )

            // Section 6: Candidate Data & Application Privacy
            LegalSection(
                title = "6. Candidate Data & Application Privacy",
                content = "Candidate applications submitted via the \"Apply Now\" form are private transmissions. Your resume, phone number, and message are transmitted directly to the WordPress backend employer dashboard for the specific job applied for.\n\nBlogSpud does NOT publish candidate phone numbers or resumes on public web directories without explicit consent, preserving candidate discretion during active employment searches."
            )

            // Section 7: Data Sharing, Third Parties & Advertising
            LegalSection(
                title = "7. Data Sharing, Third Parties & Advertising",
                content = "We uphold strict data minimization standards. We do not sell or trade user personal information.\n\nWe share or process data exclusively with:\n• Prospective Employers: Delivering your job application details directly to the hiring company via blogspud.com or user-initiated WhatsApp chats (the app only opens WhatsApp with a pre-filled message for you to review before sending).\n• Advertising (Google AdMob): We use the Google Mobile Ads SDK (com.google.android.gms.ads) to display banner, native, interstitial, app-open, and rewarded advertisements. Publisher ad personalization is explicitly disabled in the app (PublisherPrivacyPersonalizationState.DISABLED), and Firebase Analytics, Android Advertising ID (AdID) collection, automatic screen reporting, default consent signals, and Android Privacy Sandbox AdServices permissions are disabled in AndroidManifest.xml. AdMob may still process standard request metadata (such as IP address and basic device diagnostics) to serve non-personalized/contextual ads and prevent fraud.\n• Push Notifications (Firebase Cloud Messaging): When enabled, FCM uses the Android POST_NOTIFICATIONS permission, stores your device registration token locally, and manages topic subscriptions (such as all_announcements and all_job_alerts) based on your in-app preferences.\n• Core Infrastructure Providers: WordPress REST API hosting at blogspud.com, Cloudflare for secure content delivery and DDoS mitigation, and WhatsApp when you tap to contact a recruiter or job desk.\n• Legal & Law Enforcement: When mandated by applicable Indian law, court order, or cybercrime investigation."
            )

            // Section 8: Data Retention
            LegalSection(
                title = "8. Data Retention",
                content = "Candidate application records and employer postings are retained on our servers for as long as necessary to fulfill the recruitment requirements or to satisfy legal, accounting, and anti-fraud reporting requirements.\n\nJob listings that have been closed or fulfilled are archived. Candidates may request earlier removal of their submission records at any time."
            )

            // Section 9: User Rights & Data Deletion
            LegalSection(
                title = "9. User Rights & Data Deletion",
                content = "Under Indian data protection regulations, you hold the following rights regarding your personal information:\n\n• Right to Review & Rectify: You can request correction of inaccurate candidate or employer profile details.\n• Right to Erasure (Data Deletion): You may request the permanent removal of your job application records or posted vacancies by emailing hello@blogspud.com with your contact information and Job Application ID.\n• Opt-Out: You can opt out of non-transactional communications at any time."
            )

            // Section 10: Security Measures
            LegalSection(
                title = "10. Security Measures",
                content = "BlogSpud implements technical, operational, and organizational security protocols:\n\n• TLS/SSL (HTTPS) encryption for data in transit between the mobile application and blogspud.com WordPress servers.\n• Host-restricted authentication headers so API credentials are never sent to third-party image or ad hosts.\n• Disabled Firebase Analytics collection, AdID collection, automatic screen reporting, and AdServices permissions in the Android manifest.\n• Restricted administrative access controls and monitoring against unauthorized access or automated scraping."
            )

            // Section 11: Children's Privacy
            LegalSection(
                title = "11. Children's Privacy",
                content = "BlogSpud Job Portal is strictly intended for individuals who are at least 18 years of age and legally authorized to enter into employment contracts in India. We do not knowingly collect personal data from minors. Any listing or profile created by a minor will be deleted immediately upon discovery."
            )

            // Section 12: Grievance Officer & Contact Information
            LegalSection(
                title = "12. Grievance Officer & Contact Information",
                content = "In compliance with the Information Technology Act, 2000 and rules made thereunder, any questions, privacy concerns, or data erasure requests may be directed to our Grievance Officer:\n\n• Designation: Privacy & Grievance Officer\n• Entity: BlogSpud Job Portal (blogspud.com)\n• Official Email: hello@blogspud.com\n• WhatsApp / Phone: +91 7667966888\n• Registered Location: Tiruppur, Tamil Nadu — 641607, India\n\nAll privacy inquiries and grievance notices will be acknowledged within 24 hours and resolved within 15 calendar days."
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Action Button
            Button(
                onClick = {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://blogspud.com/privacy-policy/"))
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
                Text("View Official Privacy Policy on Website", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
