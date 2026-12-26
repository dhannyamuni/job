package com.tnblogspud.com.data.api

import android.os.Build
import android.text.Html
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

@JsonClass(generateAdapter = true)
data class WpRendered(
    @Json(name = "rendered") val rendered: String = ""
)

@JsonClass(generateAdapter = true)
data class WpMediaDetails(
    @Json(name = "sizes") val sizes: Map<String, WpMediaSize>? = null
)

@JsonClass(generateAdapter = true)
data class WpMediaSize(
    @Json(name = "source_url") val sourceUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class WpFeaturedMedia(
    @Json(name = "id") val id: Long? = null,
    @Json(name = "source_url") val sourceUrl: String? = null,
    @Json(name = "alt_text") val altText: String? = null,
    @Json(name = "media_details") val mediaDetails: WpMediaDetails? = null
)

@JsonClass(generateAdapter = true)
data class WpTerm(
    @Json(name = "id") val id: Long = 0,
    @Json(name = "name") val name: String = "",
    @Json(name = "slug") val slug: String = "",
    @Json(name = "taxonomy") val taxonomy: String = "",
    @Json(name = "count") val count: Int = 0
)

@JsonClass(generateAdapter = true)
data class WpEmbedded(
    @Json(name = "wp:featuredmedia") val featuredMedia: List<WpFeaturedMedia>? = null,
    @Json(name = "wp:term") val terms: List<List<WpTerm>>? = null
)

// Raw API DTO: https://blogspud.com/wp-json/wp/v2/job_listing
@JsonClass(generateAdapter = true)
data class WpJobResponse(
    @Json(name = "id") val id: Long = 0,
    @Json(name = "date") val date: String = "",
    @Json(name = "slug") val slug: String = "",
    @Json(name = "status") val status: String = "publish",
    @Json(name = "link") val link: String = "",
    @Json(name = "title") val title: WpRendered = WpRendered(),
    @Json(name = "content") val content: WpRendered = WpRendered(),
    @Json(name = "_embedded") val embedded: WpEmbedded? = null,
    @Json(name = "_job_salary") val jobSalary: String? = null,
    @Json(name = "_job_salary_type") val jobSalaryType: String? = null,
    @Json(name = "_job_experience") val jobExperience: String? = null,
    @Json(name = "_job_qualification") val jobQualification: String? = null,
    @Json(name = "_job_type") val jobType: String? = null,
    @Json(name = "_job_phone") val jobPhone: String? = null,
    @Json(name = "_job_apply_phone") val jobApplyPhone: String? = null,
    @Json(name = "phone") val phone: String? = null,
    @Json(name = "contact_phone") val contactPhone: String? = null,
    @Json(name = "_contact_phone") val underContactPhone: String? = null,
    @Json(name = "_job_apply_email") val jobApplyEmail: String? = null,
    @Json(name = "_job_apply_url") val jobApplyUrl: String? = null,
    @Json(name = "apply_online") val applyOnline: String? = null,
    @Json(name = "_apply_online") val underApplyOnline: String? = null,
    @Json(name = "_job_apply_online") val jobApplyOnline: String? = null,
    @Json(name = "_application") val application: String? = null,
    @Json(name = "application_url") val applicationUrl: String? = null,
    @Json(name = "_job_application_url") val jobApplicationUrl: String? = null,
    @Json(name = "_job_address") val jobAddress: String? = null,
    @Json(name = "_company_name") val companyName: String? = null,
    @Json(name = "_job_skills") val jobSkills: String? = null,
    @Json(name = "_job_industry") val jobIndustry: String? = null,
    @Json(name = "_job_expiry_date") val jobExpiryDate: String? = null,
    @Json(name = "_job_positions") val jobPositions: String? = null,
    @Json(name = "_job_city") val jobCity: String? = null,
    @Json(name = "_job_district") val jobDistrict: String? = null,
    @Json(name = "_job_state") val jobState: String? = null,
    @Json(name = "_employer_id") val employerId: String? = null,
    @Json(name = "meta") val meta: Map<String, Any?>? = null,
    @Json(name = "metas") val metas: Map<String, Any?>? = null
)

// Raw API DTO: https://blogspud.com/wp-json/wp/v2/employer
@JsonClass(generateAdapter = true)
data class WpEmployerResponse(
    @Json(name = "id") val id: Long = 0,
    @Json(name = "date") val date: String = "",
    @Json(name = "slug") val slug: String = "",
    @Json(name = "status") val status: String = "publish",
    @Json(name = "link") val link: String = "",
    @Json(name = "title") val title: WpRendered = WpRendered(),
    @Json(name = "content") val content: WpRendered = WpRendered(),
    @Json(name = "_embedded") val embedded: WpEmbedded? = null,
    @Json(name = "_employer_email") val employerEmail: String? = null,
    @Json(name = "_employer_phone") val employerPhone: String? = null,
    @Json(name = "_employer_website") val employerWebsite: String? = null,
    @Json(name = "_employer_address") val employerAddress: String? = null,
    @Json(name = "_employer_founded_date") val employerFoundedDate: String? = null,
    @Json(name = "_employer_company_size") val employerCompanySize: String? = null,
    @Json(name = "_employer_industry") val employerIndustry: String? = null,
    @Json(name = "_employer_year_established") val employerYearEstablished: String? = null,
    @Json(name = "_employer_description") val employerDescription: String? = null,
    @Json(name = "_employer_location") val employerLocation: String? = null,
    @Json(name = "_employer_city") val employerCity: String? = null,
    @Json(name = "_employer_state") val employerState: String? = null,
    @Json(name = "metas") val metas: Map<String, Any?>? = null
)

// Raw API DTO: https://blogspud.com/wp-json/wp/v2/candidate
@JsonClass(generateAdapter = true)
data class WpCandidateResponse(
    @Json(name = "id") val id: Long = 0,
    @Json(name = "date") val date: String = "",
    @Json(name = "slug") val slug: String = "",
    @Json(name = "status") val status: String = "publish",
    @Json(name = "link") val link: String = "",
    @Json(name = "title") val title: WpRendered = WpRendered(),
    @Json(name = "content") val content: WpRendered = WpRendered(),
    @Json(name = "_embedded") val embedded: WpEmbedded? = null,
    @Json(name = "_candidate_job_title") val candidateJobTitle: String? = null,
    @Json(name = "_candidate_email") val candidateEmail: String? = null,
    @Json(name = "_candidate_phone") val candidatePhone: String? = null,
    @Json(name = "_candidate_qualification") val candidateQualification: String? = null,
    @Json(name = "_candidate_experience") val candidateExperience: String? = null,
    @Json(name = "_candidate_experience_time") val candidateExperienceTime: String? = null,
    @Json(name = "_candidate_skills") val candidateSkills: String? = null,
    @Json(name = "_candidate_expected_salary") val candidateExpectedSalary: String? = null,
    @Json(name = "_candidate_salary") val candidateSalary: String? = null,
    @Json(name = "_candidate_salary_type") val candidateSalaryType: String? = null,
    @Json(name = "_candidate_address") val candidateAddress: String? = null,
    @Json(name = "_candidate_location") val candidateLocation: String? = null,
    @Json(name = "_candidate_city") val candidateCity: String? = null,
    @Json(name = "_candidate_state") val candidateState: String? = null,
    @Json(name = "_candidate_gender") val candidateGender: String? = null,
    @Json(name = "_candidate_age") val candidateAge: String? = null,
    @Json(name = "_candidate_languages") val candidateLanguages: String? = null,
    @Json(name = "_candidate_description") val candidateDescription: String? = null,
    @Json(name = "_candidate_industry") val candidateIndustry: String? = null,
    @Json(name = "metas") val metas: Map<String, Any?>? = null
)

// Search endpoint DTOs: https://blogspud.com/wp-json/wp/v2/search?subtype=job_listing&_embed=1
// Returns all published listings (e.g. 295 jobs / 192 employers), bypassing rest_job_listing_query caps.
@JsonClass(generateAdapter = true)
data class WpSearchJobEmbedded(
    @Json(name = "self") val selfItems: List<WpJobResponse>? = null
)

@JsonClass(generateAdapter = true)
data class WpSearchJobResult(
    @Json(name = "id") val id: Long = 0,
    @Json(name = "title") val title: String = "",
    @Json(name = "url") val url: String = "",
    @Json(name = "_embedded") val embedded: WpSearchJobEmbedded? = null
)

@JsonClass(generateAdapter = true)
data class WpSearchEmployerEmbedded(
    @Json(name = "self") val selfItems: List<WpEmployerResponse>? = null
)

@JsonClass(generateAdapter = true)
data class WpSearchEmployerResult(
    @Json(name = "id") val id: Long = 0,
    @Json(name = "title") val title: String = "",
    @Json(name = "url") val url: String = "",
    @Json(name = "_embedded") val embedded: WpSearchEmployerEmbedded? = null
)

// Pagination container
data class PaginatedData<T>(
    val items: List<T>,
    val page: Int,
    val totalCount: Int,
    val totalPages: Int,
    val hasMore: Boolean
)

// Taxonomy filter item from WordPress REST API
@JsonClass(generateAdapter = true)
data class JobFilterItem(
    val id: Long = 0,
    val name: String,
    val slug: String = "",
    val count: Int = 0
)

// Active filter criteria container
data class JobFilterCriteria(
    val location: JobFilterItem? = null,
    val industry: JobFilterItem? = null,
    val jobType: JobFilterItem? = null
) {
    val isEmpty: Boolean get() = location == null && industry == null && jobType == null
    val activeCount: Int
        get() {
            var c = 0
            if (location != null) c++
            if (industry != null) c++
            if (jobType != null) c++
            return c
        }
}

// Clean Domain Model: Job Listing
data class JobListing(
    val id: Long,
    val title: String,
    val companyName: String = "",
    val companyLogoUrl: String? = null,
    val location: String = "",
    val salary: String = "",
    val jobType: String = "",
    val category: String = "",
    val industry: String = category,
    val experience: String = "",
    val qualification: String = "",
    val skills: String = "",
    val datePosted: String = "",
    val expiryDate: String = "",
    val positions: String = "",
    val excerpt: String = "",
    val contentHtml: String = "",
    val link: String = "",
    val applyOnlineUrl: String = "",
    val applyUrlOrEmail: String = "",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val employerId: String = "",
    val distance: String = "",
    val isBookmarked: Boolean = false,
    val isVerifiedCompany: Boolean = false,
    val locations: List<String> = emptyList(),
    val categories: List<String> = emptyList(),
    val jobTypes: List<String> = emptyList(),
    val locationIds: Set<Long> = emptySet(),
    val categoryIds: Set<Long> = emptySet(),
    val jobTypeIds: Set<Long> = emptySet()
) {
    val isExpired: Boolean
        get() {
            if (expiryDate.isBlank()) return false
            return try {
                val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                val expiry = sdf.parse(expiryDate)
                expiry != null && expiry.before(java.util.Date())
            } catch (_: Exception) {
                false
            }
        }

    val hasValidPhone: Boolean
        get() = contactPhone.isNotBlank() && contactPhone.any { it.isDigit() }

    val hasValidEmail: Boolean
        get() = contactEmail.isNotBlank() && contactEmail.contains("@") && contactEmail.contains(".")

    val effectiveApplyUrl: String
        get() {
            // Apply Online strictly uses HTTP/HTTPS URL
            val candidate = applyOnlineUrl.trim()
            if (candidate.startsWith("http://", ignoreCase = true) ||
                candidate.startsWith("https://", ignoreCase = true)) {
                return candidate
            }
            // If applyUrlOrEmail contains an HTTP/HTTPS URL, use it
            val fallback = applyUrlOrEmail.trim()
            if (fallback.startsWith("http://", ignoreCase = true) ||
                fallback.startsWith("https://", ignoreCase = true)) {
                return fallback
            }
            return ""
        }

    val hasValidApplyUrl: Boolean
        get() {
            val url = effectiveApplyUrl
            return url.isNotBlank() && (
                url.startsWith("http://", ignoreCase = true) ||
                url.startsWith("https://", ignoreCase = true)
            ) && url.length > 8 && !url.contains(" ")
        }
}

// Clean Domain Model: Employer
data class Employer(
    val id: Long,
    val name: String,
    val location: String = "",
    val address: String = "",
    val phone: String = "",
    val email: String = "",
    val website: String = "",
    val industry: String = "",
    val companySize: String = "",
    val foundedDate: String = "",
    val contentHtml: String = "",
    val description: String = "",
    val link: String = "",
    val logoUrl: String? = null,
    val date: String = "",
    val isBookmarked: Boolean = false
)

// Clean Domain Model: Candidate
data class Candidate(
    val id: Long,
    val name: String,
    val targetRole: String = "",
    val location: String = "",
    val address: String = "",
    val phone: String = "",
    val email: String = "",
    val experience: String = "",
    val qualification: String = "",
    val skills: String = "",
    val expectedSalary: String = "",
    val gender: String = "",
    val age: String = "",
    val contentHtml: String = "",
    val description: String = "",
    val link: String = "",
    val photoUrl: String? = null,
    val date: String = "",
    val isBookmarked: Boolean = false
)

// Parser and Extraction Utilities
object WpParserUtils {
    private val HTML_TAG_REGEX = Regex("<[^>]*>")
    private val PHONE_REGEX = Regex("""(?:\+?\d{1,3}[-.\s]?)?\(?\d{2,5}\)?[-.\s]?\d{3,5}(?:[-.\s]?\d{3,5})?""")
    private val EMAIL_REGEX = Regex("""[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,6}""")
    private val SCRIPT_TAG_REGEX = Regex("""<script\b[^>]*>([\s\S]*?)</script>""", RegexOption.IGNORE_CASE)
    private val STYLE_TAG_REGEX = Regex("""<style\b[^>]*>([\s\S]*?)</style>""", RegexOption.IGNORE_CASE)
    private val NOSCRIPT_TAG_REGEX = Regex("""<noscript\b[^>]*>([\s\S]*?)</noscript>""", RegexOption.IGNORE_CASE)
    private val HTML_COMMENT_REGEX = Regex("""<!--[\s\S]*?-->""")

    fun cleanHtmlContent(html: String?): String {
        if (html.isNullOrBlank()) return ""
        var cleaned = html
        cleaned = SCRIPT_TAG_REGEX.replace(cleaned, "")
        cleaned = STYLE_TAG_REGEX.replace(cleaned, "")
        cleaned = NOSCRIPT_TAG_REGEX.replace(cleaned, "")
        cleaned = HTML_COMMENT_REGEX.replace(cleaned, "")
        cleaned = removeSchemaOrgJson(cleaned)
        return cleaned.trim()
    }

    fun removeSchemaOrgJson(input: String): String {
        if (input.isBlank()) return ""
        if (!input.contains("@context", ignoreCase = true) && !input.contains("schema.org", ignoreCase = true)) {
            return input
        }

        var result = input
        var searchIndex = 0
        while (searchIndex < result.length) {
            val openBrace = result.indexOf('{', searchIndex)
            if (openBrace == -1) break

            val nextContext = result.indexOf("@context", openBrace, ignoreCase = true)
            if (nextContext != -1 && nextContext - openBrace < 120) {
                var depth = 0
                var closeIndex = -1
                var inString = false
                var isEscaped = false

                for (i in openBrace until result.length) {
                    val c = result[i]
                    if (c == '\\' && !isEscaped) {
                        isEscaped = true
                        continue
                    }
                    if (c == '"' && !isEscaped) {
                        inString = !inString
                    } else if (!inString) {
                        if (c == '{') {
                            depth++
                        } else if (c == '}') {
                            depth--
                            if (depth == 0) {
                                closeIndex = i
                                break
                            }
                        }
                    }
                    isEscaped = false
                }

                if (closeIndex != -1) {
                    val block = result.substring(openBrace, closeIndex + 1)
                    if (block.contains("schema.org", ignoreCase = true) || block.contains("JobPosting", ignoreCase = true)) {
                        var startCut = openBrace
                        var endCut = closeIndex + 1

                        val prefix = result.substring(maxOf(0, startCut - 10), startCut)
                        val pOpenIdx = prefix.lastIndexOf("<p", ignoreCase = true)
                        if (pOpenIdx != -1 && prefix.substring(pOpenIdx).endsWith(">")) {
                            startCut = maxOf(0, startCut - 10) + pOpenIdx
                        }
                        val suffix = result.substring(endCut, minOf(result.length, endCut + 10))
                        if (suffix.startsWith("</p>", ignoreCase = true)) {
                            endCut += 4
                        }

                        result = result.substring(0, startCut) + result.substring(endCut)
                        searchIndex = maxOf(0, startCut)
                        continue
                    }
                } else {
                    val lastBrace = result.lastIndexOf('}')
                    if (lastBrace > openBrace) {
                        val block = result.substring(openBrace, lastBrace + 1)
                        if (block.contains("schema.org", ignoreCase = true) &&
                            (block.contains("addressCountry", ignoreCase = true) || block.contains("identifier", ignoreCase = true) || block.contains("JobPosting", ignoreCase = true))
                        ) {
                            result = result.substring(0, openBrace) + result.substring(lastBrace + 1)
                            break
                        }
                    }
                }
            }
            searchIndex = openBrace + 1
        }

        // Secondary cleanup: regex for leftover schema fragments e.g. ", \"identifier\": { ... } }"
        val leftoverRegex = Regex("""(?:,\s*)?"(?:identifier|datePosted|validThrough|employmentType|hiringOrganization|jobLocation)":\s*\{[\s\S]*?\}\s*\}?""", RegexOption.IGNORE_CASE)
        result = leftoverRegex.replace(result, "")

        // Clean any empty paragraphs left behind
        result = result.replace(Regex("""<p>\s*</p>"""), "")

        return result
    }

    fun parseHtmlToPlainText(html: String?): String {
        if (html.isNullOrBlank()) return ""
        val cleaned = cleanHtmlContent(html)
        if (!cleaned.contains('<') && !cleaned.contains('&')) return cleaned.trim()
        return try {
            val spanned = Html.fromHtml(cleaned, Html.FROM_HTML_MODE_LEGACY)
            spanned.toString().trim()
        } catch (_: Exception) {
            HTML_TAG_REGEX.replace(cleaned, "")
                .replace("&amp;", "&")
                .replace("&#038;", "&")
                .replace("&#38;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#039;", "'")
                .replace("&apos;", "'")
                .replace("&#8211;", "–")
                .replace("&#8212;", "—")
                .replace("&#8217;", "’")
                .replace("&#8220;", "“")
                .replace("&#8221;", "”")
                .replace("&nbsp;", " ")
                .trim()
        }
    }

    /**
     * Formats job salary in Indian Rupees (₹).
     * Strictly avoids displaying invalid or dummy test values such as "₹2/month", "₹2", or "0".
     * Falls back safely to "Based on Experience" for missing, unverified, or unrealistically small values.
     */
    fun formatSalaryToRupees(salary: String?): String {
        if (salary.isNullOrBlank()) return "Based on Experience"
        val trimmed = salary.trim()
        val lower = trimmed.lowercase()

        // Handle placeholder and unverified terms
        if (lower in listOf("salary not disclosed", "not disclosed", "n/a", "none", "null", "0", "0.00", "salary negotiable", "negotiable", "as per company norms", "as per industry standards", "best in industry")) {
            return "Based on Experience"
        }

        // If explicitly "based on experience"
        if (lower.contains("based on experience") || lower.contains("as per experience")) {
            return "Based on Experience"
        }

        // Extract numerical values to validate realism
        val numbers = Regex("""\d[\d,.]*""").findAll(trimmed).mapNotNull { match ->
            val clean = match.value.replace(",", "").substringBefore(".")
            clean.toLongOrNull()
        }.toList()

        // If no digits found, check if meaningful text exists or fallback
        if (numbers.isEmpty()) {
            val cleanText = trimmed.replace("$", "").replace("₹", "").trim()
            return if (cleanText.isBlank()) "Based on Experience" else trimmed
        }

        val maxVal = numbers.maxOrNull() ?: 0L
        val isHourlyOrDaily = lower.contains("hour") || lower.contains("hr") || lower.contains("day") || lower.contains("shift")

        // Realistic monthly salary in Tamil Nadu is >= ₹500.
        // Catch dummy values like "2", "2/month", "₹2/month", "1", "0" and safely show "Based on Experience":
        if (maxVal < 500 && !isHourlyOrDaily) {
            return "Based on Experience"
        }

        var res = trimmed
        // Replace foreign currencies and text aliases
        res = res.replace(Regex("""(?i)\busd\s*"""), "₹")
        res = res.replace(Regex("""(?i)\binr\s*"""), "₹")
        res = res.replace(Regex("""(?i)\brs\.?\s*"""), "₹")
        res = res.replace("$", "₹")

        // Remove space between ₹ and digit e.g. "₹ 25000" -> "₹25000"
        res = res.replace(Regex("""₹\s+"""), "₹")
        // If suffix ₹ like "25000₹" or "25,000 ₹" -> "₹25,000"
        res = res.replace(Regex("""(\d+[\d,.]*)\s*₹"""), "₹$1")
        // Collapse consecutive ₹
        res = res.replace(Regex("""₹+"""), "₹")

        // If no ₹ is present in the string, prefix with ₹
        if (!res.contains("₹")) {
            res = "₹$res"
        }

        // If range like "₹15,000 - 25,000" or "₹15,000 to 25,000", ensure second number also has ₹
        res = res.replace(Regex("""(₹[\d,.]+)\s*([-\u2013\u2014]|to)\s*(?!₹)(\d[\d,.]*)""", RegexOption.IGNORE_CASE)) {
            "${it.groupValues[1]} ${it.groupValues[2]} ₹${it.groupValues[3]}"
        }

        // Final cleanup of duplicate ₹
        res = res.replace(Regex("""₹+"""), "₹").trim()

        // Additional safeguard against single/double digit month strings like "₹2/month"
        if (res.matches(Regex("""^₹\s*[0-9]{1,2}(\s*/\s*(month|pm|mo))?$""", RegexOption.IGNORE_CASE))) {
            return "Based on Experience"
        }

        return res
    }

    fun extractFeaturedImageUrl(embedded: WpEmbedded?): String? {
        val mediaList = embedded?.featuredMedia
        if (!mediaList.isNullOrEmpty()) {
            val first = mediaList.firstOrNull()
            val candidate = first?.mediaDetails?.sizes?.get("large")?.sourceUrl
                ?: first?.mediaDetails?.sizes?.get("medium")?.sourceUrl
                ?: first?.sourceUrl
            return sanitizeImageUrl(candidate)
        }
        return null
    }

    fun normalizeHttpsUrl(url: String?): String {
        if (url.isNullOrBlank()) return ""
        val trimmed = url.trim()
        val lower = trimmed.lowercase(Locale.US)
        return when {
            lower.startsWith("http://blogspud.com") || lower.startsWith("http://www.blogspud.com") ->
                "https://" + trimmed.substring("http://".length)
            else -> trimmed
        }
    }

    fun sanitizeImageUrl(url: String?): String? {
        if (url.isNullOrBlank()) return null
        val trimmed = normalizeHttpsUrl(url)
        // Reject dead Google proxy / usercontent proxy URLs (such as lh3.googleusercontent.com/proxy/...) that return 404
        val lower = trimmed.lowercase(Locale.US)
        if (lower.contains("googleusercontent.com") ||
            lower.contains("google.com/proxy") ||
            lower.contains("ggpht.com")
        ) {
            return null
        }
        if (!isValidHttpUrl(trimmed)) return null
        return trimmed
    }

    fun formatRelativeDate(isoDate: String): String {
        if (isoDate.isBlank()) return "Recently"
        return try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val date = inputFormat.parse(isoDate)
            if (date != null) {
                val outputFormat = SimpleDateFormat("MMM d, yyyy", Locale.US)
                outputFormat.format(date)
            } else {
                isoDate.split("T").firstOrNull() ?: isoDate
            }
        } catch (_: Exception) {
            isoDate.split("T").firstOrNull() ?: isoDate
        }
    }

    fun extractFirstPhone(text: String?): String {
        if (text.isNullOrBlank()) return ""
        // Check for tel: link in html
        val telMatch = Regex("""href=["']tel:([^"']+)["']""").find(text)
        if (telMatch != null) {
            return telMatch.groupValues[1].trim()
        }
        // Fallback to phone regex in text
        val match = PHONE_REGEX.find(text)
        return match?.value?.trim() ?: ""
    }

    fun extractFirstEmail(text: String?): String {
        if (text.isNullOrBlank()) return ""
        val mailtoMatch = Regex("""href=["']mailto:([^"']+)["']""").find(text)
        if (mailtoMatch != null) {
            return mailtoMatch.groupValues[1].trim()
        }
        val match = EMAIL_REGEX.find(text)
        return match?.value?.trim() ?: ""
    }

    fun extractApplyOnlineUrl(
        directCandidates: List<String?>,
        meta: Map<String, Any?>?,
        metas: Map<String, Any?>?,
        contentHtml: String?,
        jobPageUrl: String? = null
    ): String {
        // 1. Direct fields
        for (candidate in directCandidates) {
            val clean = normalizeHttpsUrl(candidate)
            if (isValidHttpUrl(clean)) {
                return clean
            }
        }

        // 2. Meta dictionaries
        val metaKeys = listOf(
            "apply_online",
            "_apply_online",
            "_job_apply_online",
            "_job_apply_url",
            "_application",
            "application_url",
            "_job_application_url",
            "job_apply_url",
            "apply_url"
        )
        for (dict in listOfNotNull(meta, metas)) {
            for (key in metaKeys) {
                val value = dict[key]
                val candidate = normalizeHttpsUrl(
                    when (value) {
                        is String -> value.trim()
                        is List<*> -> value.firstOrNull()?.toString()?.trim() ?: ""
                        else -> ""
                    }
                )
                if (isValidHttpUrl(candidate)) {
                    return candidate
                }
            }
        }

        // 3. Look for explicit apply link in HTML content
        if (!contentHtml.isNullOrBlank()) {
            val applyLinkRegex = Regex(
                """<a[^>]+href=["'](https?://[^"']+)["'][^>]*>(?:(?!</a>).)*?(?:apply|online|portal|register|submit|career)(?:(?!</a>).)*?</a>""",
                RegexOption.IGNORE_CASE
            )
            val match = applyLinkRegex.find(contentHtml)
            if (match != null) {
                val found = normalizeHttpsUrl(match.groupValues[1])
                if (isValidHttpUrl(found) && !isExcludedUrl(found)) {
                    return found
                }
            }
        }

        // 4. If jobPageUrl is provided and valid HTTP/HTTPS, fallback to it
        val normalizedJobPage = normalizeHttpsUrl(jobPageUrl)
        if (normalizedJobPage.isNotBlank() && isValidHttpUrl(normalizedJobPage)) {
            return normalizedJobPage
        }

        return ""
    }

    private fun isExcludedUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("facebook.com") ||
                lower.contains("whatsapp.com") ||
                lower.contains("twitter.com") ||
                lower.contains("linkedin.com/sharing") ||
                lower.contains("wp-admin") ||
                lower.contains("wp-login")
    }

    fun isValidHttpUrl(str: String?): Boolean {
        if (str.isNullOrBlank()) return false
        val trimmed = str.trim()
        val isHttp = trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
        return isHttp && trimmed.length > 8 && !trimmed.contains(" ") && !trimmed.contains("@")
    }

    private val PLACEHOLDER_EMPLOYER_NAMES = setOf(
        "join our team",
        "we are hiring",
        "hiring now",
        "urgent hiring",
        "open positions",
        "open position",
        "urgent opening",
        "job details",
        "immediate requirement",
        "vacancy",
        "vacancies",
        "n/a"
    )

    private val EMPLOYER_TABLE_REGEX = Regex(
        """<t[hd][^>]*>\s*(?:Employer|Company(?:\s*Name)?)\s*</t[hd]>\s*<td[^>]*>(.*?)</td>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    private val EMPLOYER_QUICK_ANSWER_REGEX = Regex(
        """Quick Answer:\s*</strong>\s*([^<]+?)\s+is\s+hiring""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    private val EMPLOYER_STRONG_LABEL_REGEX = Regex(
        """<(?:strong|b)>\s*(?:Employer|Company)(?:\s*Name)?\s*[:\-]?\s*</(?:strong|b)>\s*[:\-]?\s*([^<\n]+)""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    private val EMPLOYER_JSON_LD_REGEX = Regex(
        """"hiringOrganization"\s*:\s*\{[^}]*"name"\s*:\s*"([^"]+)"""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    fun isPlaceholderEmployerName(rawName: String?): Boolean {
        val decoded = parseHtmlToPlainText(rawName).trim()
        if (decoded.isBlank()) return true
        val normalized = decoded.trimEnd('!', '.', ':', ' ').lowercase()
        return normalized.isBlank() || normalized in PLACEHOLDER_EMPLOYER_NAMES
    }

    /**
     * Extracts the job-specific employer name from the listing's own HTML body or JSON-LD block.
     * Needed because WordPress `metas._job_employer_name` can return a stale/author-level
     * employer profile shared across multiple unrelated jobs.
     */
    fun extractEmployerNameFromContent(contentHtml: String?): String? {
        if (contentHtml.isNullOrBlank()) return null

        val candidates = sequenceOf(
            EMPLOYER_TABLE_REGEX.find(contentHtml)?.groupValues?.getOrNull(1),
            EMPLOYER_QUICK_ANSWER_REGEX.find(contentHtml)?.groupValues?.getOrNull(1),
            EMPLOYER_STRONG_LABEL_REGEX.find(contentHtml)?.groupValues?.getOrNull(1),
            EMPLOYER_JSON_LD_REGEX.find(contentHtml)?.groupValues?.getOrNull(1)
                ?.replace("\\u0026", "&")
                ?.replace("\\/", "/")
                ?.replace("\\\"", "\"")
        )

        return candidates
            .map { parseHtmlToPlainText(it).trim().trimEnd(':') }
            .firstOrNull { !isPlaceholderEmployerName(it) }
    }

    fun isValidWebOrMailUrl(str: String?): Boolean {
        if (str.isNullOrBlank()) return false
        val trimmed = str.trim()
        if (isValidHttpUrl(trimmed)) {
            return true
        }
        if (trimmed.startsWith("mailto:", ignoreCase = true)) {
            return trimmed.length > 7
        }
        if (EMAIL_REGEX.matches(trimmed)) {
            return true
        }
        return false
    }
}

