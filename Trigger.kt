package client

import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Trigger a DataFlow pipeline and poll until it
 * finishes. 2016: plain thread + sleep, the caller
 * runs this off the main thread.
 */
class Trigger(
    private val baseUrl: String,
    private val token: String
) {
    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .build()

    /** Returns the pipeline id. */
    fun start(pipeline: String, params: Map<String, String>): String {
        val url = HttpUrl.parse(baseUrl + "/pipelines")!!
            .newBuilder()
            .addQueryParameter("pipeline", pipeline)
            .build()
        val req = Request.Builder()
            .url(url)
            .post(org.json.JSONObject(params).toString()
                .toRequestBody("application/json; charset=utf-8"))
            .header("Authorization", "Bearer $token")
            .build()
        val resp = http.newCall(req).execute()
        val body = JSONObject(resp.body()!!.string())
        return body.getString("id")
    }

    /** Poll every [delayMs] until terminal state. */
    fun await(id: String, delayMs: Long = 2000,
              timeoutMs: Long = 10 * 60_000): String {
        val deadline = System.currentTimeMillis() + timeoutMs
        var state = "running"
        while (state == "running" || state == "pending") {
            if (System.currentTimeMillis() > deadline)
                throw TimeoutException("pipeline $id")
            Thread.sleep(delayMs)
            state = state(id)
        }
        return state
    }

    private fun state(id: String): String {
        val url = HttpUrl.parse(baseUrl + "/pipelines/$id")!!
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .build()
        val resp = http.newCall(req).execute()
        return JSONObject(resp.body()!!.string())
            .getString("state")
    }

    private fun String.toRequestBody(ct: String) =
        okhttp3.RequestBody.create(
            okhttp3.MediaType.parse(ct), toByteArray())
}
