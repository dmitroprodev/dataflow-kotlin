package client

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Minimal DataFlow REST client (2016): GET/POST with
 * a bearer token, JSON in, JSON out.
 */
class Client(
    private val baseUrl: String,
    private val token: String
) {
    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    fun get(path: String): JSONObject =
        JSONObject(send("GET", path, null)!!)

    fun post(path: String, body: Map<String, Any?>): JSONObject {
        val json = JSONObject(body)
        return JSONObject(send("POST", path, json.toString())!!)
    }

    private fun send(
        method: String, path: String, json: String?
    ): String? {
        val b = Request.Builder()
            .url(baseUrl + path)
            .header("Authorization", "Bearer $token")
        when (method) {
            "GET" -> b.get()
            "POST" -> b.post(
                json!!.toByteArray().toRequestBody(
                    "application/json; charset=utf-8"))
        }
        val resp: Response = http.newCall(b.build()).execute()
        val text = resp.body()!!.string()
        return if (resp.isSuccessful) text else null
    }

    private fun ByteArray.toRequestBody(ct: String) =
        okhttp3.RequestBody.create(
            okhttp3.MediaType.parse(ct), this)
}
