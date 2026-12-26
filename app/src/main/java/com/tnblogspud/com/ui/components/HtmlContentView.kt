package com.tnblogspud.com.ui.components

import android.os.Build
import android.text.Html
import android.text.Spanned
import android.text.style.BulletSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import android.graphics.Typeface
import com.tnblogspud.com.data.api.WpParserUtils
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HtmlContentView(
    html: String = "",
    htmlContent: String = html,
    modifier: Modifier = Modifier,
    onUrlClick: ((String) -> Unit)? = null
) {
    val content = if (html.isNotBlank()) html else htmlContent
    if (content.isBlank()) {
        Text(
            text = "No detailed description provided.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
        return
    }

    // Split paragraphs and clean tags
    val sections = remember(content) { parseHtmlSections(content) }

    Column(modifier = modifier.fillMaxWidth()) {
        sections.forEach { section ->
            when (section.type) {
                HtmlSectionType.HEADING_LARGE -> {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = section.text,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
                HtmlSectionType.HEADING_MEDIUM -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = section.text,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                HtmlSectionType.LIST_ITEM -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = section.annotatedText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                lineHeight = 22.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }
                HtmlSectionType.PARAGRAPH -> {
                    if (section.text.isNotBlank()) {
                        Text(
                            text = section.annotatedText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                lineHeight = 22.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

enum class HtmlSectionType {
    HEADING_LARGE,
    HEADING_MEDIUM,
    PARAGRAPH,
    LIST_ITEM
}

data class HtmlSection(
    val type: HtmlSectionType,
    val text: String,
    val annotatedText: AnnotatedString
)

private fun parseHtmlSections(html: String): List<HtmlSection> {
    val results = mutableListOf<HtmlSection>()
    
    // Clean raw scripts, styles, and schema.org JSON-LD blocks first
    val cleanedHtml = WpParserUtils.cleanHtmlContent(html)
    if (cleanedHtml.isBlank()) return results

    // Normalize breaks
    val normalized = cleanedHtml
        .replace("\r\n", "\n")
        .replace("\r", "\n")

    // Extract headings, li, and p
    val regex = Regex("<(h1|h2|h3|h4|li|p)[^>]*>(.*?)</\\1>", RegexOption.DOT_MATCHES_ALL)
    val matches = regex.findAll(normalized).toList()

    if (matches.isEmpty()) {
        // Fallback: parse entire string
        val spanned = parseSpanned(cleanedHtml)
        val text = spanned.toString().trim()
        if (text.isNotBlank() && !isUnwantedSchemaOrMetadata(text)) {
            val annotated = spannedToAnnotatedString(spanned)
            results.add(HtmlSection(HtmlSectionType.PARAGRAPH, text, annotated))
        }
    } else {
        for (m in matches) {
            val tag = m.groupValues[1].lowercase()
            val innerHtml = m.groupValues[2]
            val spanned = parseSpanned(innerHtml)
            val cleanText = spanned.toString().trim()
            if (cleanText.isBlank() || isUnwantedSchemaOrMetadata(cleanText)) continue

            val annotated = spannedToAnnotatedString(spanned)
            val type = when (tag) {
                "h1", "h2" -> HtmlSectionType.HEADING_LARGE
                "h3", "h4" -> HtmlSectionType.HEADING_MEDIUM
                "li" -> HtmlSectionType.LIST_ITEM
                else -> HtmlSectionType.PARAGRAPH
            }
            results.add(HtmlSection(type, cleanText, annotated))
        }
    }

    return results
}

private fun isUnwantedSchemaOrMetadata(text: String): Boolean {
    val trimmed = text.trim()
    val lower = trimmed.lowercase()

    // 1. JSON-LD opening or containing @context and schema.org
    if (lower.contains("@context") && (lower.contains("schema.org") || lower.contains("@type"))) {
        return true
    }
    // 2. Schema.org types or properties
    if (lower.contains("\"@type\": \"jobposting\"") || lower.contains("\"@type\":\"jobposting\"")) {
        return true
    }
    if (lower.contains("\"@type\": \"propertyvalue\"") || lower.contains("\"@type\": \"organization\"")) {
        return true
    }
    if (lower.contains("\"@type\": \"place\"") || lower.contains("\"@type\":\"place\"")) {
        return true
    }
    if (lower.contains("\"joblocation\":") || lower.contains("\"postaladdress\"") || lower.contains("\"hiringorganization\"")) {
        return true
    }
    if (lower.contains("\"dateposted\":") && lower.contains("\"validthrough\":")) {
        return true
    }
    // 3. Technical JSON fragments from schema markup
    if (trimmed.startsWith("{") && (lower.contains("@context") || lower.contains("@type") || lower.contains("title"))) {
        return true
    }
    if (trimmed.startsWith("\", \"identifier\":") || trimmed.startsWith("\"identifier\":") || trimmed.startsWith(", \"identifier\":")) {
        return true
    }
    if (trimmed.startsWith("\", \"dateposted\":") || trimmed.startsWith("\"dateposted\":")) {
        return true
    }
    if (lower.contains("\"addresslocality\":") || lower.contains("\"addressregion\":") || lower.contains("\"addresscountry\":")) {
        return true
    }
    // 4. Lines that are just closing JSON braces/quotes e.g. " } }", " }", "}"
    if (trimmed.matches(Regex("""^["',:\s\{\}\]]+$"""))) {
        return true
    }
    return false
}

private fun parseSpanned(htmlText: String): Spanned {
    return Html.fromHtml(htmlText, Html.FROM_HTML_MODE_LEGACY)
}

private fun spannedToAnnotatedString(spanned: Spanned): AnnotatedString {
    return buildAnnotatedString {
        append(spanned.toString())
        val styleSpans = spanned.getSpans(0, spanned.length, StyleSpan::class.java)
        for (span in styleSpans) {
            val start = spanned.getSpanStart(span)
            val end = spanned.getSpanEnd(span)
            when (span.style) {
                Typeface.BOLD -> addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, end)
                Typeface.ITALIC -> addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, end)
                Typeface.BOLD_ITALIC -> addStyle(
                    SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic),
                    start,
                    end
                )
            }
        }
        val underlineSpans = spanned.getSpans(0, spanned.length, UnderlineSpan::class.java)
        for (span in underlineSpans) {
            val start = spanned.getSpanStart(span)
            val end = spanned.getSpanEnd(span)
            addStyle(SpanStyle(textDecoration = TextDecoration.Underline), start, end)
        }
    }
}
