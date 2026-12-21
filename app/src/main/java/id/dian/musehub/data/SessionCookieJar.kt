package id.dian.musehub.data

import kotlinx.serialization.Serializable

@Serializable
data class SessionCookieJar(
    val domains: Map<String, Map<String, String>> = emptyMap()
)
