package com.tnblogspud.com.data.api

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.tnblogspud.com.BuildConfig
import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.ConnectionPool
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.io.IOException
import java.lang.reflect.Type
import java.util.concurrent.TimeUnit

/**
 * Moshi adapter factory that gracefully handles WordPress/PHP's habit of serializing
 * empty associative arrays as JSON arrays (`[]`) instead of objects (`{}`), e.g.
 * `"meta": []`, `"metas": []`, `"media_details": []`, `"sizes": []`, or `"_embedded": []`.
 */
internal class WpFlexibleObjectAdapterFactory : JsonAdapter.Factory {
    private val flexibleObjectTypes = setOf(
        WpMediaDetails::class.java,
        WpEmbedded::class.java,
        WpFeaturedMedia::class.java,
        WpRendered::class.java,
        WpSearchJobEmbedded::class.java,
        WpSearchEmployerEmbedded::class.java
    )

    override fun create(
        type: Type,
        annotations: MutableSet<out Annotation>,
        moshi: Moshi
    ): JsonAdapter<*>? {
        if (annotations.isNotEmpty()) return null
        val rawType = Types.getRawType(type)
        val isMap = Map::class.java.isAssignableFrom(rawType)
        val isFlexibleWpObject = rawType in flexibleObjectTypes
        if (!isMap && !isFlexibleWpObject) return null

        val delegate = moshi.nextAdapter<Any>(this, type, annotations)
        return object : JsonAdapter<Any>() {
            override fun fromJson(reader: JsonReader): Any? {
                return when (reader.peek()) {
                    JsonReader.Token.NULL -> reader.nextNull()
                    JsonReader.Token.BEGIN_OBJECT -> delegate.fromJson(reader)
                    else -> {
                        // WordPress/PHP returned [] or a scalar where an object/map was expected
                        reader.skipValue()
                        if (isMap) emptyMap<Any?, Any?>() else null
                    }
                }
            }

            override fun toJson(writer: JsonWriter, value: Any?) {
                delegate.toJson(writer, value)
            }
        }
    }
}

object RetrofitClient {
    private const val BASE_URL = "https://blogspud.com/"

    val authInterceptor = WordPressAuthInterceptor()
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun setCredentials(username: String, applicationPassword: String) {
        authInterceptor.updateCredentials(username, applicationPassword)
    }

    fun clearCredentials() {
        authInterceptor.clearCredentials()
    }

    internal fun createMoshi(): Moshi {
        return Moshi.Builder()
            .add(WpFlexibleObjectAdapterFactory())
            .add(KotlinJsonAdapterFactory())
            .build()
    }

    private val moshi: Moshi by lazy { createMoshi() }

    private fun isNetworkAvailable(context: Context?): Boolean {
        if (context == null) return true
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val activeNetwork = cm.activeNetwork ?: return false
            val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return false
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Throwable) {
            true
        }
    }

    val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

        val dispatcher = okhttp3.Dispatcher().apply {
            maxRequests = 64
            maxRequestsPerHost = 16
        }

        val builder = OkHttpClient.Builder()
            .dispatcher(dispatcher)
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .callTimeout(55, TimeUnit.SECONDS)
            .connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS))
            .retryOnConnectionFailure(true)
            .addInterceptor(authInterceptor)
            // Offline cache & transient-error resilience for idempotent GET requests
            .addInterceptor { chain ->
                val request = chain.request()
                val isGet = request.method.equals("GET", ignoreCase = true)
                val isForceRefresh = request.header("Cache-Control")?.contains("no-cache", ignoreCase = true) == true

                // If device is offline and we have a disk cache, serve cached GET response immediately
                if (isGet && !isForceRefresh && appContext != null && !isNetworkAvailable(appContext)) {
                    val offlineReq = request.newBuilder()
                        .cacheControl(
                            CacheControl.Builder()
                                .onlyIfCached()
                                .maxStale(7, TimeUnit.DAYS)
                                .build()
                        )
                        .build()
                    val cachedResp = chain.proceed(offlineReq)
                    if (cachedResp.code != 504) {
                        return@addInterceptor cachedResp
                    }
                    cachedResp.close()
                }

                try {
                    var response = chain.proceed(request)
                    // Retry once on transient Cloudflare/origin gateway errors for GET requests
                    if (isGet && response.code in listOf(502, 503, 504)) {
                        response.close()
                        try {
                            Thread.sleep(350L)
                        } catch (_: InterruptedException) {
                        }
                        response = chain.proceed(request)
                    }
                    response
                } catch (e: IOException) {
                    if (isGet) {
                        // One clean retry on transient socket/connection glitches if device appears online
                        val retryException: IOException = if (isNetworkAvailable(appContext)) {
                            try {
                                Thread.sleep(300L)
                                return@addInterceptor chain.proceed(request)
                            } catch (retryErr: IOException) {
                                retryErr
                            } catch (_: InterruptedException) {
                                e
                            }
                        } else {
                            e
                        }

                        // Transparently fall back to cached GET response if available
                        if (appContext != null) {
                            try {
                                val fallbackReq = request.newBuilder()
                                    .cacheControl(
                                        CacheControl.Builder()
                                            .onlyIfCached()
                                            .maxStale(7, TimeUnit.DAYS)
                                            .build()
                                    )
                                    .build()
                                val cachedResp = chain.proceed(fallbackReq)
                                if (cachedResp.isSuccessful) {
                                    return@addInterceptor cachedResp
                                }
                                cachedResp.close()
                            } catch (_: Exception) {
                            }
                        }
                        throw retryException
                    }
                    throw e
                }
            }
            .addInterceptor(logging)

        appContext?.let { ctx ->
            try {
                val httpCacheDir = File(ctx.cacheDir, "http_cache")
                val cacheSize = 40L * 1024 * 1024 // 40 MB
                builder.cache(Cache(httpCacheDir, cacheSize))

                // Network cache interceptor: normalize WordPress no-cache headers so GET responses
                // are stored in OkHttp's disk cache for fast repeat loads and offline fallback.
                builder.addNetworkInterceptor { chain ->
                    val request = chain.request()
                    val response = chain.proceed(request)
                    if (request.method.equals("GET", ignoreCase = true) && response.isSuccessful) {
                        response.newBuilder()
                            .removeHeader("Pragma")
                            .removeHeader("Expires")
                            .removeHeader("Cache-Control")
                            .header("Cache-Control", "public, max-age=300, max-stale=604800") // 5 min fresh, 7d offline stale
                            .build()
                    } else {
                        response
                    }
                }
            } catch (_: Exception) {
            }
        }

        builder.build()
    }

    val apiService: BlogspudApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi).asLenient())
            .build()
            .create(BlogspudApiService::class.java)
    }

    /**
     * Dedicated OkHttpClient for Coil image loading.
     * Uses standard User-Agent without attaching WordPress basic auth headers to 3rd-party image CDNs.
     */
    val imageOkHttpClient: OkHttpClient by lazy {
        val dispatcher = okhttp3.Dispatcher().apply {
            maxRequests = 64
            maxRequestsPerHost = 16
        }

        OkHttpClient.Builder()
            .dispatcher(dispatcher)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS))
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", WordPressAuthInterceptor.DEFAULT_USER_AGENT)
                    .build()
                chain.proceed(request)
            }
            .build()
    }
}


