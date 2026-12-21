@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package br.com.mundoembalagens.separacao

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.max

// ---------------- Tema ----------------
val Navy = Color(0xFF0D0B2B)
val Red = Color(0xFFD71920)
val Ok = Color(0xFF1D9E75)
val Warn = Color(0xFFC47A07)
val Bad = Color(0xFFE24B4A)
val Blue = Color(0xFF3B6FD8)
val Bg = Color(0xFFF4F4F7)
val Line = Color(0xFFE4E4EC)
val Mut = Color(0xFF6B6B80)
val Soft = Color(0xFFECECF3)
val Ink = Color(0xFF16162A)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Red, onPrimary = Color.White, secondary = Navy, background = Bg,
            surface = Color.White, surfaceVariant = Soft, onSurface = Ink
        ),
        content = content
    )
}

fun cor(hex: String?, def: Color = Line): Color = try {
    if (hex.isNullOrBlank()) def else Color(android.graphics.Color.parseColor(hex))
} catch (e: Exception) {
    def
}

// ---------------- App ----------------
@Composable
fun App(vm: AppVM) {
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(vm.msg) {
        val m = vm.msg ?: return@LaunchedEffect
        snack.currentSnackbarData?.dismiss()
        snack.showSnackbar(m.text, duration = SnackbarDuration.Short)
    }
    LaunchedEffect(vm.logged) {
        if (vm.logged) {
            vm.start()
            while (true) {
                delay(30_000)
                if (vm.dialog == null && !vm.loading) runCatching { vm.loadAll() }
            }
        }
    }
    if (!vm.logged) Login(vm, snack) else Main(vm, snack)
    vm.dialog?.let { Dialogs(vm, it) }
}

@Composable
fun SnackHost(vm: AppVM, snack: SnackbarHostState) {
    SnackbarHost(snack) { data ->
        Snackbar(snackbarData = data, containerColor = if (vm.msg?.err == true) Bad else Navy, contentColor = Color.White)
    }
}

@Composable
fun Login(vm: AppVM, snack: SnackbarHostState) {
    var em by remember { mutableStateOf(Sb.email ?: "") }
    var pw by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize().background(Navy).padding(24.dp), contentAlignment = Alignment.Center) {
        Surface(shape = RoundedCornerShape(18.dp), color = Color.White) {
            Column(Modifier.padding(24.dp).widthIn(max = 380.dp)) {
                Box(Modifier.size(52.dp).background(Red, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.QrCodeScanner, null, tint = Color.White, modifier = Modifier.size(30.dp))
                }
                Spacer(Modifier.height(14.dp))
                Text("Separação", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text("Entre com o mesmo usuário do portal.", color = Mut, fontSize = 14.sp)
                OutlinedTextField(
                    em, { em = it }, label = { Text("E-mail") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
                )
                OutlinedTextField(
                    pw, { pw = it }, label = { Text("Senha") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (em.isNotBlank() && pw.isNotBlank()) vm.login(em, pw) }),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
                Button(
                    onClick = { vm.login(em, pw) }, enabled = !vm.busy && em.isNotBlank() && pw.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp).height(52.dp)
                ) { Text(if (vm.busy) "Entrando…" else "Entrar", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                Text("App nativo Android (Kotlin)", color = Mut, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
            }
        }
        Box(Modifier.align(Alignment.BottomCenter)) { SnackHost(vm, snack) }
    }
}

data class TabDef(val k: String, val n: String, val icon: ImageVector)

val TABS = listOf(
    TabDef("despacho", "Despacho", Icons.AutoMirrored.Filled.Assignment),
    TabDef("separacao", "Separação", Icons.Filled.QrCodeScanner),
    TabDef("pendencias", "Pendências", Icons.Filled.Inbox),
    TabDef("conferencia", "Conferência", Icons.Filled.Inventory2),
    TabDef("finalizados", "Finalizados", Icons.Filled.TaskAlt),
    TabDef("cancelados", "Cancelados", Icons.Filled.Block)
)

fun badge(vm: AppVM, k: String): Int = when (k) {
    "despacho" -> vm.funil.size
    "separacao" -> vm.fsep.size + vm.devPend.size
    "cancelados" -> vm.devPend.size
    "pendencias" -> vm.pend.size
    "conferencia" -> vm.fconf.size
    else -> 0
}

@Composable
fun Main(vm: AppVM, snack: SnackbarHostState) {
    BackHandler(enabled = vm.det != null) { vm.closeDet() }
    val tabs = TABS.filter { it.k != "despacho" || vm.podeDespacho }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (vm.det != null) davTxt(vm.lista?.s("nrodav")) else "Separação", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (vm.det != null) IconButton(onClick = { vm.closeDet() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Color.White) }
                },
                actions = {
                    IconButton(onClick = { vm.refresh() }) {
                        if (vm.loading) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        else Icon(Icons.Filled.Refresh, "Atualizar", tint = Color.White)
                    }
                    Avatar(vm)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Navy, titleContentColor = Color.White)
            )
        },
        bottomBar = {
            if (vm.det != null) DetBottom(vm)
            else NavigationBar(containerColor = Color.White) {
                tabs.forEach { t ->
                    NavigationBarItem(
                        selected = vm.tab == t.k, onClick = { vm.tab = t.k },
                        icon = {
                            BadgedBox(badge = { val n = badge(vm, t.k); if (n > 0) Badge { Text("$n") } }) { Icon(t.icon, null) }
                        },
                        label = { Text(t.n, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Clip) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Red, selectedTextColor = Red, indicatorColor = Red.copy(alpha = .12f))
                    )
                }
            }
        },
        snackbarHost = { SnackHost(vm, snack) },
        containerColor = Bg
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            if (vm.det != null) Detalhe(vm)
            else when (vm.tab) {
                "despacho" -> Despacho(vm)
                "separacao" -> Fila(vm, "sep")
                "pendencias" -> Pendencias(vm)
                "conferencia" -> Fila(vm, "conf")
                "finalizados" -> Finalizados(vm)
                else -> Cancelados(vm)
            }
        }
    }
}

@Composable
fun Avatar(vm: AppVM) {
    val nome = vm.prof?.s("nome_exibicao") ?: Sb.email ?: "?"
    val ini = nome.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }
    Row(
        Modifier.padding(end = 8.dp).clip(RoundedCornerShape(20.dp)).clickable { vm.dialog = Dlg.Config }.padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(32.dp).background(Color(0xFFB3261E), CircleShape), contentAlignment = Alignment.Center) {
            Text(ini, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        Column(Modifier.padding(start = 6.dp)) {
            Text(nome.split(" ").first(), color = Color.White, fontSize = 13.sp)
            Text(vm.role.uppercase(), color = Color(0xFFF7B500), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// ---------------- Componentes ----------------
@Composable
fun Busca(vm: AppVM) {
    OutlinedTextField(
        vm.q, { vm.q = it }, placeholder = { Text("Buscar por DAV ou cliente…") },
        leadingIcon = { Icon(Icons.Filled.Search, null) }, singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun Titulo(t: String, sub: String) {
    Column {
        Text(t, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text(sub, fontSize = 13.sp, color = Mut)
    }
}

@Composable
fun Meta(t: String, color: Color = Mut, size: Int = 13) = Text(t, fontSize = size.sp, color = color, lineHeight = (size + 4).sp)

@Composable
fun Vazio(t: String) = Text(t, color = Mut, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(24.dp))

@Composable
fun Pill(t: String, fg: Color = Ink, bg: Color = Soft) {
    Text(
        t, color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.background(bg, RoundedCornerShape(7.dp)).padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Composable
fun DavTitle(dav: String?, loja: String?, mod: String? = null) {
    val site = siteMap["${loja ?: ""}|${dav ?: ""}"]
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Ink)) { append(davTxt(dav)) }
            withStyle(SpanStyle(color = Mut)) { append(" · L${loja ?: ""}") }
        }, fontSize = 17.sp)
        if (site != null) Box(Modifier.padding(start = 6.dp)) { Pill("Site #$site", Color(0xFF0369A1), Color(0x1F0EA5E9)) }
        if (mod == "entrega") Box(Modifier.padding(start = 6.dp)) { Pill("Entrega", Color(0xFF15803D), Color(0x1F16A34A)) }
        if (mod == "retirada") Box(Modifier.padding(start = 6.dp)) { Pill(retLabel(loja), Color(0xFF7E22CE), Color(0x1FA855F7)) }
    }
}

/** DAVs com Nº Pedido (pedido da loja virtual): "loja|nrodav" -> nº do pedido */
var siteMap by mutableStateOf<Map<String, String>>(emptyMap())

@Composable
fun PrazoText(ts: String?) {
    val p = prazo(ts) ?: return
    Text(p.first, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = when (p.second) { 2 -> Bad; 1 -> Warn; else -> Mut })
}

@Composable
fun CardBar(barra: Color, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp), color = Color.White, border = BorderStroke(1.dp, Line),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(5.dp).fillMaxHeight().background(barra))
            Column(Modifier.padding(12.dp).weight(1f), content = content)
        }
    }
}

@Composable
fun Foto(vm: AppVM, url: String?, title: String, sub: String, modifier: Modifier = Modifier.size(64.dp)) {
    Box(
        modifier.clip(RoundedCornerShape(9.dp)).background(if (url != null) Color.White else Soft)
            .then(if (url != null) Modifier.clickable { vm.dialog = Dlg.Zoom(url, title, sub, vm.dialog) } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Filled.Inventory2, null, tint = Mut)
        if (url != null) {
            AsyncImage(model = url, contentDescription = title, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().background(Color.White))
            Icon(
                Icons.Filled.ZoomIn, "Ampliar", tint = Color.White,
                modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp).size(18.dp).background(Navy.copy(alpha = .75f), CircleShape).padding(2.dp)
            )
        }
    }
}

@Composable
fun SecHeader(t: String, n: Int, aberto: Boolean?, dot: Color = Mut, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Soft)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(8.dp).background(dot, CircleShape))
        Text(t, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(start = 8.dp).weight(1f))
        Pill("$n", Mut, Color.White)
        if (aberto != null) Icon(if (aberto) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null, tint = Mut)
    }
}

fun dEm(d: String?, h: String?): String = if (d == null || d.length < 10) "—" else "${d.substring(8, 10)}/${d.substring(5, 7)} ${(h ?: "").take(5)}"

// ---------------- Despacho ----------------
@Composable
fun Despacho(vm: AppVM) {
    var aberto by remember { mutableStateOf(true) }
    var lim by remember { mutableIntStateOf(40) }
    val poolF = vm.pool.filter(vm::match)
    val funilF = vm.funil.filter(vm::match)
    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Busca(vm) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Titulo("Despacho de pedidos", "${funilF.size} no funil · ${vm.pool.size} no pool") }
                OutlinedButton(onClick = { vm.abrirPassar() }) { Icon(Icons.Filled.SwapHoriz, null, Modifier.size(18.dp)); Text(" Passar pedidos") }
            }
        }
        item { SecHeader("Pool de pedidos a puxar", poolF.size, aberto) { aberto = !aberto } }
        if (aberto) {
            if (poolF.isEmpty()) item { Vazio("Nenhum DAV no pool.") }
            items(poolF.take(lim), key = { "p${it.s("loja")}-${it.s("nrodav")}" }) { r -> PoolRow(vm, r) }
            if (poolF.size > lim) item {
                TextButton(onClick = { lim += 60 }, modifier = Modifier.fillMaxWidth()) { Text("Mostrar mais (${poolF.size - lim})") }
            }
        }
        vm.etapas.forEach { e ->
            val ls = funilF.filter { it.s("funil_etapa_id") == e.s("id") }
            item(key = "e${e.s("id")}") { SecHeader(e.s("nome") ?: "", ls.size, null, if (e.b("dispara_separacao")) Ok else Mut) }
            if (ls.isEmpty()) item(key = "ev${e.s("id")}") { Vazio("—") }
            items(ls, key = { "f${it.s("id")}" }) { l -> FunilCard(vm, l) }
        }
    }
}

@Composable
fun PoolRow(vm: AppVM, r: JSONObject) {
    val loja = r.s("loja") ?: ""
    val dav = r.s("nrodav") ?: ""
    Surface(shape = RoundedCornerShape(12.dp), color = Color.White, border = BorderStroke(1.dp, Line)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).clickable { vm.davItens(loja, dav) }) {
                DavTitle(dav, loja)
                Meta("${r.s("nome_cliente") ?: ""} · ${dEm(r.s("dataemissao"), r.s("horaemissao"))} · ${r.optInt("itens")} item(ns) · ${brl(r.d("valortotal"))}")
                Spacer(Modifier.height(4.dp))
                Pill(r.s("vendedor") ?: "—")
            }
            Button(onClick = { vm.puxar(r) }, modifier = Modifier.padding(start = 8.dp)) {
                Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Text("Puxar", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun FunilCard(vm: AppVM, l: JSONObject) {
    val id = l.s("id") ?: return
    val c = vm.classes.firstOrNull { it.s("id") == l.s("classificacao_id") }
    val et = vm.etapas.firstOrNull { it.s("id") == l.s("funil_etapa_id") }
    val md = vm.mod[id]
    val pode = et?.b("dispara_separacao") == true && c != null && md != null
    CardBar(cor(c?.s("cor"))) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f).clickable { vm.davItens(l.s("loja") ?: "", l.s("nrodav") ?: "") }) {
                DavTitle(l.s("nrodav"), l.s("loja"), vm.mod[l.s("lista_id") ?: l.s("id") ?: ""])
                Meta("${l.s("nome_cliente") ?: ""} · ${brl(l.d("valortotal"))} · ${l.s("canal_venda") ?: ""}")
            }
            PrazoText(l.s("prazo_limite"))
        }
        Meta("CLASSIFICAÇÃO", size = 11)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            vm.classes.forEach { k ->
                FilterChip(
                    selected = k.s("id") == l.s("classificacao_id"), onClick = { vm.classe(id, k.s("id") ?: "") },
                    label = { Text(k.s("nome") ?: "") },
                    leadingIcon = { Box(Modifier.size(9.dp).background(cor(k.s("cor")), CircleShape)) }
                )
            }
        }
        Meta("ENTREGA OU RETIRADA", size = 11)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = md == "entrega", onClick = { vm.modalidade(id, "entrega") }, label = { Text("Entrega") },
                leadingIcon = { Icon(Icons.Filled.LocalShipping, null, Modifier.size(16.dp)) })
            FilterChip(selected = md == "retirada", onClick = { vm.modalidade(id, "retirada") }, label = { Text(retLabel(l.s("loja"))) },
                leadingIcon = { Icon(Icons.Filled.Store, null, Modifier.size(16.dp)) })
        }
        Meta("ETAPA", size = 11)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            vm.etapas.forEach { e ->
                FilterChip(selected = e.s("id") == l.s("funil_etapa_id"), onClick = { vm.etapa(id, e.s("id") ?: "") }, label = { Text(e.s("nome") ?: "") })
            }
        }
        Meta("Responsável: ${vm.nomeUser(l.s("despachado_por"))}", Ink, 12)
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { vm.dialog = Dlg.Cancelar(id, l.s("nrodav") ?: "") }, colors = ButtonDefaults.outlinedButtonColors(contentColor = Bad)) { Text("Cancelar") }
            OutlinedButton(onClick = { vm.dialog = Dlg.Direcionar(id, l.s("nrodav")) }) { Icon(Icons.Filled.SwapHoriz, "Direcionar") }
            Button(onClick = { vm.enviar(id) }, enabled = pode, modifier = Modifier.weight(1f)) { Text("Enviar p/ separação", fontWeight = FontWeight.Bold) }
        }
        if (!pode) Meta(
            when {
                else -> "Para enviar: " + listOfNotNull(
                    if (c == null) "defina a classificação" else null,
                    if (md == null) "informe se é entrega ou retirada" else null,
                    if (et?.b("dispara_separacao") != true) "mova para uma etapa que libera a separação" else null
                ).joinToString(", ") + "."
            }, size = 12
        )
    }
}

// ---------------- Filas ----------------
@Composable
fun Fila(vm: AppVM, kind: String) {
    val l = (if (kind == "sep") vm.fsep else vm.fconf).filter(vm::match)
    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Busca(vm) }
        if (kind == "sep") {
            val dv = vm.devPend.filter(vm::match)
            if (dv.isNotEmpty()) {
                item {
                    Column {
                        Text("Devoluções pendentes", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Warn)
                        Meta("Pedidos cancelados que já tinham itens separados — devolva os itens ao estoque e confirme")
                    }
                }
                items(dv, key = { "dev-" + (it.s("id") ?: "") }) { x -> DevCard(vm, x) }
                item { Spacer(Modifier.height(6.dp)) }
            }
        }
        item { Titulo(if (kind == "sep") "Fila de separação" else "Fila de conferência", "${l.size} pedido(s) · ordenado por prazo") }
        if (l.isEmpty()) item { Vazio(if (kind == "sep") "Nenhum pedido aguardando separação." else "Nenhum pedido aguardando conferência.") }
        items(l, key = { it.s("id") ?: "" }) { r -> FilaCard(vm, r, kind) }
    }
}

@Composable
fun FilaCard(vm: AppVM, r: JSONObject, kind: String) {
    val id = r.s("id") ?: return
    val tot = r.optInt("total_itens")
    val done = if (kind == "sep") r.optInt("separados") else r.optInt("conferidos")
    val quem = if (kind == "sep") r.s("separador_nome") else r.s("conferente_nome")
    val meu = (if (kind == "sep") r.s("separador_id") else r.s("conferente_id")) == vm.me
    val emCurso = r.s("status") == "em_separacao" || r.s("status") == "em_conferencia"
    val classe = cor(r.s("classe_cor"))
    CardBar(classe, onClick = { vm.openDet(kind, id) }) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            DavTitle(r.s("nrodav"), r.s("loja"), vm.mod[r.s("lista_id") ?: r.s("id") ?: ""])
            r.s("classe_nome")?.let { Pill(it, classe, classe.copy(alpha = .15f)) }
            if (emCurso) Pill(if (kind == "sep") "em separação" else "em conferência", Blue, Blue.copy(alpha = .13f))
            if (r.optInt("retorno_itens") > 0) Pill("${r.optInt("retorno_itens")} retorno", Bad, Bad.copy(alpha = .13f))
        }
        Meta("${r.s("nome_cliente") ?: ""} · ${r.s("canal_venda") ?: ""} · ${brl(r.d("valortotal"))}")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 4.dp)) {
            PrazoText(r.s("prazo_limite"))
            Meta("$done/$tot itens", size = 12)
            if (kind == "conf") r.s("separador_nome")?.let { Meta("Sep.: $it", size = 12) }
            if (quem != null) Meta(if (meu) "Com você" else quem, if (meu) Ok else Mut, 12)
        }
        LinearProgressIndicator(
            progress = { if (tot > 0) done.toFloat() / tot else 0f },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(6.dp).clip(RoundedCornerShape(3.dp)),
            color = Ok, trackColor = Soft
        )
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val travado = kind == "sep" && vm.semSeparar
            Button(onClick = { vm.openDet(kind, id) }, enabled = !travado, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
                Text(if (emCurso && quem != null && !meu) "Ver" else if (emCurso) "Continuar" else if (kind == "sep") "Separar" else "Conferir", fontWeight = FontWeight.Bold)
            }
            if (vm.isAdmin && emCurso && quem != null) OutlinedButton(onClick = {
                vm.dialog = Dlg.Confirm(
                    if (kind == "sep") "Liberar separação?" else "Liberar conferência?",
                    "O DAV ${r.s("nrodav")} sai de $quem e volta para a fila. O que já foi feito é mantido.", "Liberar", true
                ) { vm.desassociar(id) }
            }) { Text("Liberar") }
            if (vm.podeDespacho) OutlinedButton(
                onClick = { vm.dialog = Dlg.Cancelar(id, r.s("nrodav") ?: "") },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Bad)
            ) { Text("Cancelar") }
        }
    }
}

// ---------------- Detalhe (separação / conferência) ----------------
sealed class Linha {
    class H(val t: String, val n: Int) : Linha()
    class I(val o: JSONObject) : Linha()
}

@Composable
fun Detalhe(vm: AppVM) {
    val kind = vm.det?.first ?: "sep"
    val l = vm.lista
    val ctx = LocalContext.current
    var scan by remember { mutableStateOf("") }
    val its = vm.itensVisiveis()
    val linhas = remember(its, vm.ord) {
        if (vm.ord != "dep") its.map { Linha.I(it) }
        else {
            val out = mutableListOf<Linha>()
            var last: String? = null
            its.forEach { i ->
                val d = i.s("departamento") ?: "Sem departamento"
                if (d != last) { out.add(Linha.H(d, its.count { (it.s("departamento") ?: "Sem departamento") == d })); last = d }
                out.add(Linha.I(i))
            }
            out
        }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(vm.foco, linhas.size) {
        val idx = linhas.indexOfFirst { it is Linha.I && it.o.s("id") == vm.foco }
        if (idx >= 0) listState.animateScrollToItem(idx)
    }
    fun enviar() { if (scan.isNotBlank()) vm.onCode(scan); scan = "" }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.background(Bg).padding(horizontal = 12.dp, vertical = 8.dp)) {
            if (l == null) { LinearProgressIndicator(Modifier.fillMaxWidth()); return@Column }
            val tot = vm.items.size
            val feitos = if (kind == "sep") vm.items.count { it.s("status_sep") != "pendente" }
            else vm.items.count { it.s("status_conf") == "conferido" || it.s("status_sep") == "em_falta" }
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    DavTitle(l.s("nrodav"), l.s("loja"), vm.mod[l.s("lista_id") ?: l.s("id") ?: ""])
                    Meta("${l.s("nome_cliente") ?: ""} · ${brl(l.d("valortotal"))}", size = 12)
                }
                PrazoText(l.s("prazo_limite"))
            }
            LinearProgressIndicator(
                progress = { if (tot > 0) feitos.toFloat() / tot else 0f },
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).height(6.dp).clip(RoundedCornerShape(3.dp)), color = Ok, trackColor = Soft
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = scan,
                    onValueChange = { v -> if (v.contains('\n')) { scan = v; enviar() } else scan = v },
                    placeholder = { Text("Bipe ou digite o EAN / código") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { enviar() }),
                    modifier = Modifier.weight(1f).onPreviewKeyEvent { e ->
                        if (e.key == Key.Enter || e.key == Key.NumPadEnter) { if (e.type == KeyEventType.KeyUp) enviar(); true } else false
                    }
                )
                Button(
                    onClick = { lerCodigoCamera(ctx, { vm.onCode(it) }, { vm.toast(it, true) }) },
                    contentPadding = PaddingValues(0.dp), shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.padding(start = 8.dp).size(56.dp)
                ) { Icon(Icons.Filled.PhotoCamera, "Ler com a câmera") }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = vm.filtro == "pend", onClick = { vm.filtro = "pend" }, label = { Text("A fazer") })
                FilterChip(selected = vm.filtro == "all", onClick = { vm.filtro = "all" }, label = { Text("Todos ($tot)") })
                AssistChip(
                    onClick = { vm.cicloOrdem() },
                    label = { Text(when (vm.ord) { "end" -> "Por endereço"; "dep" -> "Por departamento"; else -> "Ordem do pedido" }) },
                    leadingIcon = { Icon(if (vm.ord == "dep") Icons.Filled.Category else Icons.Filled.Place, null, Modifier.size(18.dp), tint = Blue) }
                )
                AssistChip(
                    onClick = { vm.dialog = Dlg.Config },
                    label = { Text(if (vm.modo == "qty") "Bipe + qtde" else "Bipe 1 a 1") },
                    leadingIcon = { Icon(if (vm.modo == "qty") Icons.Filled.Tag else Icons.Filled.QrCodeScanner, null, Modifier.size(18.dp)) }
                )
            }
            Banner(vm, kind, l)
        }
        LazyColumn(
            state = listState, contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.weight(1f)
        ) {
            if (l != null && its.isEmpty()) item {
                Vazio(if (vm.filtro == "pend") (if (kind == "sep") "Tudo separado. Confira e conclua." else "Todos os itens conferidos.") else "Sem itens.")
            }
            linhas.forEach { li ->
                when (li) {
                    is Linha.H -> item(key = "h${li.t}") {
                        Text("${li.t.uppercase()} · ${li.n}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Mut, modifier = Modifier.padding(top = 8.dp))
                    }
                    is Linha.I -> item(key = li.o.s("id") ?: li.hashCode().toString()) {
                        if (kind == "sep") ItemSep(vm, li.o) else ItemConf(vm, li.o)
                    }
                }
            }
        }
    }
}

@Composable
fun Banner(vm: AppVM, kind: String, l: JSONObject) {
    val st = l.s("status")
    @Composable
    fun box(red: Boolean, texto: String, botao: String?, acao: () -> Unit) {
        Surface(
            shape = RoundedCornerShape(12.dp), color = if (red) Bad.copy(alpha = .08f) else Blue.copy(alpha = .08f),
            border = BorderStroke(1.dp, if (red) Bad.copy(alpha = .3f) else Blue.copy(alpha = .3f)),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        ) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(texto, fontSize = 14.sp, modifier = Modifier.weight(1f))
                if (botao != null) Button(onClick = acao, modifier = Modifier.padding(start = 8.dp)) { Text(botao, fontWeight = FontWeight.Bold) }
            }
        }
    }
    if (kind == "sep") {
        val meu = l.s("separador_id") == vm.me
        val livre = st == "aguardando" || (st == "em_separacao" && l.s("separador_id") == null)
        when {
            st !in listOf("aguardando", "em_separacao") -> box(false, "Este pedido já saiu da separação ($st).", null) {}
            vm.ativoSep -> {}
            vm.semSeparar -> box(false, "Somente leitura — vendedores não separam pedidos.", null) {}
            livre || meu -> box(false, "Assuma o pedido para começar a separar.", "Assumir") { vm.assumir() }
            else -> box(true, "Pedido em separação por outra pessoa. Somente leitura.", if (vm.isAdmin) "Liberar" else null) { vm.desassociar(l.s("id") ?: "") }
        }
    } else {
        val meu = l.s("conferente_id") == vm.me
        val bloq = !vm.cfg.optBoolean("conf_permite_mesmo_separador", true) && l.s("separador_id") == vm.me && !vm.isAdmin
        when {
            st !in listOf("separado", "em_conferencia") -> box(false, "Este pedido não está mais na conferência ($st).", null) {}
            vm.ativoConf -> {}
            st == "separado" || meu -> box(
                false,
                "Assuma para conferir. Conferência às cegas: conte o que está no volume." + if (bloq) "\nVocê separou este pedido: outra pessoa precisa conferir." else "",
                "Assumir"
            ) { vm.assumirConf() }
            else -> box(true, "Pedido em conferência por outra pessoa. Somente leitura.", if (vm.isAdmin) "Liberar" else null) { vm.desassociar(l.s("id") ?: "") }
        }
    }
}

@Composable
fun ItemInfo(vm: AppVM, i: JSONObject, extra: @Composable ColumnScope.() -> Unit) {
    val desc = i.s("descricao") ?: ""
    val sub = listOfNotNull(i.s("cod_produto")?.let { "Cód $it" }, i.s("ean")?.let { "EAN ${strip(it)}" }).joinToString(" · ")
    val zoomSub = listOfNotNull(sub, i.s("endereco_gondola")?.let { "Endereço $it" }, i.s("departamento"), "Pedido ${qf(i.d("qtd_pedida"))} ${i.s("unidade") ?: ""}").joinToString(" · ")
    Row {
        Foto(vm, i.s("imagem_url"), desc, zoomSub)
        Column(Modifier.padding(start = 10.dp).weight(1f)) {
            Text(desc, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Ink, lineHeight = 19.sp)
            Meta(sub, size = 12)
            i.s("endereco_gondola")?.let {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                    Icon(Icons.Filled.Place, null, tint = Blue, modifier = Modifier.size(16.dp))
                    Text(it, color = Blue, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
            EmbBox(i)
            extra()
        }
    }
}

fun unidTxt(i: JSONObject): String = i.d("emb_qtd")?.takeIf { it > 1 }?.let { "emb. c/${qf(it)}" } ?: (i.s("unidade") ?: "")

@Composable
fun EmbBox(i: JSONObject) {
    val q = i.d("emb_qtd") ?: 0.0
    val ped = i.d("qtd_pedida") ?: 0.0
    val un = i.s("unidade") ?: "UN"
    val (fg, txt) = when {
        q > 1 -> Blue to "Vendido em embalagem${i.s("emb_desc")?.let { ": $it" } ?: ""}\n${qf(ped)} embalagens c/${qf(q)} = ${qf(ped * q)} $un · ao bipar, 1 leitura por embalagem"
        i.b("emb_alerta") -> Warn to "Atenção: pode ser venda em embalagem.\nO preço no DAV é ≈ ${qf(i.d("emb_estimada"))}× o da unidade. Confira no DAV se são ${qf(ped)} $un ou ${qf(ped)} pacotes/caixas."
        else -> return
    }
    Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(10.dp)).background(fg.copy(alpha = .12f)).padding(8.dp)) {
        Icon(Icons.Filled.Inventory2, null, tint = fg, modifier = Modifier.size(18.dp))
        Text(txt, color = fg, fontSize = 13.sp, lineHeight = 17.sp, modifier = Modifier.padding(start = 6.dp))
    }
}

@Composable
fun ItemSep(vm: AppVM, i: JSONObject) {
    val id = i.s("id") ?: return
    val ativo = vm.ativoSep
    val c = vm.cnt[id] ?: 0.0
    val sub = i.s("origem") == "substituicao"
    val st = i.s("status_sep")
    val ag = i.b("aguardando_sub")
    val pend = st == "pendente"
    val foco = vm.foco == id
    val ped = i.d("qtd_pedida")
    fun falta() {
        vm.dialog = Dlg.Confirm("Marcar em falta?", "${i.s("descricao")} será marcado como em falta. Você ainda pode propor um substituto.", "Marcar falta", true) {
            vm.marcar(i, "em_falta", perguntarSub = true)
        }
    }
    Surface(
        shape = RoundedCornerShape(12.dp), color = Color.White,
        border = BorderStroke(if (foco) 2.dp else 1.dp, if (foco) Blue else Line),
        modifier = Modifier.fillMaxWidth().alpha(if (!pend && !ag) .65f else 1f)
    ) {
        Column(Modifier.padding(10.dp)) {
            ItemInfo(vm, i) {
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 4.dp)) {
                    Text(qf(ped), fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text(" ${unidTxt(i)}", fontSize = 13.sp, color = Mut, modifier = Modifier.padding(bottom = 4.dp))
                    if (!pend && i.d("qtd_separada") != null) Meta("   separado ${qf(i.d("qtd_separada"))}", size = 12)
                    if (pend && c > 0) Text("   Bipado ${qf(c)}", color = Blue, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(bottom = 4.dp))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
                    when {
                        ag -> Pill("Aguardando aprovação da substituição", Warn, Warn.copy(alpha = .14f))
                        st == "separado" -> Pill("Separado", Ok, Ok.copy(alpha = .13f))
                        st == "parcial" -> Pill("Parcial", Warn, Warn.copy(alpha = .14f))
                        st == "em_falta" -> Pill("Em falta", Bad, Bad.copy(alpha = .13f))
                    }
                    if (vm.ord != "dep") i.s("departamento")?.let { Pill(it) }
                    if (sub) Pill("Substituto", Blue, Blue.copy(alpha = .13f))
                    if (i.b("divergencia_flag")) Pill("Retorno da conferência", Bad, Bad.copy(alpha = .13f))
                }
            }
            if (ativo && !ag) {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (pend) {
                        when {
                            vm.modo == "qty" -> Button(onClick = { vm.dialog = Dlg.Qtd(i, "sep") }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Tag, null, Modifier.size(18.dp)); Text("Informar qtde", fontWeight = FontWeight.Bold)
                            }
                            strip(i.s("ean")).isNotEmpty() -> {
                                Surface(shape = RoundedCornerShape(9.dp), border = BorderStroke(1.dp, Line), modifier = Modifier.weight(1f).height(40.dp)) {
                                    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.QrCodeScanner, null, Modifier.size(18.dp)); Text(" Bipe · ${qf(c)}/${qf(ped)}", fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (c > 0) Button(onClick = {
                                    vm.dialog = Dlg.Confirm("Fechar item parcial?", "${i.s("descricao")}: ${qf(c)} de ${qf(ped)}. O restante fica como não atendido.", "Fechar parcial", false) {
                                        vm.marcar(i, "parcial", c)
                                    }
                                }, colors = ButtonDefaults.buttonColors(containerColor = Ok)) { Text("Fechar ${qf(c)}") }
                            }
                            else -> {
                                Button(onClick = { vm.marcar(i, "separado") }, colors = ButtonDefaults.buttonColors(containerColor = Ok), modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.Check, null, Modifier.size(18.dp)); Text("Separado", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(onClick = { vm.dialog = Dlg.Qtd(i, "sep") }) { Text("Parcial") }
                            }
                        }
                        OutlinedButton(onClick = { falta() }, colors = ButtonDefaults.outlinedButtonColors(contentColor = Bad)) { Text("Falta") }
                        if (!sub) IconButton(onClick = { vm.dialog = Dlg.Sub(SubState(i)) }) { Icon(Icons.Filled.SwapHoriz, "Substituir") }
                    } else {
                        OutlinedButton(onClick = { vm.marcar(i, "pendente") }) {
                            Icon(Icons.AutoMirrored.Filled.Undo, null, Modifier.size(18.dp)); Text("Desfazer")
                        }
                        if ((st == "em_falta" || st == "parcial") && !sub) OutlinedButton(onClick = { vm.dialog = Dlg.Sub(SubState(i)) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.SwapHoriz, null, Modifier.size(18.dp)); Text(if (st == "parcial") "Substituto p/ o que faltou" else "Propor substituto")
                        }
                    }
                }
                if (pend && vm.modo != "qty" && strip(i.s("ean")).isEmpty()) Meta("Item sem EAN cadastrado: confirmação manual.", size = 12)
            }
        }
    }
}

@Composable
fun ItemConf(vm: AppVM, i: JSONObject) {
    val id = i.s("id") ?: return
    val ativo = vm.ativoConf
    val conferivel = i.s("status_sep") in listOf("separado", "parcial")
    val sc = i.s("status_conf")
    val v = vm.cnt[id] ?: (i.d("qtd_conferida") ?: 0.0)
    val foco = vm.foco == id
    Surface(
        shape = RoundedCornerShape(12.dp), color = Color.White,
        border = BorderStroke(if (foco) 2.dp else 1.dp, if (foco) Blue else Line),
        modifier = Modifier.fillMaxWidth().alpha(if (sc == "conferido" || !conferivel) .65f else 1f)
    ) {
        Column(Modifier.padding(10.dp)) {
            ItemInfo(vm, i) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                    when {
                        !conferivel -> Pill("Em falta — não conferir", Bad, Bad.copy(alpha = .13f))
                        sc == "conferido" -> Pill("Conferido", Ok, Ok.copy(alpha = .13f))
                        sc == "divergente" -> Pill("Divergente", Bad, Bad.copy(alpha = .13f))
                        else -> Pill("A conferir")
                    }
                    if (vm.ord != "dep") i.s("departamento")?.let { Pill(it) }
                    if (i.s("origem") == "substituicao") Pill("Substituto", Blue, Blue.copy(alpha = .13f))
                }
                if (sc == "conferido" || sc == "divergente") Text(
                    "Separado ${qf(i.d("qtd_separada"))} · Conferido ${qf(i.d("qtd_conferida"))}",
                    color = if (sc == "divergente") Bad else Ok, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp)
                )
            }
            if (ativo && conferivel) {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, Line)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { vm.cnt[id] = max(0.0, v - 1) }) { Icon(Icons.Filled.Remove, "Menos") }
                            Text(qf(v), fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                                modifier = Modifier.width(56.dp).clickable { vm.dialog = Dlg.Qtd(i, "conf") })
                            IconButton(onClick = { vm.cnt[id] = v + 1 }) { Icon(Icons.Filled.Add, "Mais") }
                        }
                    }
                    Button(onClick = { vm.conferir(i, v) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Check, null, Modifier.size(18.dp)); Text(if (sc == "pendente") "Conferir" else "Reconferir", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun DetBottom(vm: AppVM) {
    val kind = vm.det?.first ?: return
    if (kind == "sep" && vm.ativoSep) {
        val pend = vm.items.count { it.s("status_sep") == "pendente" || it.b("aguardando_sub") }
        Surface(shadowElevation = 8.dp, color = Color.White) {
            Button(
                onClick = { vm.concluirSep() }, enabled = pend == 0,
                colors = ButtonDefaults.buttonColors(containerColor = Ok),
                modifier = Modifier.fillMaxWidth().padding(12.dp).height(52.dp)
            ) { Icon(Icons.Filled.Check, null); Text(if (pend > 0) " Faltam $pend item(ns)" else " Concluir separação", fontWeight = FontWeight.Bold, fontSize = 16.sp) }
        }
    } else if (kind == "conf" && vm.ativoConf) {
        val div = vm.items.count { it.s("status_conf") == "divergente" }
        val falta = vm.items.count { it.s("status_sep") in listOf("separado", "parcial") && it.s("status_conf") != "conferido" }
        Surface(shadowElevation = 8.dp, color = Color.White) {
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (div > 0) OutlinedButton(
                    onClick = { vm.devolver() }, colors = ButtonDefaults.outlinedButtonColors(contentColor = Bad),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text("Devolver $div", fontWeight = FontWeight.Bold) }
                Button(
                    onClick = { vm.concluirConf() }, enabled = falta == 0, colors = ButtonDefaults.buttonColors(containerColor = Ok),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text(if (falta > 0) "Faltam $falta" else "Concluir conferência", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

// ---------------- Pendências ----------------
data class Cmp(val desc: String?, val cod: String?, val img: String?, val qtd: Double?, val un: String?, val preco: Double?, val estoque: Double? = null)

@Composable
fun CmpBox(vm: AppVM, o: Cmp, s: Cmp) {
    val to = (o.qtd ?: 0.0) * (o.preco ?: 0.0)
    val ts = s.preco?.let { (s.qtd ?: 0.0) * it }
    val d = ts?.let { it - to }
    @Composable
    fun col(x: Cmp, rotulo: String, mod: Modifier) {
        Column(mod.background(Soft, RoundedCornerShape(10.dp)).padding(8.dp)) {
            Text(rotulo.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Mut)
            Foto(vm, x.img, x.desc ?: "", x.cod?.let { "Cód $it" } ?: "", Modifier.fillMaxWidth().height(84.dp).padding(top = 6.dp))
            Text(x.desc ?: "", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp), lineHeight = 16.sp)
            Meta("Cód ${x.cod ?: "—"}", size = 12)
            Meta("${qf(x.qtd)} ${x.un ?: ""} × ${x.preco?.let { brl(it) } ?: "—"}", size = 12)
            Text(x.preco?.let { brl((x.qtd ?: 0.0) * it) } ?: "Sem preço", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            x.estoque?.let { Meta("Estoque loja: ${qf(it)}", size = 12) }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        col(o, "Pedido", Modifier.weight(1f))
        col(s, "Substituto", Modifier.weight(1f))
    }
    val (txt, fg, bg) = when {
        d == null -> Triple("Substituto sem preço cadastrado na loja", Ink, Soft)
        abs(d) < 0.005 -> Triple("Mesmo valor", Ink, Soft)
        else -> {
            val pc = if (to > 0) " (${if (d > 0) "+" else "−"}${qf(abs(d) / to * 100)}%)" else ""
            Triple(
                "Diferença: ${if (d > 0) "+" else "−"}${brl(abs(d))}$pc · ${if (d > 0) "substituto mais caro" else "substituto mais barato"}",
                if (d > 0) Bad else Ok, if (d > 0) Bad.copy(alpha = .1f) else Ok.copy(alpha = .1f)
            )
        }
    }
    Text(txt, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).background(bg, RoundedCornerShape(10.dp)).padding(10.dp))
}

@Composable
fun Pendencias(vm: AppVM) {
    val l = vm.pend.filter(vm::match)
    // Alterações do ERP agrupadas por pedido; demais pendências individuais
    val grupos = remember(l) {
        val m = LinkedHashMap<String, MutableList<JSONObject>>()
        l.forEach { p -> val k = if (p.s("origem") == "reconciliacao") "r:" + p.s("lista_id") else p.s("id") ?: ""; m.getOrPut(k) { mutableListOf() }.add(p) }
        m.entries.map { it.key to it.value.toList() }
    }
    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Busca(vm) }
        item { Titulo("Pendências", "Substituições, faltas da separação e DAVs alterados no ERP — tudo passa por aqui antes da conferência") }
        if (grupos.isEmpty()) item { Vazio("Nenhuma pendência em aberto.") }
        items(grupos, key = { it.first }) { (_, g) ->
            val p = g[0]
            when {
                p.s("origem") == "reconciliacao" -> PendErp(vm, g)
                p.s("tipo") == "falta" -> PendFalta(vm, p)
                else -> PendSub(vm, p)
            }
        }
    }
}

@Composable
fun PendTopo(p: JSONObject, rotulo: String, fg: Color, vm: AppVM? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { Pill(rotulo, fg, fg.copy(alpha = .13f)) }
        if (vm != null && vm.podeDespacho) TextButton(onClick = { vm.dialog = Dlg.Direcionar(p.s("lista_id"), p.s("nrodav")) }) {
            Icon(Icons.Filled.SwapHoriz, null, Modifier.size(16.dp)); Text(" Transferir", fontSize = 13.sp)
        }
    }
    Row(Modifier.padding(top = 6.dp)) {
        Column(Modifier.weight(1f)) {
            DavTitle(p.s("nrodav"), p.s("loja"), vm?.mod?.get(p.s("lista_id") ?: p.s("id") ?: ""))
            Meta("${p.s("nome_cliente") ?: ""}${p.s("criada_por_nome")?.let { " · por $it" } ?: ""} em ${dt(p.s("criada_em"))}", size = 12)
        }
        PrazoText(p.s("prazo_limite"))
    }
}

@Composable
fun PendSub(vm: AppVM, p: JSONObject) {
    val id = p.s("id") ?: ""
    var m by remember(id) { mutableStateOf("") }
    CardBar(Warn) {
        PendTopo(p, "Substituição proposta", Warn, vm)
        CmpBox(
            vm,
            Cmp(p.s("original_desc"), p.s("original_cod"), p.s("original_img"), p.d("original_qtd"), p.s("original_unidade"), p.d("original_preco")),
            Cmp(p.s("sub_desc"), p.s("sub_cod"), p.s("sub_img"), p.d("sub_qtd"), p.s("sub_unidade"), p.d("sub_preco"), p.d("sub_estoque"))
        )
        p.s("obs")?.let { Meta("Obs. do separador: $it", size = 13) }
        OutlinedTextField(m, { m = it }, label = { Text("Mensagem (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                vm.dialog = Dlg.Confirm("Rejeitar substituição?", "O item original fica como em falta.", "Rejeitar", true) { vm.pendRes(id, false, m) }
            }, colors = ButtonDefaults.outlinedButtonColors(contentColor = Bad), modifier = Modifier.weight(1f)) { Text("Rejeitar") }
            Button(onClick = { vm.pendRes(id, true, m) }, colors = ButtonDefaults.buttonColors(containerColor = Ok), modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Check, null, Modifier.size(18.dp)); Text("Aprovar", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun PendFalta(vm: AppVM, p: JSONObject) {
    val id = p.s("id") ?: ""
    var m by remember(id) { mutableStateOf("") }
    val det = p.optJSONObject("detalhe") ?: JSONObject()
    val ped = p.d("original_qtd") ?: det.d("qtd_pedida") ?: 0.0
    val sep = p.d("qtd_separada") ?: det.d("qtd_separada") ?: 0.0
    val preco = p.d("original_preco")
    CardBar(Bad) {
        PendTopo(p, "Divergência na separação", Bad, vm)
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.Top) {
            Foto(vm, p.s("original_img"), p.s("original_desc") ?: "", "Cód ${p.s("original_cod") ?: ""}")
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(p.s("original_desc") ?: "", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Meta("Cód ${p.s("original_cod") ?: "—"}", size = 12)
                Text("Pedido ${qf(ped)} ${p.s("original_unidade") ?: ""} · Separado ${qf(sep)} · ${if (sep > 0) "parcial" else "em falta"}", fontSize = 14.sp, color = Bad)
                preco?.let { Meta("Impacto: −${brl((ped - sep).coerceAtLeast(0.0) * it)}", size = 12) }
            }
        }
        OutlinedTextField(m, { m = it }, label = { Text("Mensagem (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                vm.dialog = Dlg.Confirm("Devolver para a separação?", "O item volta para o separador procurar de novo. O pedido sai da fila de conferência até ser separado.", "Devolver", false) { vm.faltaRes(id, "devolver", m) }
            }, modifier = Modifier.weight(1f)) { Text("Devolver") }
            Button(onClick = { vm.faltaRes(id, "aceitar", m) }, colors = ButtonDefaults.buttonColors(containerColor = Ok), modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Check, null, Modifier.size(18.dp)); Text(if (sep > 0) "Aceitar parcial" else "Aceitar falta", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun PendErp(vm: AppVM, g: List<JSONObject>) {
    val p = g[0]
    val lid = p.s("lista_id") ?: ""
    val dav = p.s("nrodav") ?: ""
    val canc = g.any { it.optJSONObject("detalhe")?.optBoolean("cancelado_erp") == true }
    CardBar(Blue) {
        PendTopo(p, "DAV alterado no ERP · ${statusNome(p.s("lista_status"))}", Blue, vm)
        if (canc) Meta("O DAV foi cancelado no ERP. Cancele o pedido aqui ou ignore se foi engano.", Bad, 14)
        else {
            Meta("O cliente pediu mudanças no DAV. Confira e envie a atualização para a separação" +
                if (p.s("lista_status") in listOf("separado", "em_conferencia", "concluido")) " (o pedido volta para a separação)." else ".", size = 13)
            g.forEach { x ->
                val d = x.optJSONObject("detalhe") ?: JSONObject()
                val (rot, c) = when (x.s("tipo")) { "erp_add" -> "+ incluído" to Ok; "erp_remove" -> "− removido" to Bad; else -> "quantidade" to Warn }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pill(rot, c, c.copy(alpha = .13f))
                    Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                        Text(d.s("descricao") ?: "", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Meta("Cód ${d.s("cod") ?: ""}", size = 11)
                    }
                    Text(when (x.s("tipo")) { "erp_qtd" -> "${qf(d.d("de"))} → ${qf(d.d("para"))}"; else -> "${qf(d.d("qtd"))} ${d.s("unidade") ?: ""}" }, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                vm.dialog = Dlg.Confirm("Ignorar a alteração?", "O pedido continua como está. Uma nova mudança no DAV $dav gera outra pendência.", "Ignorar", true) { vm.erpIgnorar(lid) }
            }) { Text("Ignorar") }
            if (canc) Button(onClick = { vm.dialog = Dlg.Cancelar(lid, dav) }, colors = ButtonDefaults.buttonColors(containerColor = Bad), modifier = Modifier.weight(1f)) { Text("Cancelar pedido") }
            else Button(onClick = {
                vm.dialog = Dlg.Confirm("Enviar atualização para separação?", "As mudanças do DAV $dav serão aplicadas. Itens novos ou com quantidade alterada voltam para o separador.", "Enviar", false) { vm.erpAplicar(lid) }
            }, modifier = Modifier.weight(1f)) { Text("Enviar para separação", fontWeight = FontWeight.Bold) }
        }
    }
}

// ---------------- Finalizados / Cancelados ----------------
@Composable
fun Finalizados(vm: AppVM) {
    val l = vm.fin.filter(vm::match)
    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Busca(vm) }
        item { Titulo("Finalizados", "${l.size} pedido(s) separados e conferidos") }
        if (l.isEmpty()) item { Vazio("Nenhum pedido finalizado.") }
        items(l, key = { it.s("id") ?: "" }) { f ->
            val id = f.s("id") ?: ""
            val fat = vm.fat[id] != null
            CardBar(if (fat) Ok else Blue, onClick = { vm.abrirFin(f) }) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        DavTitle(f.s("nrodav"), f.s("loja"), vm.mod[f.s("lista_id") ?: f.s("id") ?: ""])
                        Meta("${f.s("nome_cliente") ?: ""} · ${brl(f.d("valortotal"))}")
                    }
                    if (fat) Pill("Faturado", Ok, Ok.copy(alpha = .13f)) else Pill("A faturar", Blue, Blue.copy(alpha = .13f))
                }
                Meta("Concluído ${dt(f.s("concluido_em"))} · Sep. ${f.s("separador_nome") ?: "—"} · Conf. ${f.s("conferente_nome") ?: "—"}", size = 12)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                    val n = vm.vols[id] ?: 0
                    if (n > 0) Pill("$n volume(s)") else Pill("Gerar volumes", Warn, Warn.copy(alpha = .14f))
                    if (f.optInt("n_alteracoes") > 0) Pill("${f.optInt("n_alteracoes")} alteração(ões) · ${brl(f.d("valor_delta"))}", Warn, Warn.copy(alpha = .14f))
                }
                if (vm.podeDespacho && (!fat || vm.isAdmin)) Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!fat) OutlinedButton(onClick = { vm.dialog = Dlg.Direcionar(id, f.s("nrodav")) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.SwapHoriz, null, Modifier.size(18.dp)); Text(" Transferir")
                    }
                    OutlinedButton(onClick = { vm.dialog = Dlg.Cancelar(id, f.s("nrodav") ?: "") },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Bad), modifier = Modifier.weight(1f)) { Text("Cancelar") }
                }
            }
        }
    }
}

@Composable
fun Cancelados(vm: AppVM) {
    val l = vm.canc.filter(vm::match)
    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Busca(vm) }
        item { Titulo("Cancelados", "${l.size} pedido(s)") }
        if (l.isEmpty()) item { Vazio("Nenhum pedido cancelado.") }
        items(l, key = { it.s("id") ?: "" }) { c ->
            CardBar(Bad) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        DavTitle(c.s("nrodav"), c.s("loja"), vm.mod[c.s("lista_id") ?: c.s("id") ?: ""])
                        Meta("${c.s("nome_cliente") ?: ""} · ${brl(c.d("valortotal"))} · ${c.s("vendedor") ?: ""}")
                    }
                    Pill(c.s("cancelado_motivo") ?: "Cancelado", Bad, Bad.copy(alpha = .13f))
                }
                vm.devDe(c.s("id"))?.let { x ->
                    if (x.s("status") == "pendente") Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(10.dp)).background(Warn.copy(alpha = .12f))
                            .clickable { vm.dialog = Dlg.Devolucao(x) }.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, null, Modifier.size(18.dp), tint = Warn)
                        Column(Modifier.weight(1f).padding(start = 8.dp)) {
                            Text("Devolver itens ao estoque", fontWeight = FontWeight.Bold, color = Warn, fontSize = 14.sp)
                            Meta("${x.optJSONArray("itens")?.length() ?: 0} item(ns) já separados${areaTxt(x)?.let { " · $it" } ?: ""}", size = 12)
                        }
                        Text("Ver itens", color = Warn, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    } else Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Check, null, Modifier.size(16.dp), tint = Ok)
                        Meta(" Itens devolvidos ao estoque · ${x.s("devolvido_por") ?: ""} ${dt(x.s("devolvido_em"))}", Ok, 12)
                    }
                }
                c.s("cancelado_obs")?.let { Meta("“$it”") }
                Meta("${c.s("cancelado_por_nome") ?: "—"} · ${dt(c.s("cancelado_em"))}", size = 12)
                if (vm.isAdmin) OutlinedButton(onClick = { vm.reabrir(c.s("id") ?: "", c.s("nrodav") ?: "") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Icon(Icons.AutoMirrored.Filled.Undo, null, Modifier.size(18.dp)); Text(" Voltar para o pool")
                }
            }
        }
    }
}

// ---------------- Devolução de cancelados ----------------
fun areaTxt(x: JSONObject): String? = x.s("area")?.takeIf { it.isNotBlank() }?.let { if (it.all(Char::isDigit)) "Área $it" else it }

@Composable
fun DevCard(vm: AppVM, x: JSONObject) {
    val its = x.optJSONArray("itens")?.objs() ?: emptyList()
    CardBar(Warn, onClick = { vm.dialog = Dlg.Devolucao(x) }) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                DavTitle(x.s("nrodav"), x.s("loja"))
                Meta("${x.s("nome_cliente") ?: ""} · cancelado ${dt(x.s("cancelado_em"))} por ${x.s("cancelado_por") ?: "—"}")
            }
            Pill("Devolver", Warn, Warn.copy(alpha = .14f))
        }
        Meta("${its.size} item(ns) · ${qf(its.sumOf { it.d("qtd") ?: 0.0 })} unidade(s)" +
            (areaTxt(x)?.let { " · guardado na $it" } ?: "") + (x.optInt("volumes").takeIf { it > 0 }?.let { " · $it volume(s)" } ?: ""), size = 12)
    }
}

@Composable
fun DevolucaoDlg(vm: AppVM, d: Dlg.Devolucao) {
    val x = d.x
    val id = x.s("id") ?: ""
    val pend = x.s("status") == "pendente"
    var obs by remember(d) { mutableStateOf("") }
    FullDlg({ vm.dialog = null }) {
        Text("Devolução · ${davTxt(x.s("nrodav"))} · L${x.s("loja") ?: ""}", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Meta("${x.s("nome_cliente") ?: ""} · cancelado ${dt(x.s("cancelado_em"))} por ${x.s("cancelado_por") ?: "—"}" + (x.s("cancelado_motivo")?.let { " · $it" } ?: ""))
        x.s("cancelado_obs")?.let { Meta("“$it”") }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Onde está" to (areaTxt(x) ?: "—"), "Volumes" to "${x.optInt("volumes")}", "Separado por" to (x.s("separador") ?: "—")).forEach { (k, v) ->
                Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(Soft).padding(8.dp)) {
                    Text(k.uppercase(), fontSize = 10.sp, color = Mut); Text(v, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
        Text("ITENS PARA DEVOLVER", fontSize = 11.sp, color = Mut, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
        (x.optJSONArray("itens")?.objs() ?: emptyList()).forEach { i ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Foto(vm, i.s("imagem_url"), i.s("descricao") ?: "", "Cód ${i.s("cod") ?: ""}", Modifier.size(52.dp))
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(i.s("descricao") ?: "", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Meta("Cód ${i.s("cod") ?: ""}" + (i.s("ean")?.let { " · EAN $it" } ?: "") + (if (i.b("substituto")) " · substituto" else ""), size = 12)
                    i.s("endereco")?.takeIf { it.isNotBlank() }?.let { Meta("End. $it", Ink, 12) }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(qf(i.d("qtd")), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Meta(i.s("unidade") ?: "", size = 12)
                }
            }
        }
        if (pend) {
            OutlinedTextField(obs, { obs = it }, label = { Text("Observação (opcional)") }, placeholder = { Text("Ex.: 1 pacote avariado") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            Meta("A etiqueta de identificação pode ser impressa pela versão web/Intranet (Separação › Devoluções).", size = 12)
            Acoes("Fechar", { vm.dialog = null }, ok = "Itens devolvidos", okColor = Ok) {
                vm.dialog = Dlg.Confirm("Confirmar devolução?", "Todos os itens listados voltaram para o estoque?", "Sim, devolvidos", false) { vm.devolucaoConcluir(id, obs) }
            }
        } else {
            Meta("Devolvido por ${x.s("devolvido_por") ?: "—"} em ${dt(x.s("devolvido_em"))}" + (x.s("devolucao_obs")?.let { " · $it" } ?: ""), Ok)
            Acoes("Fechar", { vm.dialog = null })
        }
    }
}

// ---------------- Diálogos ----------------
@Composable
fun FullDlg(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(shape = RoundedCornerShape(18.dp), color = Color.White, modifier = Modifier.fillMaxWidth(.94f).heightIn(max = 760.dp)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), content = content)
        }
    }
}

@Composable
fun Acoes(voltar: String = "Voltar", onVoltar: () -> Unit, ok: String? = null, okEnabled: Boolean = true, okColor: Color = Red, onOk: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onVoltar, modifier = Modifier.weight(1f).height(48.dp)) { Text(voltar) }
        if (ok != null) Button(
            onClick = onOk, enabled = okEnabled, colors = ButtonDefaults.buttonColors(containerColor = okColor),
            modifier = Modifier.weight(1f).height(48.dp)
        ) { Text(ok, fontWeight = FontWeight.Bold) }
    }
}

@Composable
fun Dialogs(vm: AppVM, d: Dlg) {
    val fechar = { vm.dialog = null }
    when (d) {
        is Dlg.Confirm -> AlertDialog(
            onDismissRequest = fechar,
            title = { Text(d.title, fontWeight = FontWeight.Bold) },
            text = { Text(d.msg) },
            confirmButton = {
                Button(onClick = { vm.dialog = null; d.action() }, colors = ButtonDefaults.buttonColors(containerColor = if (d.danger) Bad else Red)) { Text(d.ok) }
            },
            dismissButton = { TextButton(onClick = fechar) { Text("Voltar") } }
        )
        is Dlg.Qtd -> QtdDlg(vm, d)
        is Dlg.Sub -> SubDlg(vm, d.st)
        is Dlg.Cancelar -> CancelarDlg(vm, d)
        is Dlg.DavItens -> FullDlg(fechar) {
            Text(d.titulo, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            val its = d.itens
            if (its == null) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp))
            else {
                Meta("${its.size} item(ns) · ${brl(its.sumOf { it.d("subtotal") ?: 0.0 })}")
                its.forEach { r ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(r.s("descricao") ?: "", fontSize = 14.sp)
                            Meta("Cód ${strip(r.s("cod_produto"))}", size = 12)
                        }
                        Text("${qf(r.d("quantidade"))} ${r.s("unidade") ?: ""}\n${brl(r.d("subtotal"))}", textAlign = TextAlign.End, fontSize = 13.sp)
                    }
                }
            }
            Acoes("Fechar", fechar)
        }
        is Dlg.Fin -> FinDlg(vm, d)
        is Dlg.Zoom -> ZoomDlg(vm, d)
        is Dlg.Direcionar -> DirecionarDlg(vm, d)
        is Dlg.Devolucao -> DevolucaoDlg(vm, d)
        Dlg.Config -> ConfigDlg(vm)
    }
}

@Composable
fun QtdDlg(vm: AppVM, d: Dlg.Qtd) {
    val i = d.item
    val sep = d.kind == "sep"
    var t by remember(d) { mutableStateOf(if (sep) qe(i.d("qtd_pedida")) else qe(vm.cnt[i.s("id") ?: ""])) }
    FullDlg({ vm.dialog = null }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Foto(vm, i.s("imagem_url"), i.s("descricao") ?: "", "")
            Column(Modifier.padding(start = 10.dp)) {
                Text(i.s("descricao") ?: "", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Meta("Cód ${i.s("cod_produto") ?: ""}${i.s("ean")?.let { " · EAN ${strip(it)}" } ?: ""}", size = 12)
            }
        }
        if (sep) Text("Pedido: ${qf(i.d("qtd_pedida"))} ${unidTxt(i)}", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
        else Meta("Conferência às cegas: conte as unidades no volume.")
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { t = qe(max(0.0, (num(t) ?: 0.0) - 1)) }, modifier = Modifier.size(56.dp)) { Icon(Icons.Filled.Remove, "Menos") }
            OutlinedTextField(
                t, { t = it }, singleLine = true,
                textStyle = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { num(t)?.let { vm.qtdOk(i, d.kind, it) } }),
                modifier = Modifier.width(130.dp)
            )
            IconButton(onClick = { t = qe((num(t) ?: 0.0) + 1) }, modifier = Modifier.size(56.dp)) { Icon(Icons.Filled.Add, "Mais") }
        }
        Acoes(onVoltar = { vm.dialog = null }, ok = "Confirmar") {
            val q = num(t)
            if (q == null || q < 0) vm.toast("Informe a quantidade.", true) else vm.qtdOk(i, d.kind, q)
        }
    }
}

@Composable
fun SubDlg(vm: AppVM, st: SubState) {
    val ctx = LocalContext.current
    val it0 = st.item
    LaunchedEffect(st.term) {
        delay(350)
        if (st.sel == null && st.term.trim().length >= 2) vm.buscarSub(st, st.term.trim(), false)
    }
    FullDlg({ vm.dialog = null }) {
        Text("Propor substituto", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Meta("O vendedor aprova ou rejeita em Pendências.")
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Foto(vm, it0.s("imagem_url"), it0.s("descricao") ?: "", "")
            Column(Modifier.padding(start = 10.dp)) {
                Text(if (st.parcial) "PARCIAL · SEPARADO ${qf(it0.d("qtd_separada"))} DE ${qf(it0.d("qtd_pedida"))} · FALTAM ${qf(st.falta)}" else "EM FALTA", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (st.parcial) Warn else Bad)
                Text(it0.s("descricao") ?: "", fontWeight = FontWeight.SemiBold)
                Meta("${qf(st.falta)} ${it0.s("unidade") ?: ""} × ${brl(it0.d("valor_unitario"))} = ${brl(st.falta * (it0.d("valor_unitario") ?: 0.0))}", size = 12)
            }
        }
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                st.term, { st.term = it; st.sel = null },
                placeholder = { Text("Bipe o substituto, código ou nome") }, singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.buscarSub(st, st.term.trim(), true) }),
                modifier = Modifier.weight(1f).onPreviewKeyEvent { e ->
                    if (e.key == Key.Enter || e.key == Key.NumPadEnter) { if (e.type == KeyEventType.KeyUp) vm.buscarSub(st, st.term.trim(), true); true } else false
                }
            )
            Button(
                onClick = { lerCodigoCamera(ctx, { vm.onCode(it) }, { vm.toast(it, true) }) },
                contentPadding = PaddingValues(0.dp), shape = RoundedCornerShape(10.dp), modifier = Modifier.padding(start = 8.dp).size(56.dp)
            ) { Icon(Icons.Filled.PhotoCamera, "Ler substituto com a câmera") }
        }
        if (st.buscando) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 6.dp))
        val sel = st.sel
        if (sel == null) {
            st.res.forEach { p ->
                Row(
                    Modifier.fillMaxWidth().clickable { st.sel = p; st.res = emptyList() }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Foto(vm, p.s("imagem_url"), p.s("descricao") ?: "", "Cód ${p.s("cod_produto")}", Modifier.size(52.dp))
                    Column(Modifier.padding(start = 10.dp).weight(1f)) {
                        Text(p.s("descricao") ?: "", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Meta("Cód ${p.s("cod_produto")} · ${p.s("unidade") ?: ""} · ${p.d("preco")?.let { brl(it) } ?: "sem preço"} · estoque ${qf(p.d("estoque"))}", size = 12)
                    }
                }
            }
            if (st.res.isEmpty() && st.term.trim().length >= 2 && !st.buscando) Meta("Nada encontrado para “${st.term}”.")
        } else {
            CmpBox(
                vm,
                Cmp(it0.s("descricao"), it0.s("cod_produto"), it0.s("imagem_url"), it0.d("qtd_pedida"), it0.s("unidade"), it0.d("valor_unitario")),
                Cmp(sel.s("descricao"), sel.s("cod_produto"), sel.s("imagem_url"), num(st.qtd), sel.s("unidade"), sel.d("preco"), sel.d("estoque"))
            )
            OutlinedTextField(
                st.qtd, { st.qtd = it }, label = { Text("Quantidade do substituto (${sel.s("unidade") ?: ""})") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
            OutlinedTextField(st.obs, { st.obs = it }, label = { Text("Observação") }, placeholder = { Text("Ex.: mesma linha, cor diferente") }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
            TextButton(onClick = { st.sel = null; st.term = "" }) { Text("Escolher outro") }
        }
        Acoes(onVoltar = { vm.dialog = null }, ok = "Enviar para aprovação", okEnabled = sel != null) { vm.proporSub(st) }
    }
}

@Composable
fun CancelarDlg(vm: AppVM, d: Dlg.Cancelar) {
    var mot by remember(d) { mutableStateOf("") }
    var obs by remember(d) { mutableStateOf("") }
    FullDlg({ vm.dialog = null }) {
        Text("Cancelar DAV ${d.dav}", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Meta("O pedido sai do fluxo e vai para Cancelados.")
        listOf("Falta de Produto", "Desistência do Cliente", "Outros").forEach { m ->
            Row(Modifier.fillMaxWidth().clickable { mot = m }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = mot == m, onClick = { mot = m }); Text(m)
            }
        }
        OutlinedTextField(obs, { obs = it }, label = { Text("Observação") }, modifier = Modifier.fillMaxWidth())
        Acoes(onVoltar = { vm.dialog = null }, ok = "Cancelar pedido", okEnabled = mot.isNotEmpty(), okColor = Bad) { vm.cancelar(d.id, mot, obs) }
    }
}

@Composable
fun FinDlg(vm: AppVM, d: Dlg.Fin) {
    val f = d.f
    val id = f.s("id") ?: ""
    val fat = vm.fat[id]
    val nAtual = vm.vols[id] ?: 0
    var n by remember(d.exp) { mutableIntStateOf(max(1, d.exp?.optJSONArray("volumes")?.length() ?: nAtual)) }
    var tipo by remember(d) { mutableStateOf(d.exp?.optJSONArray("volumes")?.optJSONObject(0)?.s("tipo") ?: "Caixa") }
    var local by remember(d) { mutableStateOf(d.exp?.s("local")) }
    var nfTxt by remember(d) { mutableStateOf(d.exp?.s("nf") ?: "") }
    FullDlg({ vm.dialog = null }) {
        DavTitle(f.s("nrodav"), f.s("loja"), vm.mod[f.s("lista_id") ?: f.s("id") ?: ""])
        Meta("${f.s("nome_cliente") ?: ""} · ${brl(f.d("valortotal"))} · ${if (fat != null) "faturado ${dt(fat)}" else "a faturar"}")
        if (d.alt == null) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp))
        else {
            Meta("ALTERAÇÕES PARA O FATURAMENTO", size = 11)
            if (d.alt.isEmpty()) Meta("Sem alterações: pedido atendido como vendido.")
            d.alt.forEach { a ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Column(Modifier.weight(1f)) {
                        Pill(a.s("tipo") ?: "", if (a.s("tipo") == "substituicao") Blue else Warn, Soft)
                        Text("${a.s("original_desc") ?: ""} (${qf(a.d("original_qtd"))})", fontSize = 13.sp)
                        a.s("sub_desc")?.let { Meta("→ $it (${qf(a.d("sub_qtd"))})", size = 12) } ?: Meta("separado ${qf(a.d("qtd_separada"))}", size = 12)
                    }
                    Text(brl(a.d("delta_valor")), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Meta("ITENS", size = 11)
            Row(Modifier.fillMaxWidth()) {
                Text("Produto", Modifier.weight(1f), fontSize = 12.sp, color = Mut)
                listOf("Ped.", "Sep.", "Conf.").forEach { Text(it, Modifier.width(44.dp), fontSize = 12.sp, color = Mut, textAlign = TextAlign.End) }
            }
            d.its?.forEach { i ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Text(i.s("descricao") ?: "", Modifier.weight(1f), fontSize = 13.sp)
                    listOf(i.d("qtd_pedida"), i.d("qtd_separada"), i.d("qtd_conferida")).forEach { Text(qf(it), Modifier.width(44.dp), fontSize = 13.sp, textAlign = TextAlign.End) }
                }
            }
            Meta("VOLUMES E ETIQUETA", size = 11)
            Meta(d.exp?.s("nf")?.let { "NF $it · ${if (d.exp?.s("nf_origem") == "manual") "informada manualmente" else d.exp?.s("nf_tipo") ?: ""}" } ?: "Aguardando nota fiscal (o ERP sincroniza a cada 2 horas).", if (d.exp?.s("nf") != null) Ink else Bad)
            if (d.exp != null && d.exp.s("nf_origem") != "erp") {
                var nfTxt by remember(d.exp) { mutableStateOf(if (d.exp.s("nf_origem") == "manual") d.exp.s("nf") ?: "" else "") }
                var nfTipo by remember(d.exp) { mutableStateOf(if (d.exp.s("nf_tipo") == "Cupom") "Cupom" else "NotaFiscal") }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                    OutlinedTextField(nfTxt, { nfTxt = it }, label = { Text("Informar NF") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    Button(onClick = { vm.nfManual(f, nfTxt, nfTipo) }, modifier = Modifier.padding(start = 8.dp)) { Text("Salvar") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = nfTipo == "NotaFiscal", onClick = { nfTipo = "NotaFiscal" }, label = { Text("Nota fiscal") })
                    FilterChip(selected = nfTipo == "Cupom", onClick = { nfTipo = "Cupom" }, label = { Text("Cupom") })
                    if (d.exp.s("nf_origem") == "manual") TextButton(onClick = { vm.nfManual(f, null, nfTipo) }) { Text("Remover", color = Bad) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                IconButton(onClick = { if (n > 1) n-- }) { Icon(Icons.Filled.Remove, "Menos") }
                Text("$n", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(40.dp), textAlign = TextAlign.Center)
                IconButton(onClick = { if (n < 200) n++ }) { Icon(Icons.Filled.Add, "Mais") }
                Text("volume(s)", color = Mut)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Caixa", "Fardo", "Saco", "Pacote", "Outro").forEach { t ->
                    FilterChip(selected = tipo == t, onClick = { tipo = t }, label = { Text(t) }, colors = FilterChipDefaults.filterChipColors())
                }
            }
            Meta("LOCAL DE ARMAZENAMENTO (ÁREA DE SEPARAÇÃO)", size = 11)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LOCAIS.forEach { l -> FilterChip(selected = local == l, onClick = { local = l }, label = { Text(localNome(l)) }) }
            }
            if (local == null) Meta("Escolha onde o pedido ficou guardado.", Bad, 12)
            Button(onClick = { vm.salvarVolumes(f, n, tipo, local) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text(if (nAtual > 0) "Atualizar volumes ($nAtual salvos)" else "Salvar volumes", fontWeight = FontWeight.Bold)
            }
            Meta("Etiqueta: imprima pelo app web no computador da Elgin (Finalizados → Volumes e etiqueta).", size = 12)
        }
        if (fat == null && !(f.s("nrodav") ?: "").startsWith("R")) {
            Meta("FATURAMENTO", size = 11)
            OutlinedTextField(nfTxt, { nfTxt = it.filter(Char::isDigit) }, label = { Text("Nota fiscal *") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
            Meta(if (d.exp?.s("nf").isNullOrBlank()) "O ERP ainda não enviou a NF — informe o número da nota emitida." else "NF veio do ERP.", size = 12)
        }
        Acoes("Fechar", { vm.dialog = null }, if (fat == null) "Marcar faturado" else null, okColor = Ok) { vm.faturar(id, nfTxt) }
    }
}

@Composable
fun ZoomDlg(vm: AppVM, d: Dlg.Zoom) {
    val fechar = { vm.dialog = d.voltar }
    var scale by remember { mutableFloatStateOf(1f) }
    var off by remember { mutableStateOf(Offset.Zero) }
    Dialog(onDismissRequest = fechar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color(0xF20B0B15)).padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Toque para aproximar · use a pinça", color = Color(0xFFC9C9DD), fontSize = 13.sp, modifier = Modifier.weight(1f))
                Button(onClick = fechar, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)) { Text("Fechar") }
            }
            Box(
                Modifier.weight(1f).fillMaxWidth().padding(vertical = 10.dp).clip(RoundedCornerShape(16.dp)).background(Color.White)
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { if (scale > 1f) { scale = 1f; off = Offset.Zero } else scale = 2.5f })
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            off = if (scale <= 1f) Offset.Zero else off + pan
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = d.url, contentDescription = d.title, contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = scale, scaleY = scale, translationX = off.x, translationY = off.y)
                )
            }
            Text(d.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            if (d.sub.isNotBlank()) Text(d.sub, color = Color(0xFFC9C9DD), fontSize = 14.sp)
        }
    }
}

@Composable
fun ConfigDlg(vm: AppVM) {
    FullDlg({ vm.dialog = null }) {
        Text(vm.prof?.s("nome_exibicao") ?: Sb.email ?: "", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Meta("${Sb.email ?: ""} · ${vm.role}")
        Meta("MÉTODO DE LEITURA (ESTE APARELHO)", size = 11)
        listOf(
            Triple("unit", "Bipe 1 a 1", "Cada leitura do EAN conta 1 unidade; o item fecha sozinho ao atingir a quantidade."),
            Triple("qty", "Bipe + quantidade", "Ao bipar, abre a tela de quantidade (como no app do iFood).")
        ).forEach { (k, t, s) ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { vm.modo = k; vm.cnt.clear(); vm.savePrefs() }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = vm.modo == k, onClick = { vm.modo = k; vm.cnt.clear(); vm.savePrefs() })
                Column { Text(t, fontWeight = FontWeight.Bold); Meta(s, size = 12) }
            }
        }
        Meta("CONFERÊNCIA (VALE PARA TODOS)", size = 11)
        val permite = vm.cfg.optBoolean("conf_permite_mesmo_separador", true)
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Quem separou pode conferir", fontWeight = FontWeight.Bold)
                Meta(if (permite) "Ligado: o mesmo usuário separa e confere." else "Desligado: a conferência precisa ser feita por outra pessoa.", size = 12)
                if (!vm.isAdmin) Meta("Somente o administrador altera.", size = 12)
            }
            Switch(checked = permite, onCheckedChange = { vm.setSod(it) }, enabled = vm.isAdmin)
        }
        Acoes("Fechar", { vm.dialog = null }, "Sair", okColor = Bad) { vm.logout() }
    }
}


@Composable
fun DirecionarDlg(vm: AppVM, d: Dlg.Direcionar) {
    var busca by remember(d) { mutableStateOf("") }
    var sel by remember(d) { mutableStateOf<JSONObject?>(null) }
    FullDlg({ vm.dialog = null }) {
        Text(if (d.listaId == null) "Passar meus pedidos" else "Direcionar DAV ${d.dav}", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        var marc by remember(d) { mutableStateOf(d.ped.mapNotNull { it.s("id") }.toSet()) }
        Meta(if (d.listaId == null) "Marque os pedidos que vão passar para outra pessoa (despacho, separação, conferência e pendências)."
             else "O pedido e as pendências dele passam a ser de responsabilidade da pessoa escolhida.")
        if (d.listaId == null) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${marc.size} de ${d.ped.size} selecionado(s)", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = { marc = if (marc.size == d.ped.size) emptySet() else d.ped.mapNotNull { it.s("id") }.toSet() }) { Text("Marcar / desmarcar todos") }
            }
            d.ped.forEach { p ->
                val pid = p.s("id") ?: ""
                val on = pid in marc
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(10.dp))
                        .background(if (on) Red.copy(alpha = .08f) else Soft)
                        .clickable { marc = if (on) marc - pid else marc + pid }.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = on, onCheckedChange = { marc = if (on) marc - pid else marc + pid })
                    Column(Modifier.weight(1f)) {
                        Text("${davTxt(p.s("nrodav"))} · L${p.s("loja")} · ${statusNome(p.s("status"))}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Meta("${p.s("nome_cliente") ?: ""} · ${brl(p.d("valortotal"))}" + if (p.optInt("pendencias") > 0) " · ${p.optInt("pendencias")} pendência(s)" else "", size = 12)
                    }
                }
            }
        }
        OutlinedTextField(busca, { busca = it }, label = { Text("Para quem?") }, singleLine = true, leadingIcon = { Icon(Icons.Filled.Search, null) },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        vm.users.filter { it.s("id") != vm.me && (busca.isBlank() || (it.s("nome") ?: "").lowercase().contains(busca.trim().lowercase())) }.forEach { u ->
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(10.dp))
                    .background(if (sel?.s("id") == u.s("id")) Red.copy(alpha = .08f) else Color.White)
                    .clickable { sel = u }.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = sel?.s("id") == u.s("id"), onClick = { sel = u })
                Text(u.s("nome") ?: "", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Meta(u.s("role") ?: "", size = 12)
            }
        }
        if (vm.users.isEmpty()) Meta("Carregando usuários…")
        Acoes(onVoltar = { vm.dialog = null }, ok = "Direcionar", okEnabled = sel != null && (d.listaId != null || marc.isNotEmpty())) { sel?.let { vm.direcionar(d, it, marc) } }
    }
}
