@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package br.com.mundoembalagens.entregas

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File

val Navy = Color(0xFF0D0B2B)
val Red = Color(0xFFD71920)
val Ok = Color(0xFF1D9E75)
val Warn = Color(0xFFEF9F27)
val Bad = Color(0xFFE24B4A)
val Mut = Color(0xFF6B6B80)
val Soft = Color(0xFFECECF3)
val Bg = Color(0xFFF4F4F7)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = lightColorScheme(primary = Red, secondary = Navy, background = Bg, surface = Color.White), content = content)
}

@Composable
fun App(vm: AppVM) {
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(vm.msg) { vm.msg?.let { snack.showSnackbar(it.text) } }
    LaunchedEffect(vm.logged) { if (vm.logged) vm.carregar() }
    Box(Modifier.fillMaxSize().background(Bg)) {
        when {
            !vm.logged -> Login(vm)
            vm.perfil == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            vm.motorista == null -> SemVinculo(vm)
            !vm.cienciaOk -> Aviso(vm)
            vm.cargaId != null -> CargaTela(vm)
            else -> Lista(vm)
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

@Composable
fun Login(vm: AppVM) {
    var em by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize().background(Navy).padding(24.dp), contentAlignment = Alignment.Center) {
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(24.dp)) {
                Box(Modifier.size(52.dp).background(Red, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.LocalShipping, null, tint = Color.White)
                }
                Spacer(Modifier.height(12.dp))
                Text("Entregas", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text("Entre com o usuário do motorista.", color = Mut)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(em, { em = it }, label = { Text("E-mail") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                OutlinedTextField(pw, { pw = it }, label = { Text("Senha") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                Spacer(Modifier.height(16.dp))
                Button({ vm.login(em, pw) }, enabled = !vm.busy && em.isNotBlank() && pw.isNotBlank(), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text(if (vm.busy) "Entrando…" else "Entrar", fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
fun Topo(titulo: String, sub: String? = null, voltar: (() -> Unit)? = null, vm: AppVM) {
    TopAppBar(
        title = { Column { Text(titulo, fontWeight = FontWeight.Bold); if (sub != null) Text(sub, fontSize = 12.sp, color = Color(0xFFF7B500)) } },
        navigationIcon = { if (voltar != null) IconButton(voltar) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Color.White) } },
        actions = {
            IconButton({ vm.carregar() }) { Icon(Icons.Default.Refresh, "Atualizar", tint = Color.White) }
            if (voltar == null) IconButton({ vm.sair() }) { Icon(Icons.AutoMirrored.Filled.Logout, "Sair", tint = Color.White) }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Navy, titleContentColor = Color.White)
    )
}

@Composable
fun SemVinculo(vm: AppVM) {
    Column(Modifier.fillMaxSize()) {
        Topo("Entregas", vm.perfil?.s("nome"), null, vm)
        Column(Modifier.padding(24.dp)) {
            Text("Usuário sem motorista vinculado", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Spacer(Modifier.height(8.dp))
            Text("Peça ao gestor da expedição para vincular seu login ao seu cadastro de motorista (Expedição → Frota e motoristas).", color = Mut)
        }
    }
}

@Composable
fun Aviso(vm: AppVM) {
    Column(Modifier.fillMaxSize()) {
        Topo("Aviso de rastreio", vm.motorista?.s("nome")?.let { tc(it) }, null, vm)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp)) {
            Icon(Icons.Default.MyLocation, null, tint = Red, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(8.dp))
            Text("Como a localização é usada", fontWeight = FontWeight.Bold, fontSize = 22.sp)
            Spacer(Modifier.height(12.dp))
            Text(AVISO_TEXTO, fontSize = 15.sp, lineHeight = 22.sp)
            vm.expediente?.let { e ->
                Spacer(Modifier.height(12.dp))
                Text("Expediente configurado: ${e.optString("inicio")} às ${e.optString("fim")}", fontWeight = FontWeight.SemiBold)
            }
        }
        Button({ vm.ciencia() }, enabled = !vm.busy, modifier = Modifier.fillMaxWidth().padding(16.dp).height(54.dp)) {
            Text("Li e estou ciente", fontSize = 16.sp)
        }
    }
}

@Composable
fun Pill(t: String, cor: Color) {
    Text(t.uppercase(), color = cor, fontSize = 11.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.background(cor.copy(alpha = .13f), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 4.dp))
}

fun corStatus(s: String?) = when (s) {
    "em_rota" -> Navy; "carregada" -> Color(0xFF3B6FD8); "finalizada", "entregue" -> Ok
    "ocorrencia", "devolvido", "cancelada" -> Bad; else -> Mut
}

@Composable
fun Lista(vm: AppVM) {
    Column(Modifier.fillMaxSize()) {
        Topo("Minhas entregas", vm.motorista?.s("nome")?.let { tc(it) }, null, vm)
        if (vm.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (vm.perfil?.optBoolean("no_expediente", true) == false)
            Faixa("Fora do expediente: o rastreio fica desligado.", Warn)
        LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (vm.cargas.isEmpty() && !vm.loading) item {
                Text("Nenhuma carga para você agora. Quando a expedição fechar uma carga no seu nome, ela aparece aqui.",
                    color = Mut, modifier = Modifier.padding(24.dp))
            }
            items(vm.cargas, key = { it.getString("id") }) { c ->
                val st = c.s("status")
                Card(Modifier.fillMaxWidth().clickable { vm.abrir(c.getString("id")) }, colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(c.s("codigo") ?: "", fontWeight = FontWeight.Bold, fontSize = 22.sp)
                            Spacer(Modifier.width(8.dp)); Pill(STATUS_CARGA[st] ?: st ?: "", corStatus(st))
                            if (vm.rastreando == c.getString("id")) { Spacer(Modifier.width(6.dp)); Pill("Rastreando", Ok) }
                        }
                        c.optJSONObject("veiculo")?.let { v -> Text("${v.s("apelido")} ${v.s("placa") ?: ""}", color = Mut) }
                        Text("${c.i("n_pedidos")} entregas · ${c.i("n_volumes")} volumes · ${c.i("n_entregues")} entregues", fontSize = 14.sp)
                        if (st == "planejamento" || st == "carregando") Text("Aguardando a expedição fechar a carga.", color = Warn, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun Faixa(t: String, cor: Color) {
    Row(Modifier.fillMaxWidth().background(cor).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Warning, null, tint = Color.White, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
        Text(t, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

private fun permissoesRastreio(): Array<String> =
    if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.POST_NOTIFICATIONS)
    else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

@SuppressLint("BatteryLife")
private fun pedirSemOtimizacao(ctx: Context) {
    val pm = ctx.getSystemService(PowerManager::class.java)
    if (!pm.isIgnoringBatteryOptimizations(ctx.packageName)) runCatching {
        ctx.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")))
    }
}

@Composable
fun CargaTela(vm: AppVM) {
    val ctx = LocalContext.current
    val c = vm.carga
    var baixaDe by remember { mutableStateOf<JSONObject?>(null) }
    var confirmaEncerrar by remember { mutableStateOf(false) }
    BackHandler { vm.abrir(null) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r[Manifest.permission.ACCESS_FINE_LOCATION] == true) { pedirSemOtimizacao(ctx); vm.iniciarRota() }
        else vm.toast("Sem permissão de localização a rota não pode ser rastreada.", true)
    }
    val iniciar: () -> Unit = {
        val ok = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (ok) { pedirSemOtimizacao(ctx); vm.iniciarRota() } else perm.launch(permissoesRastreio())
    }

    Column(Modifier.fillMaxSize()) {
        Topo("Carga ${c?.s("codigo") ?: ""}", c?.let { STATUS_CARGA[it.s("status")] }, { vm.abrir(null) }, vm)
        if (vm.loading || vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (c == null) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return@Column }
        val st = c.s("status")
        val id = c.getString("id")
        val peds = c.optJSONArray("pedidos")?.objs() ?: emptyList()
        val pend = peds.count { it.s("status_entrega") in listOf("pendente", "em_rota") }
        val rastreia = vm.rastreando == id

        if (st == "em_rota") {
            if (rastreia) Faixa("Rastreio ligado · localização registrada durante a rota", Ok)
            else if (c.optBoolean("no_expediente", true)) {
                Row(Modifier.fillMaxWidth().background(Warn).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Rastreio desligado nesta rota.", color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    TextButton(iniciar) { Text("Religar", color = Color.White, fontWeight = FontWeight.Bold) }
                }
            } else Faixa("Fora do expediente: rastreio desligado.", Warn)
        }

        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(14.dp).fillMaxWidth()) {
                        c.optJSONObject("veiculo")?.let { v -> Text("${v.s("apelido")} · ${v.s("placa") ?: "sem placa"}", fontWeight = FontWeight.Bold, fontSize = 17.sp) }
                        Text("${peds.size} entregas · ${peds.size - pend} com baixa · ${c.i("n_volumes")} volumes", color = Mut)
                        LinearProgressIndicator({ if (peds.isEmpty()) 0f else (peds.size - pend).toFloat() / peds.size },
                            Modifier.fillMaxWidth().padding(top = 8.dp), color = Ok, trackColor = Soft)
                    }
                }
            }
            items(peds, key = { it.getString("lista_id") }) { p -> Parada(p, st == "em_rota", { baixaDe = p }, ctx) }
        }

        Surface(shadowElevation = 8.dp, color = Color.White) {
            Column(Modifier.padding(12.dp)) {
                when (st) {
                    "carregada" -> Button(iniciar, enabled = !vm.busy, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                        Icon(Icons.Default.LocalShipping, null); Spacer(Modifier.width(8.dp)); Text("Iniciar rota", fontSize = 16.sp)
                    }
                    "em_rota" -> Column {
                        if (pend == 0) Text("Retornando ao CD · a rota encerra sozinha quando você chegar.",
                            color = Ok, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                        Button({ confirmaEncerrar = true }, enabled = !vm.busy && pend == 0,
                            colors = ButtonDefaults.buttonColors(containerColor = Ok), modifier = Modifier.fillMaxWidth().height(54.dp)) {
                            Icon(Icons.Default.Flag, null); Spacer(Modifier.width(8.dp))
                            Text(if (pend > 0) "Faltam $pend entrega(s)" else "Cheguei ao CD", fontSize = 16.sp)
                        }
                    }
                    "finalizada" -> Text("Rota encerrada. Rastreio desligado.", color = Ok, fontWeight = FontWeight.Bold)
                    else -> Text("A expedição ainda está montando esta carga.", color = Mut)
                }
            }
        }
    }

    baixaDe?.let { p -> BaixaSheet(vm, p) { baixaDe = null } }
    if (confirmaEncerrar) AlertDialog(
        onDismissRequest = { confirmaEncerrar = false },
        title = { Text("Já chegou ao CD?") },
        text = { Text("Use só quando estiver no CD. Normalmente a rota encerra sozinha na chegada. O rastreio será desligado e a carga ficará finalizada.") },
        confirmButton = { TextButton({ confirmaEncerrar = false; vm.encerrar() }) { Text("Cheguei") } },
        dismissButton = { TextButton({ confirmaEncerrar = false }) { Text("Voltar") } }
    )
}

@Composable
fun Parada(p: JSONObject, emRota: Boolean, baixa: () -> Unit, ctx: Context) {
    val st = p.s("status_entrega")
    val feito = st in listOf("entregue", "ocorrencia", "devolvido")
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), border = if (feito) BorderStroke(1.dp, corStatus(st).copy(alpha = .4f)) else null) {
        Column(Modifier.padding(14.dp).fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(30.dp).background(if (feito) corStatus(st) else Navy, CircleShape), contentAlignment = Alignment.Center) {
                    Text("${p.i("ordem")}", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.s("cliente") ?: "—", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("DAV ${p.s("nrodav")}${p.s("nf")?.let { " · NF $it" } ?: ""} · ${p.i("volumes")} vol", color = Mut, fontSize = 13.sp)
                }
                Pill(STATUS_ENTREGA[st] ?: st ?: "", corStatus(st))
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Default.LocationOn, null, tint = Mut, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(4.dp))
                Column { Text(endereco(p).ifBlank { "Endereço não informado" }, fontSize = 14.sp); Text(cidade(p), color = Mut, fontSize = 13.sp) }
            }
            if (feito) {
                Text(listOfNotNull(p.s("recebedor")?.let { "Recebido por $it" }, p.s("ocorrencia_motivo"), hora(p.s("entregue_em"))).joinToString(" · "),
                    color = corStatus(st), fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                OutlinedButton({
                    val q = Uri.encode(enderecoMaps(p))
                    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$q"))) }
                }) { Icon(Icons.Default.Navigation, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Navegar") }
                p.s("telefone")?.takeIf { it.isNotBlank() }?.let { tel ->
                    OutlinedButton({ runCatching { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + tel.filter { it.isDigit() }))) } }) {
                        Icon(Icons.Default.Phone, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Ligar")
                    }
                }
                if (emRota && !feito) Button(baixa) { Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Dar baixa") }
            }
        }
    }
}

/* ---------------- Baixa da entrega ---------------- */
@Composable
fun BaixaSheet(vm: AppVM, p: JSONObject, fechar: () -> Unit) {
    val ctx = LocalContext.current
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var status by remember { mutableStateOf("entregue") }
    var recebedor by remember { mutableStateOf("") }
    var doc by remember { mutableStateOf("") }
    var motivo by remember { mutableStateOf("") }
    var obs by remember { mutableStateOf("") }
    var foto by remember { mutableStateOf<ByteArray?>(null) }
    var assinatura by remember { mutableStateOf<ByteArray?>(null) }
    var assinando by remember { mutableStateOf(false) }
    val fotoUri = remember {
        val f = File(ctx.cacheDir, "fotos").apply { mkdirs() }.let { File(it, "canhoto.jpg") }
        FileProvider.getUriForFile(ctx, ctx.packageName + ".fotos", f)
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) foto = fotoJpeg(ctx, fotoUri) else vm.toast("Foto cancelada.")
    }
    val valido = if (status == "entregue") recebedor.isNotBlank() && (foto != null || assinatura != null) else motivo.isNotBlank()

    ModalBottomSheet(onDismissRequest = { if (!vm.busy) fechar() }, sheetState = sheet, containerColor = Color.White) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Text(p.s("cliente") ?: "", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text("DAV ${p.s("nrodav")}${p.s("nf")?.let { " · NF $it" } ?: ""}", color = Mut)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("entregue" to "Entregue", "ocorrencia" to "Não entregue", "devolvido" to "Devolvido").forEach { (k, n) ->
                    FilterChip(status == k, { status = k }, label = { Text(n) })
                }
            }
            if (status == "entregue") {
                OutlinedTextField(recebedor, { recebedor = it }, label = { Text("Quem recebeu *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(doc, { doc = it }, label = { Text("Documento (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Comprovante: foto do canhoto assinado e/ou assinatura na tela *", color = Mut, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
            } else {
                Text("Motivo *", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MOTIVOS_OCORRENCIA.forEach { m -> FilterChip(motivo == m, { motivo = m }, label = { Text(m) }) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                OutlinedButton({ camera.launch(fotoUri) }, Modifier.weight(1f)) {
                    Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(4.dp))
                    Text(if (foto == null) "Foto do canhoto" else "Refazer foto")
                }
                if (status == "entregue") OutlinedButton({ assinando = true }, Modifier.weight(1f)) {
                    Text(if (assinatura == null) "Assinatura" else "Refazer assinatura")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                foto?.let { b -> Miniatura(b) }
                assinatura?.let { b -> Miniatura(b) }
            }
            OutlinedTextField(obs, { obs = it }, label = { Text("Observação") }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
            Spacer(Modifier.height(14.dp))
            Button({ vm.darBaixa(p.getString("lista_id"), Baixa(status, recebedor, doc, motivo, obs, foto, assinatura), fechar) },
                enabled = valido && !vm.busy, modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (status == "entregue") Ok else Red)) {
                Text(if (vm.busy) "Enviando…" else "Confirmar baixa", fontSize = 16.sp)
            }
        }
    }
    if (assinando) AssinaturaDialog({ assinando = false }) { b -> assinatura = b; assinando = false }
}

@Composable
fun Miniatura(b: ByteArray) {
    val bmp = remember(b) { BitmapFactory.decodeByteArray(b, 0, b.size)?.asImageBitmap() }
    if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop,
        modifier = Modifier.size(96.dp).border(1.dp, Soft, RoundedCornerShape(8.dp)))
}

@Composable
fun AssinaturaDialog(cancelar: () -> Unit, ok: (ByteArray) -> Unit) {
    val tracos = remember { mutableStateListOf<List<Offset>>() }
    var atual by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var tam by remember { mutableStateOf(IntSize.Zero) }
    AlertDialog(
        onDismissRequest = cancelar,
        title = { Text("Assinatura de quem recebeu") },
        text = {
            Box(Modifier.fillMaxWidth().heightIn(min = 220.dp).height(240.dp).border(1.dp, Mut, RoundedCornerShape(8.dp))
                .background(Color.White).onSizeChanged { tam = it }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { o -> atual = listOf(o) },
                        onDrag = { ch, _ -> atual = atual + ch.position },
                        onDragEnd = { if (atual.size > 1) tracos.add(atual); atual = emptyList() }
                    )
                }) {
                Canvas(Modifier.fillMaxSize()) {
                    (tracos + listOf(atual)).forEach { t ->
                        if (t.size > 1) {
                            val path = Path().apply { moveTo(t[0].x, t[0].y); t.drop(1).forEach { lineTo(it.x, it.y) } }
                            drawPath(path, Color.Black, style = Stroke(width = 5f, cap = StrokeCap.Round))
                        }
                    }
                }
                if (tracos.isEmpty() && atual.isEmpty()) Text("Assine aqui", color = Mut, modifier = Modifier.align(Alignment.Center))
            }
        },
        confirmButton = {
            TextButton({ if (tracos.isNotEmpty()) ok(assinaturaJpeg(tracos, tam)) }) { Text("Usar assinatura") }
        },
        dismissButton = {
            Row {
                TextButton({ tracos.clear() }) { Text("Limpar") }
                TextButton(cancelar) { Text("Cancelar") }
            }
        }
    )
}

fun assinaturaJpeg(tracos: List<List<Offset>>, tam: IntSize): ByteArray {
    val w = tam.width.coerceAtLeast(200); val h = tam.height.coerceAtLeast(100)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val cv = android.graphics.Canvas(bmp)
    cv.drawColor(android.graphics.Color.WHITE)
    val paint = android.graphics.Paint().apply {
        color = android.graphics.Color.BLACK; strokeWidth = 5f; style = android.graphics.Paint.Style.STROKE
        strokeCap = android.graphics.Paint.Cap.ROUND; strokeJoin = android.graphics.Paint.Join.ROUND; isAntiAlias = true
    }
    tracos.forEach { t ->
        val path = android.graphics.Path(); path.moveTo(t[0].x, t[0].y); t.drop(1).forEach { path.lineTo(it.x, it.y) }
        cv.drawPath(path, paint)
    }
    return ByteArrayOutputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it); it.toByteArray() }
}
