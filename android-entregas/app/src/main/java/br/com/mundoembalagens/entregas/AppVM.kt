package br.com.mundoembalagens.entregas

import android.annotation.SuppressLint
import android.app.Application
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

data class Msg(val text: String, val err: Boolean, val id: Long = System.nanoTime())

/** Dados digitados na baixa de uma entrega. */
class Baixa(
    val status: String,
    val recebedor: String,
    val doc: String,
    val motivo: String,
    val obs: String,
    val foto: ByteArray?,
    val assinatura: ByteArray?
)

class AppVM(app: Application) : AndroidViewModel(app) {
    private val vib = app.getSystemService(Vibrator::class.java)

    var logged by mutableStateOf(Sb.logged)
    var perfil by mutableStateOf<JSONObject?>(null)
    var loading by mutableStateOf(false)
    var busy by mutableStateOf(false)
    var msg by mutableStateOf<Msg?>(null)
    var cargas by mutableStateOf<List<JSONObject>>(emptyList())
    var cargaId by mutableStateOf<String?>(null)
    var carga by mutableStateOf<JSONObject?>(null)
    var rastreando by mutableStateOf(RastreioService.cargaAtiva ?: RastreioService.cargaSalva(app))

    init {
        viewModelScope.launch {
            RastreioService.chegadaCd.collect { t ->
                if (t > 0L) { rastreando = null; toast("Chegada ao CD registrada. Rota encerrada."); if (logged) carregar() }
            }
        }
    }

    val motorista: JSONObject? get() = perfil?.optJSONObject("motorista")
    val cienciaOk: Boolean get() = motorista?.s("ciencia_versao") == AVISO_VERSAO
    val expediente: JSONObject? get() = perfil?.optJSONObject("expediente")

    fun toast(t: String, err: Boolean = false) {
        msg = Msg(t, err)
        if (err) runCatching { vib?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 60, 40, 60), -1)) }
    }

    private fun erro(e: Exception) {
        if (e is ApiError && e.sessao) { sair(); return }
        toast(e.message ?: "Erro de conexão", true)
    }

    fun login(em: String, pw: String) = viewModelScope.launch {
        busy = true
        try { Sb.login(em.trim(), pw); logged = true; carregar() } catch (e: Exception) { erro(e) }
        busy = false
    }

    fun sair() {
        RastreioService.parar(getApplication())
        rastreando = null
        Sb.logout(); logged = false; perfil = null; cargas = emptyList(); carga = null; cargaId = null
    }

    fun carregar() = viewModelScope.launch {
        if (!Sb.logged) return@launch
        loading = true
        try {
            perfil = Sb.rpc("fn_mot_perfil").okObj()
            cargas = if (motorista != null) JSONArray(Sb.rpc("fn_mot_cargas")).objs() else emptyList()
            cargaId?.let { id -> carga = Sb.rpc("fn_mot_carga", JSONObject().put("p_id", id)).trim().let { if (it.startsWith("{")) JSONObject(it) else null } }
            rastreando = RastreioService.cargaAtiva ?: RastreioService.cargaSalva(getApplication())
        } catch (e: Exception) { erro(e) }
        loading = false
    }

    fun abrir(id: String?) {
        cargaId = id; carga = null
        if (id != null) carregar()
    }

    fun ciencia() = viewModelScope.launch {
        busy = true
        try {
            val r = Sb.rpc("fn_mot_ciencia", JSONObject().put("p_versao", AVISO_VERSAO)).okObj()
            if (r.optBoolean("ok")) carregar() else toast(MOTIVO[r.s("motivo")] ?: "Não foi possível registrar.", true)
        } catch (e: Exception) { erro(e) }
        busy = false
    }

    /** Inicia a rota (se ainda carregada) e liga o rastreio. */
    fun iniciarRota() = viewModelScope.launch {
        val c = carga ?: return@launch
        val id = c.getString("id")
        busy = true
        try {
            if (c.s("status") == "carregada") {
                val r = Sb.rpc("fn_mot_iniciar", JSONObject().put("p_carga", id)).okObj()
                if (!r.optBoolean("ok")) { toast(MOTIVO[r.s("motivo")] ?: "Não foi possível iniciar.", true); busy = false; return@launch }
            }
            ligarRastreio(id, c.s("codigo") ?: "")
            toast("Rota iniciada. Boa viagem!")
            carregar()
        } catch (e: Exception) { erro(e) }
        busy = false
    }

    fun ligarRastreio(id: String, codigo: String) {
        if (!noExpediente(expediente)) { toast("Fora do expediente: o rastreio não é ligado.", true); return }
        RastreioService.iniciar(getApplication(), id, codigo, expediente)
        rastreando = id
    }

    fun encerrar() = viewModelScope.launch {
        val id = cargaId ?: return@launch
        busy = true
        try {
            val r = Sb.rpc("fn_mot_encerrar", JSONObject().put("p_carga", id)).okObj()
            if (r.optBoolean("ok")) {
                RastreioService.parar(getApplication()); rastreando = null
                toast("Chegada ao CD registrada. Rastreio desligado.")
                carregar()
            } else toast(MOTIVO[r.s("motivo")] ?: "Não foi possível encerrar.", true)
        } catch (e: Exception) { erro(e) }
        busy = false
    }

    @SuppressLint("MissingPermission")
    private suspend fun posicaoAtual(): Pair<Double, Double>? = try {
        withTimeoutOrNull(8000) {
            LocationServices.getFusedLocationProviderClient(getApplication<Application>())
                .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).await()
        }?.let { it.latitude to it.longitude }
    } catch (e: Exception) { null }

    fun darBaixa(listaId: String, b: Baixa, fim: () -> Unit) = viewModelScope.launch {
        val id = cargaId ?: return@launch
        busy = true
        try {
            val ts = System.currentTimeMillis()
            val foto = b.foto?.let { Sb.upload("canhotos", "$id/$listaId/foto-$ts.jpg", it) }
            val ass = b.assinatura?.let { Sb.upload("canhotos", "$id/$listaId/assinatura-$ts.jpg", it) }
            val pos = posicaoAtual()
            val p = JSONObject().put("status", b.status).put("recebedor", b.recebedor).put("doc", b.doc)
                .put("motivo", b.motivo).put("obs", b.obs).put("foto", foto ?: "").put("assinatura", ass ?: "")
                .put("lat", pos?.first?.toString() ?: "").put("lng", pos?.second?.toString() ?: "")
            val r = Sb.rpc("fn_mot_baixa", JSONObject().put("p_carga", id).put("p_lista", listaId).put("p", p)).okObj()
            if (r.optBoolean("ok")) {
                val pend = r.optInt("pendentes", -1)
                if (pend == 0) {
                    toast("Entregas concluídas. Volte ao CD: a rota encerra sozinha quando você chegar.")
                    if (rastreando == null && noExpediente(expediente)) ligarRastreio(id, carga?.s("codigo") ?: "")
                } else toast("Baixa registrada.")
                fim(); carregar()
            } else toast(MOTIVO[r.s("motivo")] ?: "Não foi possível dar baixa.", true)
        } catch (e: Exception) { erro(e) }
        busy = false
    }
}
