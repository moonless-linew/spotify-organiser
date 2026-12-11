package ru.linew.spotify.organiser.network

import io.ktor.client.HttpClient
import io.ktor.client.request.forms.submitForm
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

class SpotifyAccountsApi(private val client: HttpClient) {
    suspend fun exchange(clientId: String, redirectUri: String, code: String, verifier: String) =
        requestToken(
            Parameters.build {
                append("grant_type", "authorization_code")
                append("client_id", clientId)
                append("redirect_uri", redirectUri)
                append("code", code)
                append("code_verifier", verifier)
            }
        )

    suspend fun refresh(clientId: String, refreshToken: String) =
        requestToken(
            Parameters.build {
                append("grant_type", "refresh_token")
                append("client_id", clientId)
                append("refresh_token", refreshToken)
            }
        )

    private suspend fun requestToken(form: Parameters): SpotifyAccessToken {
        val response = client.submitForm("https://accounts.spotify.com/api/token", form)
        val text = response.bodyAsText()
        if (
            response.status == HttpStatusCode.BadRequest &&
            runCatching {
                Json.parseToJsonElement(text).jsonObject["error"]?.jsonPrimitive?.content
            }
                .getOrNull() == "invalid_grant"
        ) {
            throw SpotifyGrantExpired()
        }
        check(response.status.isSuccess()) {
            "Spotify token request failed (${response.status.value})"
        }
        val body = Json.parseToJsonElement(text).jsonObject
        val value = body.getValue("access_token").jsonPrimitive
        val lifetime = body.getValue("expires_in").jsonPrimitive.long
        val refresh = body["refresh_token"]?.jsonPrimitive
        require(value.isString && value.content.isNotBlank() && lifetime > 0)
        require(refresh == null || (refresh.isString && refresh.content.isNotBlank()))
        require(
            body.getValue("token_type").jsonPrimitive.content.equals("Bearer", ignoreCase = true)
        )
        return SpotifyAccessToken(
            value.content,
            lifetime,
            refresh?.content,
            body["scope"]?.jsonPrimitive?.content,
        )
    }
}
