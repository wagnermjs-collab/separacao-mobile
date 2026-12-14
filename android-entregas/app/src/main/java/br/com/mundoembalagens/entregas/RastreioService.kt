package br.com.mundoembalagens.entregas

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

/**
 * Rastreio da rota em primeiro plano (notificação fixa).
 * Grava posições só com a carga em rota e dentro do expediente; o servidor confere de novo
 * e responde "rastrear=false" quando a rota acaba ou o expediente termina — aí o serviço para sozinho.
 */
class RastreioService : Service() {
    companion object {
        private const val CANAL = "rastreio"
        private const val NOTIF = 71
        private const val PREF = "rastreio"
        @Volatile var cargaAtiva: String? = null
            private set
        /** Muda quando o servidor finaliza a carga ao detectar a chegada no CD. */
        val chegadaCd = MutableStateFlow(0L)

        fun iniciar(ctx: Context, cargaId: String, codigo: String, expediente: JSONObject?) {
            ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
                .putString("carga", cargaId).putString("codigo", codigo)
                .putString("exp", expediente?.toString()).apply()
            ContextCompat.startForegroundService(ctx, Intent(ctx, RastreioService::class.java))
        }

        fun parar(ctx: Context) {
            ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove("carga").remove("codigo").apply()
            ctx.stopService(Intent(ctx, RastreioService::class.java))
        }

        fun cargaSalva(ctx: Context): String? = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("carga", null)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()
    private lateinit var fused: FusedLocationProviderClient
    private var flushJob: Job? = null
    private var carga: String? = null
    private var expediente: JSONObject? = null
    private val prefs by lazy { getSharedPreferences(PREF, Context.MODE_PRIVATE) }

    private val callback = object : LocationCallback() {
        override fun onLocationResult(r: LocationResult) {
            if (!noExpediente(expediente)) { pararTudo(); return }
            val bat = (getSystemService(BATTERY_SERVICE) as BatteryManager).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            scope.launch {
                lock.withLock {
                    val buf = JSONArray(prefs.getString("buf", "[]"))
                    r.locations.forEach { l ->
                        buf.put(JSONObject()
                            .put("lat", l.latitude).put("lng", l.longitude)
                            .put("precisao", if (l.hasAccuracy()) l.accuracy.toDouble() else JSONObject.NULL)
                            .put("vel", if (l.hasSpeed()) l.speed * 3.6 else JSONObject.NULL)
                            .put("bat", bat)
                            .put("ts", Instant.ofEpochMilli(l.time).toString()))
                    }
                    // Limite de segurança do buffer offline (~4 h de pontos)
                    val fim = JSONArray(); val ini = maxOf(0, buf.length() - 500)
                    for (i in ini until buf.length()) fim.put(buf.get(i))
                    prefs.edit().putString("buf", fim.toString()).apply()
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Sb.init(applicationContext)
        fused = LocationServices.getFusedLocationProviderClient(this)
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CANAL, "Rastreio da rota", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Aparece enquanto a localização da rota está sendo registrada."
        })
    }

    private fun notificacao(codigo: String?): Notification {
        val abrir = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return NotificationCompat.Builder(this, CANAL)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("Rota ${codigo ?: ""} em andamento")
            .setContentText("Localização registrada só durante a rota e o expediente.")
            .setOngoing(true)
            .setContentIntent(abrir)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    @SuppressLint("MissingPermission")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        carga = prefs.getString("carga", null)
        expediente = prefs.getString("exp", null)?.let { runCatching { JSONObject(it) }.getOrNull() }
        val n = notificacao(prefs.getString("codigo", null))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) startForeground(NOTIF, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        else startForeground(NOTIF, n)
        if (carga == null || !temPermissao()) { pararTudo(); return START_NOT_STICKY }
        cargaAtiva = carga
        val seg = (expediente?.optInt("intervalo_seg", 30) ?: 30).coerceIn(10, 300).toLong()
        val req = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, seg * 1000)
            .setMinUpdateIntervalMillis(seg * 1000 / 2)
            .setMinUpdateDistanceMeters(15f)
            .build()
        fused.removeLocationUpdates(callback)
        fused.requestLocationUpdates(req, callback, Looper.getMainLooper())
        flushJob?.cancel()
        flushJob = scope.launch {
            while (isActive) { delay(60_000); enviar() }
        }
        return START_STICKY
    }

    private fun temPermissao() = ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) ==
        android.content.pm.PackageManager.PERMISSION_GRANTED

    /** Envia o buffer ao servidor; para o serviço se a rota acabou ou saiu do expediente. */
    private suspend fun enviar() {
        val c = carga ?: return
        val lote = lock.withLock { JSONArray(prefs.getString("buf", "[]")) }
        try {
            val r = Sb.rpc("fn_mot_posicoes", JSONObject().put("p_carga", c).put("p_pontos", lote)).okObj()
            if (r.optBoolean("ok")) lock.withLock {
                val atual = JSONArray(prefs.getString("buf", "[]"))
                val resto = JSONArray(); for (i in lote.length() until atual.length()) resto.put(atual.get(i))
                prefs.edit().putString("buf", resto.toString()).apply()
            }
            if (r.optBoolean("finalizada")) chegadaCd.value = System.currentTimeMillis()
            if (!r.optBoolean("rastrear", true)) pararTudo()
        } catch (e: ApiError) {
            if (e.sessao) pararTudo()
        } catch (_: Exception) { /* sem internet: mantém no buffer e tenta de novo */ }
    }

    private fun pararTudo() {
        runCatching { fused.removeLocationUpdates(callback) }
        cargaAtiva = null
        prefs.edit().remove("carga").remove("codigo").apply()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        runCatching { fused.removeLocationUpdates(callback) }
        // último envio do que ficou no buffer
        val c = carga
        if (c != null) CoroutineScope(Dispatchers.IO).launch { runCatching { enviar() } }
        cargaAtiva = null
        scope.cancel()
        super.onDestroy()
    }
}
