package nl.rensjaspers.kijkkast.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.HttpClientOptions
import org.jellyfin.sdk.api.client.HttpMethod
import org.jellyfin.sdk.api.client.RawResponse
import org.jellyfin.sdk.api.client.exception.InvalidStatusException
import org.jellyfin.sdk.api.sockets.SocketApi
import org.jellyfin.sdk.model.ClientInfo
import org.jellyfin.sdk.model.DeviceInfo

class SessionApiClient(private val client: ApiClient, private val rejectToken: (String) -> Unit) : ApiClient() {
    override val baseUrl: String? get() = client.baseUrl
    override val accessToken: String? get() = client.accessToken
    override val clientInfo: ClientInfo get() = client.clientInfo
    override val deviceInfo: DeviceInfo get() = client.deviceInfo
    override val httpClientOptions: HttpClientOptions get() = client.httpClientOptions
    override val webSocket: SocketApi get() = client.webSocket

    override fun update(baseUrl: String?, accessToken: String?, clientInfo: ClientInfo, deviceInfo: DeviceInfo) {
        client.update(baseUrl, accessToken, clientInfo, deviceInfo)
    }

    override suspend fun request(
        method: HttpMethod,
        pathTemplate: String,
        pathParameters: Map<String, Any?>,
        queryParameters: Map<String, Any?>,
        requestBody: Any?,
    ): RawResponse {
        val usedToken = accessToken
        try {
            return withContext(Dispatchers.IO) { client.request(method, pathTemplate, pathParameters, queryParameters, requestBody) }
        } catch (error: InvalidStatusException) {
            reportRejection(error, usedToken)
            throw error
        }
    }

    private fun reportRejection(error: InvalidStatusException, usedToken: String?) {
        if (error.status == UNAUTHORIZED && usedToken != null) {
            rejectToken(usedToken)
        }
    }

    private companion object {
        const val UNAUTHORIZED = 401
    }
}
