package com.jyeyeyej.achacha.data.bus.common

import com.jyeyeyej.achacha.domain.model.RelayConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

class RelayApiClient(
    private val configProvider: suspend () -> RelayConfig,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build(),
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val allowHttpForTests: Boolean = false,
) {
    suspend fun <T> get(
        path: String,
        parameters: Map<String, String>,
        deserializer: DeserializationStrategy<RelayEnvelope<T>>,
    ): T = withContext(Dispatchers.IO) {
        val config = configProvider()
        require(config.isConfigured || allowHttpForTests) { "HTTPS 중계 서버 주소를 먼저 설정해 주세요." }
        val base = config.baseUrl.trimEnd('/').toHttpUrl()
        require(base.isHttps || allowHttpForTests) { "중계 서버는 HTTPS 주소만 사용할 수 있습니다." }
        val builder = base.newBuilder().addPathSegments(path.trimStart('/'))
        parameters.forEach { (name, value) -> builder.addQueryParameter(name, value) }
        val request = Request.Builder()
            .url(builder.build())
            .apply { if (config.accessToken.isNotBlank()) header("Authorization", "Bearer ${config.accessToken}") }
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException(
                    when (response.code) {
                        401 -> "중계 서버 인증에 실패했습니다."
                        429 -> "요청이 너무 많습니다. 잠시 후 다시 시도해 주세요."
                        in 500..599 -> "버스 API 중계 서버에 문제가 있습니다."
                        else -> "버스 정보를 불러오지 못했습니다."
                    },
                )
            }
            runCatching { json.decodeFromString(deserializer, body).data }
                .getOrElse { throw IOException("중계 서버 응답 형식을 확인할 수 없습니다.") }
        }
    }
}
