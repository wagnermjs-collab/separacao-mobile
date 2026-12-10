package br.com.mundoembalagens.entregas

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class ApiError(msg: String, val sessao: Boolean = false) : Exception(msg)

/** Cliente mínimo do Supabase (Auth + PostgREST) — mesmo projeto e funções do app web. */
object Sb {
    const val URL = "https://cmfifxqawqkolgaynqmy.supabase.co"
    const val KEY = "sb_publishable_31iky5xUo_pEyWo-s2mVNg_wdtrh1cb"

    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .build()
    private lateinit var prefs: SharedPreferences

    var access: String? = null
        private set
    private var refresh: String? = null
    var userId: String? = null
        private set
    var email: String? = null
        private set

    fun init(ctx: Context) {
        prefs = ctx.getSharedPreferences("sb", Context.MODE_PRIVATE)
        access = prefs.getString("a", null)
        refresh = prefs.getString("r", null)
        userId = prefs.getString("u", null)
        email = prefs.getString("e", null)
    }

    val logged: Boolean get() = access != null && userId != null

    private fun setSession(j: JSONObject) {
        access = j.getString("access_token")
        val r = j.optString("refresh_token", "")
        if (r.isNotBlank()) refresh = r
        j.optJSONObject("user")?.let { u ->
            userId = u.getString("id")
            email = u.optString("email", email ?: "")
        }
        prefs.edit().putString("a", access).putString("r", refresh).putString("u", userId).putString("e", email).apply()
    }

    fun logout() {
        access = null; refresh = null; userId = null
        prefs.edit().clear().apply()
    }

    private fun run1(req: Request): Pair<Int, String> =
        http.newCall(req).execute().use { it.code to (it.body?.string() ?: "") }

    private fun errMsg(t: String, code: Int): String = try {
        val j = JSONObject(t)
        listOf("message", "error_description", "msg", "error").map { j.optString(it, "") }.firstOrNull { it.isNotBlank() } ?: "Erro $code"
    } catch (e: Exception) {
        "Erro $code"
    }

    suspend fun login(em: String, pw: String) = withContext(Dispatchers.IO) {
        val body = JSONObject().put("email", em).put("password", pw).toString().toRequestBody(jsonType)
        val (code, t) = run1(
            Request.Builder().url("$URL/auth/v1/token?grant_type=password").header("apikey", KEY).post(body).build()
        )
        if (code !in 200..299) throw ApiError(if (code == 400) "E-mail ou senha inválidos." else errMsg(t, code))
        setSession(JSONObject(t))
    }

    private fun refreshNow(): Boolean {
        val r = refresh ?: return false
        if (r.isBlank()) return false
        val body = JSONObject().put("refresh_token", r).toString().toRequestBody(jsonType)
        val (code, t) = run1(
            Request.Builder().url("$URL/auth/v1/token?grant_type=refresh_token").header("apikey", KEY).post(body).build()
        )
        if (code !in 200..299) return false
        setSession(JSONObject(t))
        return true
    }

    private suspend fun exec(mk: () -> Request): String = withContext(Dispatchers.IO) {
        var res = run1(mk())
        if (res.first == 401 && refreshNow()) res = run1(mk())
        if (res.first == 401) throw ApiError("Sessão expirada. Entre novamente.", sessao = true)
        if (res.first !in 200..299) throw ApiError(errMsg(res.second, res.first))
        res.second
    }

    private fun base(url: String, schema: String) = Request.Builder().url(url)
        .header("apikey", KEY)
        .header("Authorization", "Bearer ${access ?: KEY}")
        .header("Accept-Profile", schema)
        .header("Content-Profile", schema)

    /** Chama uma função RPC do schema staging. Retorna o JSON bruto. */
    suspend fun rpc(fn: String, args: JSONObject = JSONObject()): String =
        exec { base("$URL/rest/v1/rpc/$fn", "staging").post(args.toString().toRequestBody(jsonType)).build() }

    /** Envia um arquivo ao Storage (bucket privado). Retorna o caminho gravado. */
    suspend fun upload(bucket: String, path: String, bytes: ByteArray, mime: String = "image/jpeg"): String {
        exec {
            Request.Builder().url("$URL/storage/v1/object/$bucket/$path")
                .header("apikey", KEY)
                .header("Authorization", "Bearer ${access ?: KEY}")
                .header("x-upsert", "true")
                .post(bytes.toRequestBody(mime.toMediaType()))
                .build()
        }
        return path
    }

    /** GET no PostgREST (ex.: "pick_lista?select=*&id=eq.X"). */
    suspend fun select(path: String, schema: String = "staging"): JSONArray =
        JSONArray(exec { base("$URL/rest/v1/$path", schema).get().build() })
}
