package com.tnblogspud.com

import com.tnblogspud.com.data.api.WpJobResponse
import com.tnblogspud.com.data.api.WpParserUtils
import com.tnblogspud.com.data.api.WpRendered
import com.tnblogspud.com.data.db.BookmarkDao
import com.tnblogspud.com.data.db.BookmarkEntity
import com.tnblogspud.com.data.repository.BlogspudRepository
import com.tnblogspud.com.data.api.BlogspudApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.lang.reflect.Proxy

@RunWith(RobolectricTestRunner::class)
class EmployerResolutionTest {

    private fun createRepository(): BlogspudRepository {
        val dummyApi = Proxy.newProxyInstance(
            BlogspudApiService::class.java.classLoader,
            arrayOf(BlogspudApiService::class.java)
        ) { _, _, _ -> throw UnsupportedOperationException() } as BlogspudApiService

        val dummyDao = object : BookmarkDao {
            override fun getAllBookmarks(): Flow<List<BookmarkEntity>> = emptyFlow()
            override fun getBookmarksByType(type: String): Flow<List<BookmarkEntity>> = emptyFlow()
            override suspend fun insertBookmark(bookmark: BookmarkEntity) = Unit
            override suspend fun deleteBookmark(id: Long, itemType: String) = Unit
            override fun isBookmarked(id: Long, itemType: String): Flow<Boolean> = emptyFlow()
            override suspend fun isBookmarkedDirect(id: Long, itemType: String): Boolean = false
        }

        return BlogspudRepository(dummyApi, dummyDao)
    }

    @Test
    fun mapJob_prefersTableEmployerOverStaleAuthorLevelMeta() {
        val repo = createRepository()
        val pdManager = WpJobResponse(
            id = 16514,
            title = WpRendered("Pd Manager"),
            content = WpRendered(
                """
                <p><strong>Quick Answer:</strong> Classic Polo is hiring for Pd Manager in Tiruppur.</p>
                <table><tr><th>Job Role</th><td>Pd Manager</td></tr><tr><th>Employer</th><td>Classic Polo</td></tr></table>
                """.trimIndent()
            ),
            metas = mapOf("_job_employer_name" to "Dinesh Textile Mills")
        )
        val patternMaster = WpJobResponse(
            id = 16451,
            title = WpRendered("Pattern Master"),
            content = WpRendered(
                """
                <p><strong>Quick Answer:</strong> Mpm Textile Pvt Ltd is hiring for Pattern Master in Tiruppur.</p>
                <table><tr><th>Job Role</th><td>Pattern Master</td></tr><tr><th>Employer</th><td>Mpm Textile Pvt Ltd</td></tr></table>
                """.trimIndent()
            ),
            metas = mapOf("_job_employer_name" to "Dinesh Textile Mills")
        )

        assertEquals("Classic Polo", repo.mapJob(pdManager).companyName)
        assertEquals("Mpm Textile Pvt Ltd", repo.mapJob(patternMaster).companyName)
    }

    @Test
    fun mapJob_fallsBackToMetaWhenContentEmployerIsPlaceholder() {
        val repo = createRepository()
        val job = WpJobResponse(
            id = 16082,
            title = WpRendered("Pattern Master"),
            content = WpRendered(
                """
                <ul><li><strong>Company:</strong> Open Positions:</li></ul>
                <script type="application/ld+json">{"@type":"JobPosting","hiringOrganization":{"@type":"Organization","name":"Open Positions:"}}</script>
                """.trimIndent()
            ),
            metas = mapOf("_job_employer_name" to "Confidential Employer")
        )

        assertEquals("Confidential Employer", repo.mapJob(job).companyName)
    }

    @Test
    fun mapJob_prefersExplicitCompanyNameAndDecodesJsonLdEntities() {
        val repo = createRepository()
        val withExplicit = WpJobResponse(
            id = 1,
            title = WpRendered("Merchandiser"),
            companyName = "Explicit Garments",
            content = WpRendered("""<table><tr><th>Employer</th><td>Other Unit</td></tr></table>"""),
            metas = mapOf("_job_employer_name" to "Dinesh Textile Mills")
        )
        assertEquals("Explicit Garments", repo.mapJob(withExplicit).companyName)

        val jsonLdOnly = WpJobResponse(
            id = 2,
            title = WpRendered("QC"),
            content = WpRendered(
                """<script type="application/ld+json">{"hiringOrganization":{"@type":"Organization","name":"S \u0026 S Knitwear &#038; Exports"}}</script>"""
            ),
            metas = mapOf("_job_employer_name" to "Dinesh Textile Mills")
        )
        assertEquals("S & S Knitwear & Exports", repo.mapJob(jsonLdOnly).companyName)
        assertEquals("Classic Polo", WpParserUtils.extractEmployerNameFromContent(
            """<p><strong>Quick Answer:</strong> Classic Polo is hiring for Pd Manager.</p>"""
        ))
    }
}
