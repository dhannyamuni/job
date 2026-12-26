package com.tnblogspud.com.data.api

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * WordPress REST API Service for Blogspud Job Portal.
 * Exclusively provides access to:
 * 1. https://blogspud.com/wp-json/wp/v2/job_listing
 * 2. https://blogspud.com/wp-json/wp/v2/employer
 * 3. https://blogspud.com/wp-json/wp/v2/candidate
 */
interface BlogspudApiService {

    // 1. Job Listings Endpoints
    // Uses wp/v2/search?subtype=job_listing&_embed=1 to fetch all published vacancies (e.g. 295 jobs)
    @GET("wp-json/wp/v2/search")
    suspend fun searchJobListings(
        @Query("subtype") subtype: String = "job_listing",
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20,
        @Query("search") search: String? = null,
        @Query("_embed") embed: String = "1",
        @Header("Cache-Control") cacheControl: String? = null
    ): Response<List<WpSearchJobResult>>

    @GET("wp-json/wp/v2/job_listing")
    suspend fun getJobListings(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20,
        @Query("search") search: String? = null,
        @Query("job_listing_location") locationId: Long? = null,
        @Query("job_listing_category") categoryId: Long? = null,
        @Query("job_listing_type") jobTypeId: Long? = null,
        @Query("_embed") embed: String? = null,
        @Header("Cache-Control") cacheControl: String? = null
    ): Response<List<WpJobResponse>>

    // Taxonomy Filter Endpoints
    @GET("wp-json/wp/v2/job_listing_location")
    suspend fun getJobLocations(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 100,
        @Query("hide_empty") hideEmpty: Boolean = false,
        @Header("Cache-Control") cacheControl: String? = null
    ): Response<List<WpTerm>>

    @GET("wp-json/wp/v2/job_listing_category")
    suspend fun getJobCategories(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 100,
        @Query("hide_empty") hideEmpty: Boolean = false,
        @Header("Cache-Control") cacheControl: String? = null
    ): Response<List<WpTerm>>

    @GET("wp-json/wp/v2/categories")
    suspend fun getWordPressCategories(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 100,
        @Query("hide_empty") hideEmpty: Boolean = false,
        @Header("Cache-Control") cacheControl: String? = null
    ): Response<List<WpTerm>>

    @GET("wp-json/wp/v2/job_listing_type")
    suspend fun getJobTypes(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 100,
        @Query("hide_empty") hideEmpty: Boolean = false,
        @Header("Cache-Control") cacheControl: String? = null
    ): Response<List<WpTerm>>

    @GET("wp-json/wp/v2/job_listing/{id}")
    suspend fun getJobListingById(
        @Path("id") id: Long,
        @Query("_embed") embed: String = "1",
        @Header("Cache-Control") cacheControl: String? = null
    ): Response<WpJobResponse>

    // 2. Employers Endpoints
    @GET("wp-json/wp/v2/search")
    suspend fun searchEmployers(
        @Query("subtype") subtype: String = "employer",
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20,
        @Query("search") search: String? = null,
        @Query("_embed") embed: String = "1",
        @Header("Cache-Control") cacheControl: String? = null
    ): Response<List<WpSearchEmployerResult>>

    @GET("wp-json/wp/v2/employer")
    suspend fun getEmployers(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20,
        @Query("search") search: String? = null,
        @Query("_embed") embed: String? = null,
        @Header("Cache-Control") cacheControl: String? = null
    ): Response<List<WpEmployerResponse>>

    @GET("wp-json/wp/v2/employer/{id}")
    suspend fun getEmployerById(
        @Path("id") id: Long,
        @Query("_embed") embed: String = "1",
        @Header("Cache-Control") cacheControl: String? = null
    ): Response<WpEmployerResponse>

    // 3. Candidates Endpoint
    @GET("wp-json/wp/v2/candidate")
    suspend fun getCandidates(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20,
        @Query("search") search: String? = null,
        @Query("_embed") embed: String? = null,
        @Header("Cache-Control") cacheControl: String? = null
    ): Response<List<WpCandidateResponse>>

    @GET("wp-json/wp/v2/candidate/{id}")
    suspend fun getCandidateById(
        @Path("id") id: Long,
        @Query("_embed") embed: String = "1",
        @Header("Cache-Control") cacheControl: String? = null
    ): Response<WpCandidateResponse>
}

