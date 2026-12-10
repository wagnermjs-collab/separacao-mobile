package br.com.mundoembalagens.entregas

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

fun JSONObject.s(k: String): String? = if (!has(k) || isNull(k)) null else optString(k)
fun JSONObject.d(k: String): Double? = if (!has(k) || isNull(k)) null else optDouble(k).takeIf { !it.isNaN() }
fun JSONObject.i(k: String): Int = if (!has(k) || isNull(k)) 0 else optInt(k)
fun JSONArray.objs(): List<JSONObject> = List(length()) { getJSONObject(it) }

fun String.okObj(): JSONObject {
    val t = trim()
    return if (t.startsWith("{")) JSONObject(t) else JSONObject().put("ok", true)
}

private val BR = Locale("pt", "BR")
fun brl(v: Double?): String = NumberFormat.getCurrencyInstance(BR).format(v ?: 0.0)
fun tc(s: String?): String = (s ?: "").lowercase(BR).split(" ").joinToString(" ") { w -> w.replaceFirstChar { it.titlecase(BR) } }

fun parseTs(ts: String?): Instant? = try { if (ts == null) null else OffsetDateTime.parse(ts).toInstant() } catch (e: Exception) { null }
private val fmtDt = DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZoneId.systemDefault())
private val fmtH = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())
fun dt(ts: String?): String = parseTs(ts)?.let { fmtDt.format(it) } ?: "—"
fun hora(ts: String?): String = parseTs(ts)?.let { fmtH.format(it) } ?: "—"

/** Janela do expediente (mesma regra validada no servidor, horário de Brasília). */
fun noExpediente(cfg: JSONObject?, agora: ZonedDateTime = ZonedDateTime.now(ZoneId.of("America/Sao_Paulo"))): Boolean {
    if (cfg == null) return true
    return try {
        val dias = cfg.optJSONArray("dias")?.let { a -> List(a.length()) { a.getInt(it) } } ?: listOf(1, 2, 3, 4, 5, 6)
        val ini = LocalTime.parse(cfg.optString("inicio", "07:00"))
        val fim = LocalTime.parse(cfg.optString("fim", "19:00"))
        val t = agora.toLocalTime()
        agora.dayOfWeek.value in dias && !t.isBefore(ini) && !t.isAfter(fim)
    } catch (e: Exception) { true }
}

fun endereco(p: JSONObject): String = listOfNotNull(p.s("endereco"), p.s("complemento")).filter { it.isNotBlank() }.joinToString(", ") { tc(it) }
fun cidade(p: JSONObject): String = listOfNotNull(p.s("bairro")?.let { tc(it) }, p.s("cidade")?.let { tc(it) + (p.s("uf")?.let { u -> "/$u" } ?: "") }, p.s("cep"))
    .filter { it.isNotBlank() }.joinToString(" · ")
fun enderecoMaps(p: JSONObject): String = listOfNotNull(p.s("endereco"), p.s("bairro"), p.s("cidade"), p.s("uf"), p.s("cep"))
    .filter { it.isNotBlank() }.joinToString(", ")

/** Lê a foto tirada, reduz para no máx. 1600 px e devolve JPEG. */
fun fotoJpeg(ctx: Context, uri: Uri, max: Int = 1600): ByteArray? {
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    if (opts.outWidth <= 0) return null
    var sample = 1
    while (opts.outWidth / sample > max * 2 || opts.outHeight / sample > max * 2) sample *= 2
    val bmp = ctx.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
    } ?: return null
    val esc = maxOf(bmp.width, bmp.height).toFloat() / max
    val fin = if (esc > 1f) Bitmap.createScaledBitmap(bmp, (bmp.width / esc).toInt(), (bmp.height / esc).toInt(), true) else bmp
    return ByteArrayOutputStream().use { fin.compress(Bitmap.CompressFormat.JPEG, 78, it); it.toByteArray() }
}

val MOTIVO = mapOf(
    "sem_permissao" to "Sem permissão para esta carga.",
    "carga_nao_carregada" to "A carga ainda não foi fechada pela expedição.",
    "carga_fora_de_rota" to "A carga não está em rota.",
    "status_invalido" to "Situação inválida.",
    "comprovante_obrigatorio" to "Informe quem recebeu e tire a foto do canhoto ou colha a assinatura.",
    "motivo_obrigatorio" to "Informe o motivo.",
    "pedido_fora_da_carga" to "Pedido não pertence a esta carga.",
    "entregas_pendentes" to "Ainda há entregas sem baixa.",
    "sem_motorista" to "Usuário não vinculado a um motorista."
)

val STATUS_CARGA = mapOf(
    "planejamento" to "Planejamento", "carregando" to "Carregando", "carregada" to "Carregada",
    "em_rota" to "Em rota", "finalizada" to "Finalizada", "cancelada" to "Cancelada"
)
val STATUS_ENTREGA = mapOf(
    "pendente" to "Pendente", "em_rota" to "A entregar", "entregue" to "Entregue",
    "ocorrencia" to "Não entregue", "devolvido" to "Devolvido"
)
val MOTIVOS_OCORRENCIA = listOf("Cliente ausente", "Endereço não encontrado", "Estabelecimento fechado", "Recusado pelo cliente", "Avaria na mercadoria", "Outro")

const val AVISO_VERSAO = "v1-2026-12"
val AVISO_TEXTO = """
Este celular é da empresa e o aplicativo Entregas registra a localização do aparelho SOMENTE enquanto uma carga sua estiver "em rota" e dentro do expediente configurado pela empresa.

Para que serve: acompanhar as entregas, dar segurança a você e à mercadoria, comprovar entregas e informar o cliente sobre a chegada.

O que é coletado: posição aproximada (a cada cerca de 30 segundos), velocidade, nível de bateria e o local onde cada entrega recebeu baixa, além das fotos e assinaturas dos canhotos.

Quando NÃO é coletado: fora do expediente, depois que a rota é encerrada e em folgas. Enquanto o rastreio estiver ligado, aparece uma notificação fixa no celular.

Quem vê: apenas a equipe de expedição autorizada. As posições são apagadas automaticamente após 90 dias; os comprovantes de entrega são guardados pelo prazo necessário à empresa.

Seus direitos: você pode pedir acesso ou correção dos seus dados e tirar dúvidas com o RH ou o encarregado de dados da empresa.
""".trimIndent()
