package br.com.mundoembalagens.separacao

import android.app.Application
import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class Msg(val text: String, val err: Boolean, val id: Long = System.nanoTime())

class SubState(val item: JSONObject) {
    var term by mutableStateOf("")
    var res by mutableStateOf<List<JSONObject>>(emptyList())
    var sel by mutableStateOf<JSONObject?>(null)
    val parcial = item.s("status_sep") == "parcial" && (item.d("qtd_separada") ?: 0.0) > 0
    val falta = ((item.d("qtd_pedida") ?: 0.0) - if (parcial) (item.d("qtd_separada") ?: 0.0) else 0.0).coerceAtLeast(0.0)
    var qtd by mutableStateOf(qe(falta))
    var obs by mutableStateOf("")
    var buscando by mutableStateOf(false)
}

sealed class Dlg {
    class Confirm(val title: String, val msg: String, val ok: String, val danger: Boolean, val action: () -> Unit) : Dlg()
    class Qtd(val item: JSONObject, val kind: String) : Dlg()
    class Sub(val st: SubState) : Dlg()
    class Cancelar(val id: String, val dav: String) : Dlg()
    class DavItens(val titulo: String, val itens: List<JSONObject>?) : Dlg()
    class Fin(val f: JSONObject, val alt: List<JSONObject>?, val its: List<JSONObject>?, val exp: JSONObject?) : Dlg()
    class Zoom(val url: String, val title: String, val sub: String, val voltar: Dlg?) : Dlg()
    class Devolucao(val x: JSONObject) : Dlg()
    class Direcionar(val listaId: String?, val dav: String?, val ped: List<JSONObject> = emptyList()) : Dlg()
    data object Config : Dlg()
}

class AppVM(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("app", Context.MODE_PRIVATE)
    private val vib = app.getSystemService(Vibrator::class.java)

    var logged by mutableStateOf(Sb.logged)
    var prof by mutableStateOf<JSONObject?>(null)
    val role: String get() = prof?.s("role") ?: ""
    val isAdmin: Boolean get() = role == "admin"
    val podeDespacho: Boolean get() = role !in listOf("separador", "conferente", "operacional")
    val semSeparar: Boolean get() = role == "vendedor"
    val me: String get() = Sb.userId ?: ""

    var tab by mutableStateOf("separacao")
    var loading by mutableStateOf(false)
    var busy by mutableStateOf(false)
    var q by mutableStateOf("")
    var msg by mutableStateOf<Msg?>(null)

    var pool by mutableStateOf<List<JSONObject>>(emptyList())
    var funil by mutableStateOf<List<JSONObject>>(emptyList())
    var etapas by mutableStateOf<List<JSONObject>>(emptyList())
    var classes by mutableStateOf<List<JSONObject>>(emptyList())
    var fsep by mutableStateOf<List<JSONObject>>(emptyList())
    var fconf by mutableStateOf<List<JSONObject>>(emptyList())
    var pend by mutableStateOf<List<JSONObject>>(emptyList())
    var fin by mutableStateOf<List<JSONObject>>(emptyList())
    var canc by mutableStateOf<List<JSONObject>>(emptyList())
    private var verTodos: Boolean? = null
    var dev by mutableStateOf<List<JSONObject>>(emptyList())
    val devPend get() = dev.filter { it.s("status") == "pendente" }
    fun devDe(id: String?) = dev.firstOrNull { it.s("id") == id }
    var fat by mutableStateOf<Map<String, String?>>(emptyMap())
    var vols by mutableStateOf<Map<String, Int>>(emptyMap())
    var cfg by mutableStateOf(JSONObject())
    var users by mutableStateOf<List<JSONObject>>(emptyList())

    var modo by mutableStateOf(prefs.getString("modo", "unit") ?: "unit")
    var ord by mutableStateOf(prefs.getString("ord", "padrao") ?: "padrao")

    // Detalhe do pedido (separação ou conferência)
    var det by mutableStateOf<Pair<String, String>?>(null)
    var lista by mutableStateOf<JSONObject?>(null)
    var items by mutableStateOf<List<JSONObject>>(emptyList())
    val cnt = mutableStateMapOf<String, Double>()
    var filtro by mutableStateOf("pend")
    var foco by mutableStateOf<String?>(null)

    var dialog by mutableStateOf<Dlg?>(null)

    fun toast(t: String, err: Boolean = false) { msg = Msg(t, err) }
    fun buzz(ms: Long) {
        try { vib?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)) } catch (_: Exception) {}
    }
    fun savePrefs() { prefs.edit().putString("modo", modo).putString("ord", ord).apply() }

    private fun go(block: suspend () -> Unit) = viewModelScope.launch {
        try {
            block()
        } catch (e: ApiError) {
            toast(e.message ?: "Erro", true)
            if (e.sessao) logout()
        } catch (e: Exception) {
            toast(e.message ?: "Erro de conexão", true)
        }
    }

    /** Chama uma ação; se a função devolver ok=false, mostra o motivo e retorna null. */
    private suspend fun act(fn: String, args: JSONObject, okMsg: String? = null): JSONObject? = try {
        val j = Sb.rpc(fn, args).okObj()
        if (j.has("ok") && !j.optBoolean("ok")) {
            val m = j.s("motivo")
            toast(MOTIVO[m] ?: m ?: "Não foi possível.", true); buzz(150); null
        } else {
            okMsg?.let { toast(it) }; j
        }
    } catch (e: ApiError) {
        toast(e.message ?: "Erro", true); if (e.sessao) logout(); null
    } catch (e: Exception) {
        toast(e.message ?: "Erro de conexão", true); null
    }

    // ---------------- Sessão ----------------
    fun login(email: String, senha: String) = go {
        busy = true
        try { Sb.login(email.trim(), senha); logged = true; start() } finally { busy = false }
    }

    fun logout() {
        verTodos = null
        Sb.logout(); logged = false; prof = null; det = null; dialog = null
    }

    private var iniciado = false
    fun start() {
        if (iniciado) return
        iniciado = true
        go {
            val a = Sb.select("profiles?select=nome_exibicao,role,ativo&id=eq.${Sb.userId}", "public")
            prof = a.objs().firstOrNull() ?: JSONObject()
            if (prof?.has("ativo") == true && prof?.b("ativo") == false && !prof!!.isNull("ativo")) {
                toast("Usuário inativo.", true); logout(); iniciado = false; return@go
            }
            tab = when (role) { "separador", "operacional" -> "separacao"; "conferente" -> "conferencia"; else -> "despacho" }
            loadAll()
        }
    }

    // ---------------- Dados ----------------
    fun refresh() = go { loadAll() }

    private var ultRecon = 0L
    suspend fun loadAll() = coroutineScope {
        loading = true
        try {
            if (System.currentTimeMillis() - ultRecon > 5 * 60_000) {
                ultRecon = System.currentTimeMillis()
                runCatching { Sb.rpc("fn_pick_reconciliar_erp") }
                runCatching {
                    siteMap = Sb.rpc("fn_pick_pedidos_site", JSONObject().put("p_dias", 90)).arr().objs()
                        .associate { "${it.s("loja")}|${it.s("nrodav")}" to (it.s("pedidoweb") ?: "") }
                }
            }
            val p = async { runCatching { Sb.rpc("fn_pick_pool").arr().objs() }.getOrNull() }
            val fu = async {
                runCatching {
                    Sb.select("pick_lista?select=id,loja,nrodav,nome_cliente,canal_venda,vendedor,valortotal,funil_etapa_id,classificacao_id,prazo_limite,despachado_em,despachado_por,modalidade&status=eq.em_despacho&order=despachado_em").objs()
                }.getOrNull()
            }
            val et = async { runCatching { Sb.rpc("fn_pick_etapa_listar").arr().objs() }.getOrNull() }
            val cl = async { runCatching { Sb.rpc("fn_pick_classe_listar").arr().objs() }.getOrNull() }
            val fs = async { Sb.rpc("fn_pick_fila_separacao").arr().objs() }
            val fc = async { runCatching { Sb.rpc("fn_pick_fila_conferencia").arr().objs() }.getOrNull() }
            val pe = async {
                runCatching { Sb.rpc("fn_pick_fila_pendencias_mob").arr().objs() }.getOrNull()
                    ?: runCatching { Sb.rpc("fn_pick_fila_pendencias").arr().objs() }.getOrNull()
            }
            val fi = async { runCatching { Sb.rpc("fn_pick_fila_finalizados").arr().objs() }.getOrNull() }
            val ca = async { runCatching { Sb.rpc("fn_pick_fila_cancelados").arr().objs() }.getOrNull() }
            val dv = async { runCatching { Sb.rpc("fn_pick_devolucoes", JSONObject().put("p_todas", true)).arr().objs() }.getOrNull() }
            val cf = async { runCatching { JSONObject(Sb.rpc("fn_pick_config_get")) }.getOrNull() }
            val us = async { if (users.isEmpty()) runCatching { Sb.rpc("fn_pick_usuarios_despacho").arr().objs() }.getOrNull() else null }

            fsep = fs.await()
            p.await()?.let { pool = it }
            if (verTodos == null) verTodos = runCatching { Sb.rpc("fn_pick_ver_todos").trim() == "true" }.getOrDefault(false)
            fu.await()?.let { l -> funil = if (role == "vendedor" && verTodos != true) l.filter { it.s("despachado_por") == me } else l }
            runCatching {
                val m = Sb.rpc("fn_pick_modalidades").arr().objs().associate { (it.s("id") ?: "") to (it.s("modalidade") ?: "") }.toMutableMap()
                funil.forEach { f -> f.s("modalidade")?.let { m[f.s("id") ?: ""] = it } }
                mod = m
            }
            et.await()?.let { l -> etapas = l.filter { it.b("ativo") }.sortedBy { it.optInt("ordem") } }
            cl.await()?.let { l -> classes = l.filter { it.b("ativo") }.sortedBy { it.optInt("ordem") } }
            fc.await()?.let { fconf = it }
            pe.await()?.let { pend = it }
            ca.await()?.let { canc = it }
            dv.await()?.let { dev = it }
            cf.await()?.let { cfg = it }
            us.await()?.let { users = it }
            fi.await()?.let { l ->
                fin = l
                val ids = l.mapNotNull { it.s("id") }
                if (ids.isNotEmpty()) {
                    val inList = ids.joinToString(",")
                    runCatching { Sb.select("pick_lista?select=id,faturado_em&id=in.($inList)").objs() }.getOrNull()?.let { r ->
                        fat = r.associate { (it.s("id") ?: "") to it.s("faturado_em") }
                    }
                    runCatching { Sb.select("pick_volume?select=lista_id&lista_id=in.($inList)").objs() }.getOrNull()?.let { r ->
                        vols = r.groupingBy { it.s("lista_id") ?: "" }.eachCount()
                    }
                }
            }
            if (det != null) loadDet()
        } finally {
            loading = false
        }
    }

    fun match(r: JSONObject): Boolean {
        val t = q.trim().lowercase()
        if (t.isEmpty()) return true
        return (r.s("nrodav") ?: "").contains(t) || (r.s("nome_cliente") ?: "").lowercase().contains(t)
    }

    // ---------------- Detalhe ----------------
    fun openDet(kind: String, id: String) {
        det = kind to id; lista = null; items = emptyList(); cnt.clear(); filtro = "pend"; foco = null
        go { loadDet() }
    }

    fun closeDet() { det = null; go { loadAll() } }

    suspend fun loadDet() {
        val id = det?.second ?: return
        val l = Sb.select("pick_lista?select=*&id=eq.$id").objs().firstOrNull()
        val a = JSONObject().put("p_lista_id", id)
        val its = runCatching { Sb.rpc("fn_pick_itens_lista_mob", a).arr().objs() }.getOrNull()
            ?: Sb.rpc("fn_pick_itens_lista", a).arr().objs()
        lista = l; items = its
    }

    val ativoSep: Boolean get() = lista?.let { it.s("status") == "em_separacao" && it.s("separador_id") == me } ?: false
    val ativoConf: Boolean get() = lista?.let { it.s("status") == "em_conferencia" && it.s("conferente_id") == me } ?: false

    fun itensVisiveis(): List<JSONObject> {
        val kind = det?.first ?: "sep"
        var l = items
        if (filtro == "pend") l = if (kind == "sep") l.filter { it.s("status_sep") == "pendente" || it.b("aguardando_sub") }
        else l.filter { it.s("status_sep") in listOf("separado", "parcial") && it.s("status_conf") != "conferido" }
        val key = { s: String? -> s ?: "ZZZ" }
        return when (ord) {
            "end" -> l.sortedBy { key(it.s("endereco_gondola")) }
            "dep" -> l.sortedWith(compareBy({ key(it.s("departamento")) }, { key(it.s("secao")) }, { key(it.s("endereco_gondola")) }))
            else -> l
        }
    }

    fun cicloOrdem() {
        ord = when (ord) { "padrao" -> "end"; "end" -> "dep"; else -> "padrao" }
        savePrefs()
        toast(when (ord) { "end" -> "Ordenado por endereço"; "dep" -> "Agrupado por departamento"; else -> "Ordem do pedido" })
    }

    // ---------------- Leitura de código ----------------
    fun onCode(raw: String) {
        val code = strip(raw).replace(" ", "").replace("\n", "")
        if (code.isEmpty()) return
        val d = dialog
        if (d is Dlg.Sub) { d.st.term = code; buscarSub(d.st, code, true); return }
        val kind = det?.first ?: return
        lista ?: return
        val cands = items.filter { strip(it.s("ean")) == code || it.s("cod_produto") == code }
        val item = if (kind == "sep") cands.firstOrNull { it.s("status_sep") == "pendente" && !it.b("aguardando_sub") } ?: cands.firstOrNull()
        else cands.firstOrNull { it.s("status_sep") in listOf("separado", "parcial") && it.s("status_conf") != "conferido" } ?: cands.firstOrNull()
        if (item == null) { toast("Código $code não está neste pedido", true); buzz(250); return }
        val ativo = if (kind == "sep") ativoSep else ativoConf
        if (!ativo) { toast("Assuma o pedido antes de bipar.", true); return }
        val id = item.s("id") ?: return
        foco = id
        val desc = item.s("descricao") ?: ""
        if (kind == "sep" && item.s("status_sep") != "pendente") { toast("Este item já foi tratado.", true); return }
        if (kind == "conf" && item.s("status_sep") !in listOf("separado", "parcial")) {
            toast("Item em falta: não deve estar no volume.", true); buzz(250); return
        }
        buzz(30)
        if (modo == "qty") { dialog = Dlg.Qtd(item, kind); return }
        val n = (cnt[id] ?: if (kind == "conf") (item.d("qtd_conferida") ?: 0.0) else 0.0) + 1
        cnt[id] = n
        val ped = item.d("qtd_pedida") ?: 0.0
        if (kind == "sep" && n >= ped) { marcar(item, "separado"); toast("$desc: completo") }
        else if (kind == "sep") toast("${qf(n)} de ${qf(ped)} — $desc")
        else toast("${qf(n)} — $desc")
    }

    // ---------------- Ações: despacho ----------------
    fun puxar(r: JSONObject) = go {
        if (act("fn_pick_puxar", JSONObject().put("p_loja", r.s("loja")).put("p_nrodav", r.s("nrodav")), "DAV ${r.s("nrodav")} puxado para o funil") != null) { buzz(30); loadAll() }
    }
    fun davItens(loja: String, dav: String) = go {
        dialog = Dlg.DavItens("DAV $dav · L$loja", null)
        val it = Sb.rpc("fn_pick_dav_itens", JSONObject().put("p_loja", loja).put("p_nrodav", dav)).arr().objs()
        dialog = Dlg.DavItens("DAV $dav · L$loja", it)
    }
    fun classe(id: String, c: String) = go { if (act("fn_pick_definir_classe", JSONObject().put("p_lista_id", id).put("p_classificacao_id", c)) != null) loadAll() }
    fun etapa(id: String, e: String) = go { if (act("fn_pick_mover_etapa", JSONObject().put("p_lista_id", id).put("p_etapa_id", e)) != null) loadAll() }
    var mod by mutableStateOf<Map<String, String>>(emptyMap())
    fun modalidade(id: String, m: String) = go {
        val ant = mod; mod = mod + (id to m)
        if (act("fn_pick_definir_modalidade", JSONObject().put("p_lista_id", id).put("p_modalidade", m)) == null) mod = ant
    }
    fun enviar(id: String) = go {
        if (mod[id] == null) { toast("Informe se o pedido é para entrega ou retirada.", true); return@go }
        if (act("fn_pick_enviar_separacao", JSONObject().put("p_lista_id", id), "Enviado para a separação") != null) loadAll()
    }
    fun cancelar(id: String, motivo: String, obs: String) = go {
        if (act("fn_pick_cancelar", JSONObject().put("p_lista_id", id).put("p_motivo", motivo).put("p_obs", obs.ifBlank { JSONObject.NULL }), "Pedido cancelado") != null) {
            dialog = null; if (det?.second == id) det = null; loadAll()
        }
    }
    fun desassociar(id: String) = go {
        if (act("fn_pick_desassociar", JSONObject().put("p_lista_id", id), "Pedido liberado") != null) loadAll()
    }

    // ---------------- Ações: separação ----------------
    fun assumir() = go { val id = det?.second ?: return@go; if (act("fn_pick_assumir", JSONObject().put("p_lista_id", id), "Pedido assumido") != null) { loadDet(); loadAll() } }

    fun marcar(item: JSONObject, status: String, qtd: Double? = null, perguntarSub: Boolean = false) = go {
        val id = item.s("id") ?: return@go
        val q = qtd ?: if (status == "separado") item.d("qtd_pedida") else null
        val r = act("fn_pick_marcar_item", JSONObject().put("p_item_id", id).put("p_status", status).put("p_qtd", q ?: JSONObject.NULL),
            when (status) { "parcial" -> "Parcial: ${qf(q)} de ${qf(item.d("qtd_pedida"))}"; "em_falta" -> "Marcado em falta"; else -> null })
        if (r != null) {
            buzz(25); cnt.remove(id); loadDet()
            if (status == "parcial" && item.s("origem") != "substituicao" && (q ?: 0.0) < (item.d("qtd_pedida") ?: 0.0)) {
                val falta = (item.d("qtd_pedida") ?: 0.0) - (q ?: 0.0)
                val atual = JSONObject(item.toString()).put("status_sep", "parcial").put("qtd_separada", q ?: 0.0)
                dialog = Dlg.Confirm("Sugerir substituto?", "Faltaram ${qf(falta)} ${item.s("unidade") ?: ""} de ${item.s("descricao")}. Quer propor outro produto para completar? O vendedor aprova em Pendências.", "Propor substituto", false) {
                    dialog = Dlg.Sub(SubState(atual))
                }
            } else if (status == "em_falta" && perguntarSub && item.s("origem") != "substituicao") {
                dialog = Dlg.Confirm("Propor um substituto?", "Sugira outro produto no lugar de ${item.s("descricao")}. A equipe de vendas aprova ou rejeita em Pendências.", "Propor substituto", false) {
                    dialog = Dlg.Sub(SubState(item))
                }
            }
        }
    }

    fun qtdOk(item: JSONObject, kind: String, q: Double) {
        if (kind == "conf") { dialog = null; conferir(item, q); return }
        val ped = item.d("qtd_pedida") ?: 0.0
        when {
            q > ped -> toast("Maior que o pedido (${qf(ped)}).", true)
            q <= 0.0 -> { dialog = null; marcar(item, "em_falta", perguntarSub = true) }
            q == ped -> { dialog = null; marcar(item, "separado", q) }
            else -> { dialog = null; marcar(item, "parcial", q) }
        }
    }

    fun concluirSep() {
        val div = items.count { it.s("status_sep") in listOf("em_falta", "parcial") && !it.b("aguardando_sub") }
        dialog = Dlg.Confirm("Concluir separação?",
            if (div > 0) "Há $div item(ns) em falta ou parcial. O pedido vai para Pendências, onde vendas valida antes da conferência." else "O pedido vai para a fila de conferência.",
            "Concluir", false) {
            go {
                val id = det?.second ?: return@go
                val r = act("fn_pick_concluir_separacao", JSONObject().put("p_lista_id", id))
                if (r != null) {
                    val n = r.optInt("divergencias")
                    toast(if (n > 0) "Separação concluída · $n divergência(s) enviada(s) para Pendências" else "Separação concluída")
                    buzz(80); det = null; loadAll()
                }
            }
        }
    }

    fun buscarSub(st: SubState, t: String, enter: Boolean) = go {
        if (t.length < 2) { st.res = emptyList(); return@go }
        st.buscando = true
        try {
            val loja = lista?.s("loja") ?: "1"
            val r = runCatching { Sb.rpc("fn_pick_buscar_produto_mob", JSONObject().put("p_termo", t).put("p_loja", loja)).arr().objs() }.getOrNull()
                ?: Sb.rpc("fn_pick_buscar_produto", JSONObject().put("p_termo", t)).arr().objs()
            val res = r.filter { it.s("cod_produto") != st.item.s("cod_produto") }
            val ex = res.filter { it.b("exato") }
            if (ex.size == 1 && (enter || Regex("^\\d{8,14}$").matches(strip(t)))) { st.sel = ex[0]; st.res = emptyList(); buzz(30) }
            else st.res = res
            if (st.sel != null && (st.sel?.d("estoque") ?: 1.0) <= 0.0) toast("Atenção: substituto sem estoque no sistema.", true)
        } finally { st.buscando = false }
    }

    fun proporSub(st: SubState) = go {
        val p = st.sel ?: run { toast("Escolha o produto substituto.", true); return@go }
        val q = num(st.qtd) ?: 0.0
        if (q <= 0) { toast("Quantidade inválida.", true); return@go }
        val a = JSONObject().put("p_item_id", st.item.s("id")).put("p_cod", p.s("cod_produto")).put("p_ean", strip(p.s("ean")))
            .put("p_desc", p.s("descricao")).put("p_unidade", p.s("unidade") ?: JSONObject.NULL).put("p_qtd", q).put("p_obs", st.obs.ifBlank { JSONObject.NULL })
        if (act("fn_pick_propor_substituicao", a, "Substituição enviada para aprovação") != null) { dialog = null; loadDet(); loadAll() }
    }

    // ---------------- Ações: conferência ----------------
    fun assumirConf() = go { val id = det?.second ?: return@go; if (act("fn_pick_assumir_conferencia", JSONObject().put("p_lista_id", id), "Conferência assumida") != null) { loadDet(); loadAll() } }

    fun conferir(item: JSONObject, q: Double) = go {
        val id = item.s("id") ?: return@go
        val r = act("fn_pick_conferir_item", JSONObject().put("p_item_id", id).put("p_qtd_conferida", q)) ?: return@go
        if (r.s("status_conf") == "conferido") { toast("Conferido"); buzz(25) }
        else { toast("Divergente: separado ${qf(r.d("qtd_separada"))}, conferido ${qf(q)}", true); buzz(250) }
        cnt.remove(id); loadDet()
    }

    fun devolver() {
        dialog = Dlg.Confirm("Devolver ao separador?", "Os itens divergentes voltam para a separação como \"retorno da conferência\".", "Devolver", true) {
            go { val id = det?.second ?: return@go; if (act("fn_pick_devolver_separador", JSONObject().put("p_lista_id", id), "Devolvido ao separador") != null) { det = null; loadAll() } }
        }
    }

    fun concluirConf() {
        dialog = Dlg.Confirm("Concluir conferência?", "O pedido vai para Finalizados.", "Concluir", false) {
            go {
                val id = det?.second ?: return@go
                if (act("fn_pick_concluir_conferencia", JSONObject().put("p_lista_id", id), "Pedido finalizado") != null) {
                    buzz(80); det = null; loadAll()
                    fin.firstOrNull { it.s("id") == id }?.let { abrirFin(it) }
                }
            }
        }
    }

    // ---------------- Pendências / finalizados / config ----------------
    fun pendRes(id: String, aprovar: Boolean, msg: String) = go {
        if (act("fn_pick_resolver_pendencia", JSONObject().put("p_pendencia_id", id).put("p_aprovar", aprovar).put("p_msg", msg.ifBlank { JSONObject.NULL }),
                if (aprovar) "Substituição aprovada" else "Substituição rejeitada") != null) loadAll()
    }

    fun faltaRes(id: String, acao: String, msg: String) = go {
        if (act("fn_pick_resolver_falta", JSONObject().put("p_pendencia_id", id).put("p_acao", acao).put("p_msg", msg.ifBlank { JSONObject.NULL }),
                if (acao == "devolver") "Item devolvido para a separação" else "Falta aceita") != null) loadAll()
    }

    fun erpAplicar(listaId: String) = go {
        val r = act("fn_pick_aplicar_erp", JSONObject().put("p_lista_id", listaId))
        if (r != null) { toast("${r.optInt("alteracoes")} alteração(ões) enviadas para a separação"); loadAll() }
    }

    fun erpIgnorar(listaId: String) = go {
        if (act("fn_pick_ignorar_erp", JSONObject().put("p_lista_id", listaId), "Alteração ignorada") != null) loadAll()
    }

    fun abrirPassar() = go {
        val l = Sb.rpc("fn_pick_meus_pedidos").arr().objs()
        if (l.isEmpty()) toast("Você não tem pedidos em aberto para passar.") else dialog = Dlg.Direcionar(null, null, l)
    }

    fun abrirFin(f: JSONObject) = go {
        val id = f.s("id") ?: return@go
        dialog = Dlg.Fin(f, null, null, null)
        val a = JSONObject().put("p_lista_id", id)
        val alt = runCatching { Sb.rpc("fn_pick_alteracoes", a).arr().objs() }.getOrNull() ?: emptyList()
        val its = runCatching { Sb.rpc("fn_pick_itens_lista", a).arr().objs() }.getOrNull() ?: emptyList()
        val exp = runCatching { JSONObject(Sb.rpc("fn_pick_expedicao", a)) }.getOrNull()
        dialog = Dlg.Fin(f, alt, its, exp)
    }

    fun devolucaoConcluir(id: String, obs: String) = go {
        if (act("fn_pick_devolucao_concluir", JSONObject().put("p_lista_id", id).put("p_obs", obs.ifBlank { JSONObject.NULL }), "Devolução registrada") != null) { dialog = null; loadAll() }
    }
    fun faturar(id: String, nf: String) = go {
        if (nf.isBlank()) { toast("Informe o número da nota fiscal.", true); return@go }
        if (act("fn_pick_faturar", JSONObject().put("p_lista_id", id).put("p_nf", nf).put("p_tipo", "NotaFiscal"), "Faturado · NF $nf") != null) { dialog = null; loadAll() }
    }

    fun salvarVolumes(f: JSONObject, n: Int, tipo: String, local: String?) = go {
        val id = f.s("id") ?: return@go
        if (local.isNullOrBlank()) { toast("Escolha o local de armazenamento.", true); return@go }
        val arr = JSONArray(); repeat(n) { arr.put(JSONObject().put("tipo", tipo)) }
        if (act("fn_pick_volumes_salvar", JSONObject().put("p_lista_id", id).put("p_volumes", arr).put("p_local", local), "$n volume(s) salvo(s) · ${localNome(local)}") != null) { loadAll(); abrirFin(f) }
    }

    fun nomeUser(id: String?): String = users.firstOrNull { it.s("id") == id }?.s("nome") ?: if (id == me) "Você" else "—"

    fun direcionar(d: Dlg.Direcionar, para: JSONObject, ids: Set<String> = emptySet()) = go {
        val uid = para.s("id") ?: return@go
        val nome = para.s("nome") ?: ""
        if (d.listaId == null && ids.isEmpty()) { toast("Marque ao menos um pedido.", true); return@go }
        val r = if (d.listaId == null) act("fn_pick_direcionar_lote", JSONObject().put("p_ids", JSONArray(ids.toList())).put("p_usuario", uid))
        else act("fn_pick_direcionar", JSONObject().put("p_lista_id", d.listaId).put("p_usuario", uid), "DAV ${d.dav} direcionado para $nome")
        if (r != null) {
            if (d.listaId == null) toast("${r.optInt("qtd")} pedido(s) passados para $nome")
            dialog = null; loadAll()
        }
    }

    fun nfManual(f: JSONObject, nf: String?, tipo: String) = go {
        val id = f.s("id") ?: return@go
        val v = nf?.filter { it.isDigit() }
        if (nf != null && v.isNullOrEmpty()) { toast("Informe o número da NF.", true); return@go }
        if (act("fn_pick_nf_manual", JSONObject().put("p_lista_id", id).put("p_nf", v ?: JSONObject.NULL).put("p_tipo", tipo),
                if (v == null) "NF manual removida" else "NF $v associada — etiqueta liberada") != null) { loadAll(); abrirFin(f) }
    }

    fun reabrir(id: String, dav: String) {
        dialog = Dlg.Confirm("Voltar para o pool?", "O DAV $dav sai de Cancelados e volta para o pool de pedidos a puxar. O histórico do cancelamento fica arquivado.", "Voltar para o pool", false) {
            go { if (act("fn_pick_reabrir_pool", JSONObject().put("p_lista_id", id), "DAV $dav voltou para o pool") != null) loadAll() }
        }
    }

    fun setSod(v: Boolean) = go {
        if (act("fn_pick_config_salvar", JSONObject().put("p_chave", "conf_permite_mesmo_separador").put("p_valor", v),
                if (v) "Quem separou agora pode conferir" else "Conferência exige outra pessoa") != null) cfg = JSONObject(cfg.toString()).put("conf_permite_mesmo_separador", v)
    }
}
