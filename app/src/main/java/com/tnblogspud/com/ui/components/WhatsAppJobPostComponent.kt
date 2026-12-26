package com.tnblogspud.com.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tnblogspud.com.R
import com.tnblogspud.com.util.WhatsAppHelper

val WhatsAppBrandGreen = Color(0xFF25D366)
val WhatsAppDarkGreen = Color(0xFF128C7E)
val WhatsAppTeal = Color(0xFF075E54)

/**
 * Recognizable WhatsApp vector icon composable.
 */
@Composable
fun WhatsAppIcon(
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_whatsapp),
        contentDescription = "WhatsApp",
        modifier = modifier,
        tint = tint
    )
}

/**
 * Eye-catching banner card for employers and recruiters to enquire about posting jobs via WhatsApp.
 * Prominently displays the official WhatsApp icon, the phone number +91 6381111958,
 * and the primary action button "💬 Post Job on WhatsApp".
 */
@Composable
fun WhatsAppJobPostBanner(
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val handleOpenWhatsApp = {
        onTap?.invoke() ?: WhatsAppHelper.openWhatsAppForJobPosting(context)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("whatsapp_job_post_banner"),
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
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            WhatsAppBrandGreen.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(WhatsAppBrandGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        WhatsAppIcon(
                            modifier = Modifier.size(17.dp),
                            tint = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column {
                        Text(
                            text = "Job Posting Enquiries",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Post vacancies quickly via WhatsApp",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Phone number badge
                Surface(
                    shape = RoundedCornerShape(0.dp),
                    color = WhatsAppBrandGreen.copy(alpha = 0.15f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, WhatsAppBrandGreen.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .clickable { handleOpenWhatsApp() }
                        .testTag("whatsapp_phone_number_badge")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            modifier = Modifier.size(10.dp),
                            tint = WhatsAppDarkGreen
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = WhatsAppHelper.WHATSAPP_PHONE_DISPLAY,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp
                            ),
                            color = WhatsAppDarkGreen
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            // Primary action button (approx 40-44px high)
            Button(
                onClick = handleOpenWhatsApp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .testTag("whatsapp_post_job_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WhatsAppBrandGreen,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(0.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp)
            ) {
                WhatsAppIcon(
                    modifier = Modifier.size(17.dp),
                    tint = Color.White
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Post Job on WhatsApp",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                )
            }
        }
    }
}

/**
 * Floating Action Button for WhatsApp Job Posting enquiry.
 * Distinctive, recognizable, and circular per specification.
 */
@Composable
fun WhatsAppJobPostFab(
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val handleOpenWhatsApp = {
        onTap?.invoke() ?: WhatsAppHelper.openWhatsAppForJobPosting(context)
    }

    FloatingActionButton(
        onClick = handleOpenWhatsApp,
        modifier = modifier
            .size(52.dp)
            .testTag("whatsapp_post_job_fab"),
        containerColor = WhatsAppBrandGreen,
        contentColor = Color.White,
        shape = CircleShape,
        elevation = FloatingActionButtonDefaults.elevation(
            defaultElevation = 4.dp,
            pressedElevation = 8.dp
        )
    ) {
        WhatsAppIcon(
            modifier = Modifier.size(26.dp),
            tint = Color.White
        )
    }
}

/**
 * Header action icon button for WhatsApp enquiries.
 */
@Composable
fun WhatsAppHeaderIconButton(
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null
) {
    val context = LocalContext.current
    IconButton(
        onClick = {
            onTap?.invoke() ?: WhatsAppHelper.openWhatsAppForJobPosting(context)
        },
        modifier = modifier.testTag("whatsapp_header_btn")
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(WhatsAppBrandGreen.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            WhatsAppIcon(
                modifier = Modifier.size(20.dp),
                tint = WhatsAppDarkGreen
            )
        }
    }
}
