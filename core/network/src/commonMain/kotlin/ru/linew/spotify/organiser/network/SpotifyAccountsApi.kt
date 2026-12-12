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
import ru.linew.spotify.organiser.common.runCatchingCancellable

class SpotifyAccountsApi(private val client: HttpClient) {
    suspend fun exchange(clientId: String, redirectUri: String, code: String, verifier: String) =
        requestToken(
            Parameters.build {
                append(GRANT_TYPE, AUTHORIZATION_CODE)
                append(CLIENT_ID, clientId)
                append(REDIRECT_URI, redirectUri)
                append(CODE, code)
                append(CODE_VERIFIER, verifier)
            }
        )

    suspend fun refresh(clientId: String, refreshToken: String) =
        requestToken(
            Parameters.build {
                append(GRANT_TYPE, REFRESH_TOKEN)
                append(CLIENT_ID, clientId)
                append(REFRESH_TOKEN, refreshToken)
            }
        )

    private suspend fun requestToken(form: Parameters): SpotifyAccessToken {
        val response = client.submitForm(TOKEN_URL, form)
        val text = response.bodyAsText()
        if (
            response.status == HttpStatusCode.BadRequest &&
            runCatchingCancellable {
                Json.parseToJsonElement(text).jsonObject[ERROR]?.jsonPrimitive?.content
            }
                .getOrNull() == INVALID_GRANT
        ) {
            throw SpotifyGrantExpired()
        }
        check(response.status.isSuccess()) {
            TOKEN_REQUEST_FAILED + response.status.value + ')'
        }
        val body = Json.parseToJsonElement(text).jsonObject
        val value = body.getValue(ACCESS_TOKEN).jsonPrimitive
        val lifetime = body.getValue(EXPIRES_IN).jsonPrimitive.long
        val refresh = body[REFRESH_TOKEN]?.jsonPrimitive
        require(value.isString && value.content.isNotBlank() && lifetime > 0)
        require(refresh == null || (refresh.isString && refresh.content.isNotBlank()))
        require(
            body.getValue(TOKEN_TYPE).jsonPrimitive.content.equals(BEARER, ignoreCase = true)
        )
        return SpotifyAccessToken(
            value.content,
            lifetime,
            refresh?.content,
            body[SCOPE]?.jsonPrimitive?.content,
        )
    }

    private companion object {
        const val GRANT_TYPE = "grant_type"
        const val AUTHORIZATION_CODE = "authorization_code"
        const val CLIENT_ID = "client_id"
        const val REDIRECT_URI = "redirect_uri"
        const val CODE = "code"
        const val CODE_VERIFIER = "code_verifier"
        const val REFRESH_TOKEN = "refresh_token"
        const val ERROR = "error"
        const val INVALID_GRANT = "invalid_grant"
        const val ACCESS_TOKEN = "access_token"
        const val EXPIRES_IN = "expires_in"
        const val TOKEN_TYPE = "token_type"
        const val SCOPE = "scope"
        const val TOKEN_URL = "https://accounts.spotify.com/api/token"
        const val BEARER = "Bearer"
        const val TOKEN_REQUEST_FAILED = "Spotify token request failed ("
    }
}
