package com.tnblogspud.com.data.api

import okhttp3.Credentials
import okhttp3.Interceptor
import okhttp3.Response

/**
 * OkHttp Interceptor that appends a modern mobile browser User-Agent and standard JSON headers
 * to outgoing WordPress REST API requests. Only attaches HTTP Basic Authorization when valid
 * credentials have been explicitly configured, and automatically clears & falls back to
 * unauthenticated public requests if credentials return 401/403.
 */
class WordPressAuthInterceptor(
    private var username: String = "",
    private var applicationPassword: String = ""
) : Interceptor {

    companion object {
        const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36 BlogspudApp/2.0"
    }

    @Volatile
    private var cachedAuthHeader: String? = generateAuthHeader(username, applicationPassword)

    fun hasCredentials(): Boolean = cachedAuthHeader != null

    fun updateCredentials(user: String, pass: String) {
        this.username = user.trim()
        this.applicationPassword = pass.trim()
        this.cachedAuthHeader = generateAuthHeader(this.username, this.applicationPassword)
    }

    fun clearCredentials() {
        this.username = ""
        this.applicationPassword = ""
        this.cachedAuthHeader = null
    }

    private fun generateAuthHeader(user: String, pass: String): String? {
        return if (user.isNotBlank() && pass.isNotBlank()) {
            Credentials.basic(user, pass)
        } else {
            null
        }
    }

    private fun isTrustedBlogspudHost(request: okhttp3.Request): Boolean {
        val url = request.url
        if (!url.scheme.equals("https", ignoreCase = true)) return false
        val host = url.host.lowercase()
        return host == "blogspud.com" || host.endsWith(".blogspud.com")
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val existingAccept = originalRequest.header("Accept")

        val requestBuilder = originalRequest.newBuilder()
            .header("User-Agent", DEFAULT_USER_AGENT)
            .header("Accept", existingAccept ?: "application/json, text/plain, */*")
            .header("Accept-Language", "en-US,en;q=0.9")

        // Only append Authorization for HTTPS requests to blogspud.com hosts
        val authHeader = cachedAuthHeader
        val shouldAttachAuth = originalRequest.header("Authorization") == null &&
            authHeader != null &&
            isTrustedBlogspudHost(originalRequest)
        if (shouldAttachAuth) {
            requestBuilder.header("Authorization", authHeader)
        }

        val response = chain.proceed(requestBuilder.build())

        // If server returns 401 Unauthorized or 403 Forbidden with our auth header,
        // clear the rejected credentials so future requests don't fail, and retry publicly.
        if ((response.code == 401 || response.code == 403) && shouldAttachAuth) {
            clearCredentials()
            response.close()
            val unauthenticatedRequest = originalRequest.newBuilder()
                .header("User-Agent", DEFAULT_USER_AGENT)
                .header("Accept", existingAccept ?: "application/json, text/plain, */*")
                .header("Accept-Language", "en-US,en;q=0.9")
                .removeHeader("Authorization")
                .build()
            return chain.proceed(unauthenticatedRequest)
        }

        return response
    }
}
