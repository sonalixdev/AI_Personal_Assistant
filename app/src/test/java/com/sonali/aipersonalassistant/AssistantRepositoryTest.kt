package com.sonali.aipersonalassistant

import com.sonali.aipersonalassistant.data.model.ChatRequest
import com.sonali.aipersonalassistant.data.model.ChatResponse
import com.sonali.aipersonalassistant.data.model.MessageRequest
import com.sonali.aipersonalassistant.data.model.PredictionResponse
import com.sonali.aipersonalassistant.data.remote.AssistantApi
import com.sonali.aipersonalassistant.data.repository.AssistantRepository
import kotlinx.coroutines.runBlocking
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class AssistantRepositoryTest {

    // Answers with each code in turn.
    private class FakeApi(
        private vararg val codes: Int,
        private val fromBackend: Boolean = false
    ) : AssistantApi {
        var calls = 0

        override suspend fun chat(request: ChatRequest): Response<ChatResponse> {
            val code = codes[calls++]
            return if (code == 200) {
                Response.success(ChatResponse("success", request.message, "Hi!", request.sessionId))
            } else {
                val raw = okhttp3.Response.Builder()
                    .code(code)
                    .message("Error")
                    .protocol(Protocol.HTTP_1_1)
                    .request(Request.Builder().url("http://localhost/").build())
                if (fromBackend) raw.header("x-render-origin-server", "uvicorn")
                Response.error(ResponseBody.create(null, ""), raw.build())
            }
        }

        override suspend fun health(): Response<ResponseBody> = error("Not used")

        override suspend fun predictIntent(request: MessageRequest): Response<PredictionResponse> =
            error("Not used")
    }

    @Test
    fun retriesWhileServerIsUnavailable() = runBlocking {
        val api = FakeApi(502, 200)
        assertEquals("Hi!", AssistantRepository(api).chat("Hello", "id"))
        assertEquals(2, api.calls)
    }

    @Test
    fun doesNotRetryErrorsFromTheBackend() = runBlocking {
        val api = FakeApi(502, fromBackend = true)
        val result = runCatching { AssistantRepository(api).chat("Hello", "id") }
        assertTrue(result.isFailure)
        assertEquals(1, api.calls)
    }

    @Test
    fun doesNotRetryOtherErrors() = runBlocking {
        val api = FakeApi(500)
        val result = runCatching { AssistantRepository(api).chat("Hello", "id") }
        assertTrue(result.isFailure)
        assertEquals(1, api.calls)
    }
}
