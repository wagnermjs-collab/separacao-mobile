package br.com.mundoembalagens.separacao

import org.json.JSONArray
import org.json.JSONObject
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun JSONObject.s(k: String): String? = if (!has(k) || isNull(k)) null else optString(k)
fun JSONObject.d(k: String): Double? = if (!has(k) || isNull(k)) null else optDouble(k).takeIf { !it.isNaN() }
fun JSONObject.b(k: String): Boolean = if (!has(k) || isNull(k)) false else optBoolean(k)
fun JSONArray.objs(): List<JSONObject> = List(length()) { getJSONObject(it) }
fun String.arr(): JSONArray = JSONArray(this)

/** Resposta de RPC que pode ser objeto ({ok:...}) ou vazia. */
fun String.okObj(): JSONObject {
    val t = trim()
    return if (t.startsWith("{")) JSONObject(t) else JSONObject().put("ok", true)
}

private val BR = Locale("pt", "BR")
fun brl(v: Double?): String = NumberFormat.getCurrencyInstance(BR).format(v ?: 0.0)
fun qf(v: Double?): String = if (v == null) "—" else DecimalFormat("#,##0.###", DecimalFormatSymbols(BR)).format(v)
/** Quantidade para campo editável (sem separador de milhar). */
fun qe(v: Double?): String = v?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString().replace('.', ',') } ?: ""
fun strip(s: String?): String = (s ?: "").trim().replace(Regex("\\.0+$"), "")
fun num(s: String): Double? = s.trim().replace(",", ".").toDoubleOrNull()

fun parseTs(ts: String?): Instant? = try {
    if (ts == null) null else OffsetDateTime.parse(ts).toInstant()
} catch (e: Exception) {
    null
}

private val fmtDt = DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZoneId.systemDefault())
private val fmtPrazo = DateTimeFormatter.ofPattern("dd/MM, HH:mm").withZone(ZoneId.systemDefault())
fun dt(ts: String?): String = parseTs(ts)?.let { fmtDt.format(it) } ?: "—"

/** Texto do prazo e nível (0 ok, 1 vence em < 1h, 2 atrasado). */
fun prazo(ts: String?): Pair<String, Int>? {
    val i = parseTs(ts) ?: return null
    val m = Duration.between(Instant.now(), i).toMinutes()
    val d = fmtPrazo.format(i)
    return (if (m < 0) "Atrasado · $d" else "Prazo · $d") to (if (m < 0) 2 else if (m < 60) 1 else 0)
}

val LOCAIS = listOf("1", "2", "3", "4", "CD", "Ecommerce")
fun localNome(l: String?): String = if (l.isNullOrBlank()) "" else if (l.length == 1 && l[0].isDigit()) "Área $l" else l

val MOTIVO = mapOf(
    "local_invalido" to "Local de armazenamento inválido.",
    "pedido_encerrado" to "Pedido já concluído ou cancelado.",
    "destino_invalido" to "Usuário de destino inválido ou inativo.",
    "mesmo_usuario" to "O pedido já está com essa pessoa.",
    "nf_invalida" to "Número de NF inválido.",
    "somente_cancelados" to "Só pedidos cancelados podem voltar ao pool.",
    "dav_cancelado_erp" to "Este DAV está cancelado no ERP.",
    "lista_inexistente" to "Pedido não encontrado.",
    "fora_da_separacao" to "Este pedido não está mais na separação.",
    "ja_assumida" to "Outra pessoa já assumiu este pedido.",
    "itens_pendentes" to "Ainda há itens pendentes ou aguardando substituição.",
    "ja_enviado" to "Este pedido já foi enviado para a separação.",
    "etapa_nao_dispara" to "Mova o pedido para \"Pronto p/ separar\" antes de enviar.",
    "sem_classe" to "Defina a classificação antes de enviar.",
    "fora_do_despacho" to "O pedido já saiu do despacho.",
    "ja_pendente" to "Já existe uma substituição aguardando aprovação.",
    "ja_puxado" to "Este DAV já foi puxado.",
    "sem_itens_separaveis" to "Este DAV não tem itens para separar.",
    "pendencia_inexistente" to "Pendência não encontrada.",
    "ja_resolvida" to "Esta pendência já foi resolvida.",
    "fora_da_conferencia" to "Este pedido não está na conferência.",
    "sod" to "Quem separou não pode conferir o mesmo pedido.",
    "itens_nao_conferidos" to "Ainda há itens sem conferência ou com divergência.",
    "sem_divergencia" to "Não há itens divergentes para devolver.",
    "nao_concluido" to "O pedido ainda não foi concluído.",
    "nao_cancelavel" to "Este pedido não pode mais ser cancelado.",
    "sem_permissao" to "Você não tem permissão para isso.",
    "somente_admin" to "Somente o administrador pode fazer isso.",
    "nao_desassociavel" to "Este pedido não está em separação nem em conferência.",
    "volumes_invalidos" to "Informe entre 1 e 200 volumes.",
    "classe_invalida" to "Classificação inválida.",
    "vendedor_nao_separa" to "Vendedores não podem separar pedidos.",
    "acao_invalida" to "Ação inválida.",
    "sem_alteracao" to "Não há alterações pendentes neste pedido.",
    "nenhum_pedido" to "Marque ao menos um pedido.",
    "faturado_somente_admin" to "Pedido já faturado: só o administrador pode cancelar.",
    "em_carga" to "O pedido já está em uma carga carregada ou em rota. Retire-o da carga antes de cancelar.",
    "motivo_invalido" to "Motivo inválido.",
    "nf_obrigatoria" to "Informe o número da nota fiscal.",
    "erp_pendente" to "Há diferenças com o ERP em Pendências. Resolva antes de faturar.",
    "ja_devolvido" to "Esta devolução já foi registrada.",
    "sem_devolucao" to "Este pedido não tem itens a devolver.",
    "rascunho_sem_dav" to "Rascunho sem DAV: vincule o DAV do ERP antes de faturar, informar NF ou emitir etiqueta."
)

fun davTxt(v: String?): String = v?.let { if (it.startsWith("R")) "Rascunho #${it.drop(1)}" else "DAV $it" } ?: "DAV"

fun statusNome(s: String?): String = when (s) {
    "em_despacho" -> "no despacho"; "aguardando" -> "aguardando separação"; "em_separacao" -> "em separação"
    "separado" -> "separado"; "em_conferencia" -> "em conferência"; "concluido" -> "finalizado"; else -> s ?: ""
}

/** Lojas 2 e 4: o cliente retira na própria loja, não no CD */
fun retLabel(loja: String?): String = if ((loja ?: "").substringBefore('.') in listOf("2", "4")) "Retirada na Loja" else "Retirada no CD"
