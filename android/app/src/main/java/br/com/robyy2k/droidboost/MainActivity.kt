package br.com.robyy2k.droidboost

import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.content.Context
import android.content.IntentFilter
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.Typeface
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.Bundle
import android.os.IBinder
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import rikka.shizuku.Shizuku
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * DroidBoost (APK): otimizador Android 1-clique no próprio aparelho, via Shizuku.
 * Espelha as funções da versão web (WebADB), reaproveitando a mesma base de dados.
 */
class MainActivity : Activity() {

    private fun tr(pt: String, en: String): String = Lang.t(pt, en)

    enum class Profile(val id: String) {
        BALANCED("balanced"), GAMING("gaming"), BATTERY("battery"),
        SAFE("safe"), TURBO("turbo")
    }

    private fun profileLabel(profile: Profile): String = when (profile) {
        Profile.BALANCED -> tr("Equilibrado", "Balanced")
        Profile.GAMING -> tr("Jogar", "Gaming")
        Profile.BATTERY -> tr("Bateria", "Battery")
        Profile.SAFE -> tr("Seguro", "Safe")
        Profile.TURBO -> "Turbo"
    }

    private fun profileDesc(profile: Profile): String = when (profile) {
        Profile.BALANCED -> tr(
            "= Seguro: telemetria, anúncios da fabricante e parceiros + fluidez. Ideal para o dia a dia.",
            "= Safe: telemetry, manufacturer ads and partners + smoothness. Ideal for everyday use.")
        Profile.GAMING -> tr(
            "Debloat Turbo + animações 0.5x + compilação AOT ligada. Não restringe jogos nem mídia em 2º plano. Exige ciência dos riscos.",
            "Turbo debloat + 0.5x animations + AOT compilation on. Never restricts games or media in background. Requires risk acknowledgement.")
        Profile.BATTERY -> tr(
            "Debloat Seguro + restringe mais candidatos em 2º plano + animações 0.5x.",
            "Safe debloat + restricts more background candidates + 0.5x animations.")
        Profile.SAFE -> tr(
            "Mesmo plano do Equilibrado (nome clássico do DroidBoost).",
            "Same plan as Balanced (classic DroidBoost name).")
        Profile.TURBO -> tr(
            "Tudo do Seguro + GOS/Game Hub, AR Emoji, extras pesados e câmera em speed. Exige ciência dos riscos.",
            "Everything in Safe + GOS/Game Hub, AR Emoji, heavy extras and camera in speed mode. Requires risk acknowledgement.")
    }

    private data class Plan(
        val remove: List<DebloatData.Entry>,
        val restrict: List<Pair<String, String>>
    )

    private data class LargeFileItem(val path: String, val sizeMB: Double, val isDir: Boolean)

    private data class BatteryItem(
        val pkg: String, val name: String, val mAh: Double,
        val percent: Double, val isProtected: Boolean
    )


    private val brand = DebloatData.detectBrand(Build.MANUFACTURER ?: "", Build.BRAND ?: "")
    private val busy = AtomicBoolean(false)

    private lateinit var statusView: TextView
    private lateinit var guideView: TextView
    private lateinit var logView: TextView
    private lateinit var logScroll: ScrollView
    private lateinit var aotCheck: CheckBox
    private lateinit var deviceView: TextView
    private lateinit var storageSummaryView: TextView
    private lateinit var storageListView: LinearLayout
    private lateinit var historyView: TextView
    private lateinit var largeSummaryView: TextView
    private lateinit var largeListView: LinearLayout
    private lateinit var batterySummaryView: TextView
    private lateinit var batteryListView: LinearLayout
    private lateinit var scheduleInfoView: TextView
    @Volatile private var largeFiles: List<LargeFileItem> = emptyList()
    private val largeChecks = mutableMapOf<String, CheckBox>()
    @Volatile private var batteryItems: List<BatteryItem> = emptyList()
    private val batteryChecks = mutableMapOf<String, CheckBox>()
    private val actionButtons = mutableListOf<Button>()
    private val dataLoading = AtomicBoolean(false)

    private data class StorageItem(
        val pkg: String,
        val label: String,
        val totalMB: Double,
        val appMB: Double,
        val dataMB: Double,
        val isDisabled: Boolean,
        val isProtected: Boolean
    )

    @Volatile
    private var storageItems: List<StorageItem> = emptyList()
    private val storageChecks = mutableMapOf<String, CheckBox>()

    @Volatile
    private var shellService: IShellService? = null
    private var bindLatch: CountDownLatch? = null

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            shellService = IShellService.Stub.asInterface(binder)
            bindLatch?.countDown()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            shellService = null
        }
    }

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        runOnUiThread {
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                log(tr("Permissão do Shizuku concedida ✔", "Shizuku permission granted ✔"))
            } else {
                log(tr("Permissão do Shizuku negada. Sem ela o DroidBoost não consegue otimizar.", "Shizuku permission denied. Without it DroidBoost cannot optimize."))
            }
            refreshStatus()
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        runOnUiThread { refreshStatus() }
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        shellService = null
        runOnUiThread { refreshStatus() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        buildUi()
        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
        if (::deviceView.isInitialized) refreshDeviceData()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        super.onDestroy()
    }

    // ------------------------------------------------------------------ UI

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

    private fun rounded(color: String, radius: Int, stroke: String? = null): GradientDrawable =
        GradientDrawable().apply {
            setColor(Color.parseColor(color))
            cornerRadius = dp(radius).toFloat()
            if (stroke != null) setStroke(dp(1), Color.parseColor(stroke))
        }

    private fun gradientBg(c1: String, c2: String, radius: Int): GradientDrawable =
        GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor(c1), Color.parseColor(c2))
        ).apply { cornerRadius = dp(radius).toFloat() }

    private fun buildUi() {
        val bg = "#07090D"
        val cardColor = "#12161F"
        val border = "#232B3A"
        val textMain = "#F4F7FA"
        val muted = "#93A1B5"

        fun text(txt: String, size: Float, color: String, bold: Boolean = false): TextView =
            TextView(this).apply {
                text = txt
                textSize = size
                setTextColor(Color.parseColor(color))
                if (bold) setTypeface(typeface, Typeface.BOLD)
                setPadding(0, dp(3), 0, dp(3))
                setLineSpacing(0f, 1.12f)
            }

        fun button(label: String, primary: Boolean = false, onClick: () -> Unit): Button =
            Button(this).apply {
                text = label
                isAllCaps = false
                textSize = 15f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.parseColor(if (primary) "#04120A" else textMain))
                background = if (primary) gradientBg("#22C55E", "#22D3EE", 16)
                             else rounded("#171C28", 16, border)
                setPadding(dp(18), dp(13), dp(18), dp(13))
                stateListAnimator = null
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(10) }
                setOnClickListener { onClick() }
                actionButtons.add(this)
            }

        fun card(): LinearLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(cardColor, 22, border)
            setPadding(dp(18), dp(16), dp(18), dp(16))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(14) }
        }

        fun sectionTitle(txt: String): TextView = text(txt, 17f, textMain, bold = true)
        fun sectionSub(txt: String): TextView = text(txt, 13.5f, muted)

        fun page(): LinearLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(6), dp(18), dp(24))
        }

        // ---------------- Início ----------------
        val home = page()

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = gradientBg("#0E3B2E", "#0B2A3A", 26)
            setPadding(dp(22), dp(22), dp(22), dp(22))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        }
        hero.addView(text("⚡ DroidBoost", 30f, "#FFFFFF", bold = true))
        hero.addView(text(
            tr("Seu Android leve de novo. 1 toque, sem PC e sem root.",
                "Your Android, light again. 1 tap, no PC and no root."),
            14.5f, "#C7E8D8"))
        statusView = text("", 14.5f, "#FFFFFF", bold = true).apply {
            setPadding(0, dp(12), 0, 0)
        }
        hero.addView(statusView)
        hero.addView(button(tr("Otimizar agora — Equilibrado", "Optimize now — Balanced"), primary = true) {
            openPreview(Profile.BALANCED)
        })
        home.addView(hero)

        val deviceCard = card()
        deviceCard.addView(sectionTitle(tr("📱 Dados do celular", "📱 Device data")))
        deviceView = TextView(this).apply {
            textSize = 13.5f
            setTextColor(Color.parseColor("#D7DEE8"))
            setLineSpacing(0f, 1.25f)
            setPadding(0, dp(6), 0, dp(2))
        }
        deviceCard.addView(deviceView)
        deviceCard.addView(button(tr("🔄 Atualizar dados", "🔄 Refresh data")) { refreshDeviceData() })
        home.addView(deviceCard)

        val shizukuCard = card()
        shizukuCard.addView(sectionTitle("Shizuku"))
        guideView = text(guideText(), 13.5f, "#FBBF24")
        shizukuCard.addView(guideView)
        shizukuCard.addView(button(tr("Abrir o app Shizuku", "Open the Shizuku app")) { openShizuku() })
        shizukuCard.addView(button(tr("Baixar o Shizuku (Play Store)", "Download Shizuku (Play Store)")) {
            openUrl("https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api")
        })
        shizukuCard.addView(button(tr("Pedir permissão ao Shizuku", "Request Shizuku permission"), primary = true) {
            requestShizukuPermission()
        })
        home.addView(shizukuCard)

        // ---------------- Otimizar ----------------
        val optimize = page()
        val profilesCard = card()
        profilesCard.addView(sectionTitle(tr("🎛 Perfis de otimização", "🎛 Optimization profiles")))
        profilesCard.addView(sectionSub(
            tr("Toque num perfil para ver a prévia item a item. Nada muda até você confirmar.",
                "Tap a profile to see the item-by-item preview. Nothing changes until you confirm.")))
        for (profile in Profile.values()) {
            val icon = when (profile) {
                Profile.BALANCED -> "⚖"
                Profile.GAMING -> "🎮"
                Profile.BATTERY -> "🔋"
                Profile.SAFE -> "🚀"
                Profile.TURBO -> "🔥"
            }
            val rowCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = rounded("#171C28", 18, border)
                setPadding(dp(16), dp(12), dp(16), dp(14))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(12) }
            }
            rowCard.addView(text("$icon  ${profileLabel(profile)}", 16f, textMain, bold = true))
            rowCard.addView(text(profileDesc(profile), 13f, muted))
            rowCard.addView(button(
                tr("Ver prévia", "See preview"),
                primary = profile == Profile.BALANCED
            ) { openPreview(profile) })
            profilesCard.addView(rowCard)
        }
        optimize.addView(profilesCard)

        val extrasCard = card()
        extrasCard.addView(sectionTitle(tr("Extras", "Extras")))
        aotCheck = CheckBox(this).apply {
            text = tr("Compilar apps principais (AOT) — demora alguns minutos",
                "Compile core apps (AOT) — takes a few minutes")
            textSize = 14.5f
            setTextColor(Color.parseColor("#D7DEE8"))
            setPadding(0, dp(10), 0, dp(4))
        }
        extrasCard.addView(aotCheck)
        extrasCard.addView(button(tr("↩ Restaurar tudo", "↩ Restore everything")) { restoreAll() })
        optimize.addView(extrasCard)

        val scheduleCard = card()
        scheduleCard.addView(sectionTitle(tr("🗓 Limpeza semanal de cache", "🗓 Weekly cache cleanup")))
        val scheduleCheck = CheckBox(this).apply {
            text = tr("Limpar cache toda semana (domingo, ~10h)",
                "Clear cache every week (Sunday, ~10am)")
            textSize = 14.5f
            setTextColor(Color.parseColor("#D7DEE8"))
            setPadding(0, dp(10), 0, dp(4))
            isChecked = CacheSchedule.isEnabled(this@MainActivity)
            setOnCheckedChangeListener { _, checked -> onScheduleToggled(checked) }
        }
        scheduleCard.addView(scheduleCheck)
        scheduleInfoView = text("", 13f, muted)
        scheduleCard.addView(scheduleInfoView)
        refreshScheduleInfo()
        optimize.addView(scheduleCard)

        // ---------------- Limpeza ----------------
        val cleanup = page()

        val storageCard = card()
        storageCard.addView(sectionTitle(tr("🧹 Limpeza de espaço (apps)", "🧹 Storage cleanup (apps)")))
        storageCard.addView(sectionSub(
            tr("Maiores apps e jogos (acima de 50 MB) para desinstalar e liberar espaço. " +
                "Apps vitais e protegidos nunca são removidos.",
                "Biggest apps and games (over 50 MB) to uninstall and free space. " +
                "Vital/protected apps are never removed.")))
        storageCard.addView(button(tr("🔍 Analisar armazenamento", "🔍 Analyze storage"), primary = true) { analyzeStorage() })
        storageSummaryView = text("", 13.5f, "#D7DEE8")
        storageCard.addView(storageSummaryView)
        storageListView = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        storageCard.addView(storageListView)
        storageCard.addView(button(tr("🗑 Desinstalar selecionados", "🗑 Uninstall selected")) { confirmUninstallSelected() })
        cleanup.addView(storageCard)

        val largeCard = card()
        largeCard.addView(sectionTitle(tr("📁 Arquivos grandes", "📁 Large files")))
        largeCard.addView(sectionSub(
            tr("Maiores arquivos (≥20 MB) e pastas (≥100 MB) em Download, DCIM, Pictures, Movies, " +
                "Documents e mídia do WhatsApp. Apaga só o que você selecionar e confirmar.",
                "Biggest files (≥20 MB) and folders (≥100 MB) in Download, DCIM, Pictures, Movies, " +
                "Documents and WhatsApp media. Deletes only what you select and confirm.")))
        largeCard.addView(button(tr("🔍 Escanear arquivos grandes", "🔍 Scan large files"), primary = true) { scanLargeFiles() })
        largeSummaryView = text("", 13.5f, "#D7DEE8")
        largeCard.addView(largeSummaryView)
        largeListView = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        largeCard.addView(largeListView)
        largeCard.addView(button(tr("🗑 Apagar arquivos selecionados", "🗑 Delete selected files")) { confirmDeleteLargeFiles() })
        cleanup.addView(largeCard)

        val batteryCard = card()
        batteryCard.addView(sectionTitle(tr("🔋 Bateria por app", "🔋 Battery by app")))
        batteryCard.addView(sectionSub(
            tr("Ranking estimado do sistema (desde a última carga), não uma medição exata. " +
                "Protegidos/vitais nunca são restringidos.",
                "System estimate ranking (since last charge), not an exact measurement. " +
                "Protected/vital apps are never restricted.")))
        batteryCard.addView(button(tr("🔍 Analisar bateria", "🔍 Analyze battery"), primary = true) { analyzeBattery() })
        batterySummaryView = text("", 13.5f, "#D7DEE8")
        batteryCard.addView(batterySummaryView)
        batteryListView = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        batteryCard.addView(batteryListView)
        batteryCard.addView(button(tr("🔋 Restringir selecionados em 2º plano", "🔋 Restrict selected in background")) { confirmRestrictBattery() })
        cleanup.addView(batteryCard)

        // ---------------- Registro ----------------
        val register = page()
        val historyCard = card()
        historyCard.addView(sectionTitle(tr("🕘 Histórico de otimizações", "🕘 Optimization history")))
        historyView = TextView(this).apply {
            textSize = 13.5f
            setTextColor(Color.parseColor("#D7DEE8"))
            setLineSpacing(0f, 1.25f)
            setPadding(0, dp(6), 0, dp(2))
        }
        historyCard.addView(historyView)
        historyCard.addView(button(tr("🧹 Limpar histórico", "🧹 Clear history")) {
            HistoryStore.clear(this)
            refreshHistory()
            log(tr("Histórico limpo.", "History cleared."))
        })
        refreshHistory()
        register.addView(historyCard)

        val logCard = card()
        logCard.addView(sectionTitle(tr("Registro", "Log")))
        logView = TextView(this).apply {
            textSize = 12.5f
            setTextColor(Color.parseColor("#A7F3D0"))
            typeface = Typeface.MONOSPACE
            setPadding(dp(6), dp(6), dp(6), dp(6))
        }
        logScroll = ScrollView(this).apply {
            background = rounded("#0D1119", 16, border)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(360)
            ).apply { topMargin = dp(10) }
            addView(logView)
        }
        logCard.addView(logScroll)
        register.addView(logCard)

        // ---------------- Navegação inferior ----------------
        val pages = listOf(home, optimize, cleanup, register)
        val labels = listOf(
            "⌂\n" + tr("Início", "Home"),
            "⚡\n" + tr("Otimizar", "Optimize"),
            "🧹\n" + tr("Limpeza", "Cleanup"),
            "🕘\n" + tr("Registro", "Log")
        )
        val scrolls = pages.map { p ->
            ScrollView(this).apply {
                setBackgroundColor(Color.parseColor(bg))
                visibility = View.GONE
                addView(p)
            }
        }
        val content = FrameLayout(this)
        for (s in scrolls) {
            content.addView(s, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT))
        }

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = rounded("#0D1119", 0, border)
            setPadding(dp(10), dp(8), dp(10), dp(10))
        }
        val navButtons = mutableListOf<Button>()
        fun selectTab(index: Int) {
            for (i in scrolls.indices) {
                scrolls[i].visibility = if (i == index) View.VISIBLE else View.GONE
                navButtons[i].background = if (i == index) gradientBg("#22C55E", "#22D3EE", 16)
                                           else rounded("#0D1119", 16)
                navButtons[i].setTextColor(Color.parseColor(if (i == index) "#04120A" else muted))
            }
        }
        for (i in labels.indices) {
            val b = Button(this).apply {
                text = labels[i]
                isAllCaps = false
                textSize = 12.5f
                setTypeface(typeface, Typeface.BOLD)
                stateListAnimator = null
                setPadding(dp(4), dp(8), dp(4), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { setMargins(dp(4), 0, dp(4), 0) }
                setOnClickListener { selectTab(i) }
            }
            navButtons.add(b)
            nav.addView(b)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor(bg))
        }
        root.addView(content, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(nav, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT))
        setContentView(root)
        selectTab(0)

        log(tr("Aparelho: ", "Device: ") + "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}")
        log(tr("Marca detectada: ", "Detected brand: ") + brand.second)
        refreshDeviceData()
    }

    private fun log(msg: String) {
        runOnUiThread {
            logView.append("$msg\n")
            logScroll.post { logScroll.fullScroll(View.FOCUS_DOWN) }
        }
    }

    private fun setBusy(value: Boolean) {
        busy.set(value)
        runOnUiThread {
            actionButtons.forEach { it.isEnabled = !value }
            storageChecks.values.forEach { it.isEnabled = !value && it.tag != "protected" }
            largeChecks.values.forEach { it.isEnabled = !value }
            batteryChecks.values.forEach { it.isEnabled = !value && it.tag != "protected" }
        }
    }

    // ------------------------------------------------- Avisos de conclusão

    /** Aviso bem visível de conclusão: diálogo + Toast + vibração curta. */
    private fun showCompletion(title: String, message: String) {
        runOnUiThread {
            try {
                val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                vibrator?.vibrate(VibrationEffect.createOneShot(220, VibrationEffect.DEFAULT_AMPLITUDE))
            } catch (e: Exception) {
                // vibração é opcional
            }
            Toast.makeText(this, title, Toast.LENGTH_LONG).show()
            if (!isFinishing && !isDestroyed) {
                AlertDialog.Builder(this)
                    .setTitle(title)
                    .setMessage(message)
                    .setPositiveButton("OK", null)
                    .show()
            }
        }
    }

    // -------------------------------------------------- Dados do celular

    private fun fmtMB(mb: Double): String =
        if (mb >= 1024) String.format(Locale.US, "%.1f GB", mb / 1024)
        else String.format(Locale.US, "%.0f MB", mb)

    private fun fmtGB(gb: Double): String = String.format(Locale.US, "%.1f GB", gb)

    /** Painel de dados: APIs locais sempre; detalhes extras via shell (Shizuku). */
    private fun refreshDeviceData() {
        if (!::deviceView.isInitialized) return
        // Parte local (sem Shizuku)
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mem = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val ramTotalMB = mem.totalMem / 1_000_000.0
        val ramAvailMB = mem.availMem / 1_000_000.0
        val stat = StatFs(Environment.getDataDirectory().path)
        val storageTotalGB = stat.totalBytes / 1_000_000_000.0
        val storageAvailGB = stat.availableBytes / 1_000_000_000.0
        val storageUsedGB = storageTotalGB - storageAvailGB
        val storagePct = if (storageTotalGB > 0) (storageUsedGB / storageTotalGB * 100).toInt() else 0
        val batteryIntent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val battLevel = batteryIntent?.let {
            val level = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level >= 0 && scale > 0) level * 100 / scale else -1
        } ?: -1
        val battTemp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)?.let {
            if (it >= 0) it / 10.0 else -1.0
        } ?: -1.0

        val local = StringBuilder()
        local.append(tr("Aparelho: ", "Device: ") + "${Build.MANUFACTURER} ${Build.MODEL}\n")
        local.append(tr("Marca detectada: ", "Detected brand: ") + "${brand.second}\n")
        local.append("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})\n")
        local.append(tr("RAM: ${fmtMB(ramTotalMB - ramAvailMB)} usados de ${fmtMB(ramTotalMB)}", "RAM: ${fmtMB(ramTotalMB - ramAvailMB)} used of ${fmtMB(ramTotalMB)}"))
        local.append(tr(" · ${fmtMB(ramAvailMB)} disponíveis\n", " · ${fmtMB(ramAvailMB)} available\n"))
        local.append(tr("Armazenamento: ${fmtGB(storageUsedGB)} usados de ${fmtGB(storageTotalGB)}", "Storage: ${fmtGB(storageUsedGB)} used of ${fmtGB(storageTotalGB)}"))
        local.append(tr(" ($storagePct%) · ${fmtGB(storageAvailGB)} livres", " ($storagePct%) · ${fmtGB(storageAvailGB)} free"))
        if (battLevel >= 0) {
            local.append(tr("\nBateria: $battLevel%", "\nBattery: $battLevel%"))
            if (battTemp >= 0) local.append(String.format(Locale.US, " · %.1f °C", battTemp))
        }
        if (!shizukuGranted()) {
            local.append(tr("\n\nAtive o Shizuku para ver RAM livre/swap, RAM Plus, escala de animação,",
                "\n\nEnable Shizuku to see free RAM/swap, RAM Plus, animation scale,"))
            local.append(tr(" contagem de pacotes, usuários e bloatware detectado.",
                " package counts, users and detected bloatware."))
            deviceView.text = local.toString()
            return
        }
        deviceView.text = local.toString() + tr("\n\nCarregando detalhes via Shizuku…", "\n\nLoading details via Shizuku…")
        if (!dataLoading.compareAndSet(false, true)) return
        Thread {
            try {
                val extra = collectShellDeviceData()
                runOnUiThread { deviceView.text = local.toString() + extra }
            } catch (e: Exception) {
                runOnUiThread { deviceView.text = local.toString() + tr("\n\nDetalhes indisponíveis: ${e.message}", "\n\nDetails unavailable: ${e.message}") }
            } finally {
                dataLoading.set(false)
            }
        }.start()
    }

    private fun parseKb(meminfo: String, key: String): Double {
        val m = Regex("(?m)^$key:\\s+(\\d+)").find(meminfo) ?: return 0.0
        return (m.groupValues[1].toDoubleOrNull() ?: 0.0) / 1024.0
    }

    private fun parsePackageList(out: String): Set<String> =
        out.lineSequence().map { it.removePrefix("package:").trim() }
            .filter { it.isNotEmpty() }.toSet()

    private fun collectShellDeviceData(): String {
        val (_, meminfo) = shell("cat /proc/meminfo")
        val (_, dfOut) = shell("df -k /data")
        val (_, batteryOut) = shell("dumpsys battery")
        val (_, animScale) = shell("settings get global window_animation_scale")
        val (_, ramPlus) = shell("settings get global ram_expand_size")
        val (_, serial) = shell("getprop ro.serialno")
        val active = parsePackageList(shell("pm list packages -e --user 0").second)
        val disabled = parsePackageList(shell("pm list packages -d --user 0").second)
        val thirdParty = parsePackageList(shell("pm list packages -e -3 --user 0").second)
        val (_, usersOut) = shell("pm list users")

        val sb = StringBuilder()
        if (serial.isNotBlank()) sb.append("\nSerial: $serial")
        val ramFree = parseKb(meminfo, "MemFree")
        val swapTotal = parseKb(meminfo, "SwapTotal")
        val swapFree = parseKb(meminfo, "SwapFree")
        if (ramFree > 0) sb.append(tr("\nRAM livre: ${fmtMB(ramFree)}", "\nFree RAM: ${fmtMB(ramFree)}"))
        if (swapTotal > 0) {
            sb.append(tr("\nSwap: ${fmtMB(swapTotal - swapFree)} usados de ${fmtMB(swapTotal)}", "\nSwap: ${fmtMB(swapTotal - swapFree)} used of ${fmtMB(swapTotal)}"))
        }
        val dfCols = dfOut.trim().lines().lastOrNull()?.trim()?.split(Regex("\\s+")).orEmpty()
        if (dfCols.size >= 5) {
            val totalGB = (dfCols[1].toDoubleOrNull() ?: 0.0) / (1024 * 1024)
            val usedGB = (dfCols[2].toDoubleOrNull() ?: 0.0) / (1024 * 1024)
            val availGB = (dfCols[3].toDoubleOrNull() ?: 0.0) / (1024 * 1024)
            sb.append(tr("\nArmazenamento (/data): ${fmtGB(usedGB)} de ${fmtGB(totalGB)}", "\nStorage (/data): ${fmtGB(usedGB)} of ${fmtGB(totalGB)}"))
            sb.append(tr(" (${dfCols[4]}) · ${fmtGB(availGB)} livres", " (${dfCols[4]}) · ${fmtGB(availGB)} free"))
        }
        Regex("temperature:\\s*(\\d+)").find(batteryOut)?.let {
            val tempC = (it.groupValues[1].toDoubleOrNull() ?: 0.0) / 10.0
            sb.append(String.format(Locale.US, tr("\nTemperatura da bateria: %.1f °C", "\nBattery temperature: %.1f °C"), tempC))
        }
        val anim = animScale.trim().let { if (it.isEmpty() || it == "null") "1.0" else it }
        sb.append(tr("\nEscala de animação: ${anim}x", "\nAnimation scale: ${anim}x"))
        val ramPlusClean = ramPlus.trim()
        if (ramPlusClean.matches(Regex("\\d+"))) {
            sb.append(tr("\nRAM Plus (expansão): ${fmtMB(ramPlusClean.toDouble())}", "\nRAM Plus (expansion): ${fmtMB(ramPlusClean.toDouble())}"))
        }
        sb.append(tr("\nPacotes: ${active.size} ativos · ${disabled.size} desativados · ${thirdParty.size} de terceiros", "\nPackages: ${active.size} active · ${disabled.size} disabled · ${thirdParty.size} third-party"))
        val secondaryUsers = Regex("UserInfo\\{(\\d+):([^:}]+):").findAll(usersOut)
            .map { it.groupValues[1].toInt() to it.groupValues[2] }
            .filter { it.first != 0 }.toList()
        if (secondaryUsers.isNotEmpty()) {
            sb.append(tr("\nUsuários secundários: ", "\nSecondary users: ") +
                secondaryUsers.joinToString(", ") { "${it.second} (${it.first})" })
        }
        val detectedDebloat = DebloatData.DEBLOAT_DATABASE.count { entry ->
            entry.pkg in active && entry.pkg !in DebloatData.VITAL_PACKAGES &&
                (entry.brand == "all" || entry.brand == brand.first)
        }
        val detectedBg = DebloatData.BACKGROUND_RESTRICT_CANDIDATES.keys.count { pkg ->
            pkg in active && pkg !in DebloatData.BACKGROUND_PROTECTED_PACKAGES
        }
        sb.append(tr("\nBloatware detectado: $detectedDebloat apps · candidatos a restrição em 2º plano: $detectedBg", "\nDetected bloatware: $detectedDebloat apps · background restriction candidates: $detectedBg"))
        val stamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        sb.append(tr("\nAtualizado às $stamp", "\nUpdated at $stamp"))
        return sb.toString()
    }

    // ------------------------------------------------- Limpeza de Espaço

    private fun appLabel(pkg: String): String = try {
        val info = packageManager.getApplicationInfo(pkg, 0)
        packageManager.getApplicationLabel(info).toString()
    } catch (e: Exception) {
        DebloatData.DEBLOAT_DATABASE.firstOrNull { it.pkg == pkg }?.name
            ?: DebloatData.BACKGROUND_RESTRICT_CANDIDATES[pkg]
            ?: pkg
    }

    private fun analyzeStorage() {
        if (busy.get()) return
        if (!shizukuGranted()) {
            log(tr("Ative o Shizuku e conceda a permissão para analisar o armazenamento.", "Enable Shizuku and grant permission to analyze storage."))
            refreshStatus()
            return
        }
        setBusy(true)
        Thread {
            try {
                log("\n" + tr("=== Analisando armazenamento (dumpsys diskstats)… ===", "=== Analyzing storage (dumpsys diskstats)… ==="))
                val items = collectStorageHogs()
                storageItems = items
                runOnUiThread { renderStorageList(items) }
                val totalMB = items.sumOf { it.totalMB }
                log(tr("Análise pronta: ${items.size} apps grandes somando ${fmtMB(totalMB)}.", "Analysis ready: ${items.size} large apps totaling ${fmtMB(totalMB)}."))
            } catch (e: Exception) {
                log(tr("Erro ao analisar armazenamento: ", "Error analyzing storage: ") + e.message)
            } finally {
                setBusy(false)
            }
        }.start()
    }

    private fun collectStorageHogs(): List<StorageItem> {
        val disabled = parsePackageList(shell("pm list packages -d --user 0").second)
        val thirdParty = parsePackageList(shell("pm list packages -e -3 --user 0").second)
        val (_, out) = shell("dumpsys diskstats")
        var pkgNames = listOf<String>()
        var appSizes = listOf<Long>()
        var dataSizes = listOf<Long>()
        var cacheSizes = listOf<Long>()
        fun parseLongs(json: String): List<Long> {
            val arr = JSONArray(json)
            return (0 until arr.length()).map { arr.optLong(it) }
        }
        for (line in out.lineSequence()) {
            try {
                when {
                    line.startsWith("Package Names:") -> {
                        val arr = JSONArray(line.substringAfter("Package Names:").trim())
                        pkgNames = (0 until arr.length()).map { arr.optString(it) }
                    }
                    line.startsWith("App Sizes:") ->
                        appSizes = parseLongs(line.substringAfter("App Sizes:").trim())
                    line.startsWith("App Data Sizes:") ->
                        dataSizes = parseLongs(line.substringAfter("App Data Sizes:").trim())
                    line.startsWith("App Cache Sizes:") ->
                        cacheSizes = parseLongs(line.substringAfter("App Cache Sizes:").trim())
                }
            } catch (e: Exception) {
                // linha parcial do diskstats: ignora
            }
        }
        val items = mutableListOf<StorageItem>()
        for (i in pkgNames.indices) {
            val pkg = pkgNames[i]
            val appB = appSizes.getOrElse(i) { 0L }
            val dataB = dataSizes.getOrElse(i) { 0L }
            val cacheB = cacheSizes.getOrElse(i) { 0L }
            val totalMB = (appB + dataB + cacheB) / 1_000_000.0
            if (totalMB < 50) continue
            val isDisabled = pkg in disabled
            val isThirdParty = pkg in thirdParty || isDisabled
            if (!isThirdParty && !isDisabled) continue
            items.add(
                StorageItem(
                    pkg = pkg,
                    label = appLabel(pkg),
                    totalMB = totalMB,
                    appMB = appB / 1_000_000.0,
                    dataMB = (dataB + cacheB) / 1_000_000.0,
                    isDisabled = isDisabled,
                    isProtected = pkg in DebloatData.VITAL_PACKAGES ||
                        pkg in DebloatData.BACKGROUND_PROTECTED_PACKAGES
                )
            )
        }
        return items.sortedByDescending { it.totalMB }.take(30)
    }

    private fun renderStorageList(items: List<StorageItem>) {
        storageListView.removeAllViews()
        storageChecks.clear()
        if (items.isEmpty()) {
            storageSummaryView.text = tr("Nenhum app grande (acima de 50 MB) encontrado. 🎉", "No large apps (over 50 MB) found. 🎉")
            return
        }
        val totalMB = items.sumOf { it.totalMB }
        storageSummaryView.text = tr(
            "${items.size} maiores apps somando ${fmtMB(totalMB)}. Marque os que quer desinstalar:",
            "${items.size} biggest apps totaling ${fmtMB(totalMB)}. Check the ones to uninstall:")
        for (item in items) {
            val badges = buildString {
                if (item.isDisabled) append(tr(" · 🚫 Desativado", " · 🚫 Disabled"))
                if (item.isProtected) append(tr(" · 🔒 Protegido", " · 🔒 Protected"))
            }
            val check = CheckBox(this).apply {
                text = "${item.label} — ${fmtMB(item.totalMB)}$badges\n" +
                    "${item.pkg}\nApp ${fmtMB(item.appMB)} · Dados/cache ${fmtMB(item.dataMB)}"
                textSize = 14f
                setTextColor(Color.parseColor(if (item.isProtected) "#6B7280" else "#D7DEE8"))
                setPadding(8, 16, 8, 16)
                isEnabled = !item.isProtected
                tag = if (item.isProtected) "protected" else "selectable"
            }
            storageChecks[item.pkg] = check
            storageListView.addView(check)
        }
    }

    private fun confirmUninstallSelected() {
        if (busy.get()) return
        val selected = storageItems.filter { item ->
            !item.isProtected && item.pkg !in DebloatData.VITAL_PACKAGES &&
                storageChecks[item.pkg]?.isChecked == true
        }
        if (selected.isEmpty()) {
            Toast.makeText(
                this,
                tr("Marque pelo menos um app na lista (analise o armazenamento antes).", "Check at least one app in the list (analyze storage first)."),
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val totalMB = selected.sumOf { it.totalMB }
        val names = selected.take(10).joinToString("\n") { "• ${it.label} (${fmtMB(it.totalMB)})" }
        val extra = if (selected.size > 10) tr("\n… e mais ${selected.size - 10} apps", "\n… and ${selected.size - 10} more apps") else ""
        AlertDialog.Builder(this)
            .setTitle(tr("🗑 Desinstalar ${selected.size} app(s)?", "🗑 Uninstall ${selected.size} app(s)?"))
            .setMessage(
                tr("Isso desinstala os apps selecionados e apaga os dados deles, " +
                    "liberando cerca de ${fmtMB(totalMB)}.\n\n$names$extra\n\n" +
                    "Apps vitais/protegidos nunca são removidos. Essa ação não tem desfazer " +
                    "para apps de terceiros (seria preciso reinstalar pela loja).",
                    "This uninstalls the selected apps and deletes their data, " +
                    "freeing about ${fmtMB(totalMB)}.\n\n$names$extra\n\n" +
                    "Vital/protected apps are never removed. This cannot be undone " +
                    "for third-party apps (you would reinstall from the store).")
            )
            .setNegativeButton(tr("Cancelar", "Cancel"), null)
            .setPositiveButton(tr("Desinstalar", "Uninstall")) { _, _ -> uninstallSelected(selected) }
            .show()
    }

    private fun uninstallSelected(selected: List<StorageItem>) {
        if (busy.get()) return
        if (!shizukuGranted()) {
            log(tr("Ative o Shizuku e conceda a permissão antes de desinstalar.", "Enable Shizuku and grant permission before uninstalling."))
            refreshStatus()
            return
        }
        setBusy(true)
        Thread {
            var removed = 0
            var failed = 0
            var freedMB = 0.0
            try {
                log("\n" + tr("=== Limpeza de Espaço: desinstalando ${selected.size} app(s) ===", "=== Storage cleanup: uninstalling ${selected.size} app(s) ==="))
                for (item in selected) {
                    if (item.pkg in DebloatData.VITAL_PACKAGES || item.isProtected) {
                        failed++
                        log(tr("🔒 Bloqueado por segurança: ${item.pkg}", "🔒 Blocked for safety: ${item.pkg}"))
                        continue
                    }
                    shell("pm clear --user 0 ${item.pkg}")
                    val (code, out) = shell("pm uninstall ${item.pkg}")
                    if (code == 0 && out.contains("Success")) {
                        removed++
                        freedMB += item.totalMB
                        log(tr("🗑 Desinstalado: ${item.label} (${item.pkg}) — ${fmtMB(item.totalMB)}", "🗑 Uninstalled: ${item.label} (${item.pkg}) — ${fmtMB(item.totalMB)}"))
                    } else {
                        val (code2, out2) = shell("pm uninstall --user 0 ${item.pkg}")
                        if (code2 == 0 && out2.contains("Success")) {
                            removed++
                            freedMB += item.totalMB
                            log(tr("🗑 Removido p/ usuário 0: ${item.label} (${item.pkg}) — ${fmtMB(item.totalMB)}", "🗑 Removed for user 0: ${item.label} (${item.pkg}) — ${fmtMB(item.totalMB)}"))
                        } else {
                            failed++
                            log(tr("⚠ Não foi possível remover ${item.pkg}: ${out2.ifEmpty { out }}", "⚠ Could not remove ${item.pkg}: ${out2.ifEmpty { out }}"))
                        }
                    }
                }
                log(tr("✅ Limpeza concluída: $removed removidos, $failed falhas, ~${fmtMB(freedMB)} liberados.", "✅ Cleanup done: $removed removed, $failed failed, ~${fmtMB(freedMB)} freed."))
                // Reanalisa a lista e atualiza o painel antes do aviso final
                val items = collectStorageHogs()
                storageItems = items
                runOnUiThread { renderStorageList(items) }
                refreshDeviceData()
                showCompletion(
                    tr("✅ Limpeza concluída!", "✅ Cleanup complete!"),
                    tr("$removed app(s) desinstalado(s) e cerca de ${fmtMB(freedMB)} liberados.",
                        "$removed app(s) uninstalled and about ${fmtMB(freedMB)} freed.") +
                        (if (failed > 0) tr("\n$failed app(s) não puderam ser removidos (veja o Registro).",
                            "\n$failed app(s) could not be removed (see the Log).") else "")
                )
            } catch (e: Exception) {
                log(tr("Erro inesperado na limpeza: ${e.message}", "Unexpected cleanup error: ${e.message}"))
                showCompletion(tr("⚠ Limpeza interrompida", "⚠ Cleanup interrupted"), tr("Algo deu errado: ${e.message}\nVeja o Registro para detalhes.", "Something went wrong: ${e.message}\nSee the Log for details."))
            } finally {
                setBusy(false)
                runOnUiThread { refreshStatus() }
            }
        }.start()
    }

    // ------------------------------------------------------------- Shizuku

    private fun shizukuRunning(): Boolean = try {
        Shizuku.pingBinder()
    } catch (e: Exception) {
        false
    }

    private fun shizukuGranted(): Boolean = shizukuRunning() && try {
        Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (e: Exception) {
        false
    }

    private fun refreshStatus() {
        if (!::statusView.isInitialized) return
        val (status, showGuide) = when {
            !shizukuRunning() ->
                tr("Shizuku: ❌ não está ativo (instale e ative — guia abaixo)",
                    "Shizuku: ❌ not running (install and enable it — guide below)") to true
            !shizukuGranted() ->
                tr("Shizuku: ⚠ ativo, mas sem permissão para o DroidBoost",
                    "Shizuku: ⚠ running, but no permission for DroidBoost") to false
            else ->
                tr("Shizuku: ✅ ativo e autorizado — pronto para otimizar",
                    "Shizuku: ✅ running and authorized — ready to optimize") to false
        }
        statusView.text = tr("Marca: ", "Brand: ") + "${brand.second}\n$status"
        guideView.visibility = if (showGuide) View.VISIBLE else View.GONE
    }

    private fun openShizuku() {
        val intent = packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
        if (intent != null) {
            startActivity(intent)
        } else {
            log(tr("Shizuku não instalado — abrindo a Play Store…", "Shizuku not installed — opening Play Store…"))
            openUrl("https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api")
        }
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            log(tr("Não foi possível abrir: ", "Could not open: ") + url)
        }
    }

    private fun requestShizukuPermission() {
        if (!shizukuRunning()) {
            log(tr("Shizuku não está ativo. Siga o guia para ativar primeiro.", "Shizuku is not running. Follow the guide to enable it first."))
            refreshStatus()
            return
        }
        if (shizukuGranted()) {
            log(tr("Permissão já concedida ✔", "Permission already granted ✔"))
            return
        }
        Shizuku.requestPermission(REQUEST_CODE)
    }

    /** Garante o UserService conectado; retorna null se não conseguir. */
    private fun ensureShell(): IShellService? {
        shellService?.let { return it }
        if (!shizukuGranted()) return null
        val latch = CountDownLatch(1)
        bindLatch = latch
        val args = Shizuku.UserServiceArgs(
            ComponentName(packageName, ShellUserService::class.java.name)
        ).daemon(false).processNameSuffix("shell").version(1)
        return try {
            Shizuku.bindUserService(args, serviceConnection)
            if (latch.await(15, TimeUnit.SECONDS)) shellService else null
        } catch (e: Exception) {
            log(tr("Falha ao conectar no Shizuku: ", "Failed to connect to Shizuku: ") + e.message)
            null
        }
    }

    /** Executa comando shell; retorna (exitCode, saída). */
    private fun shell(command: String): Pair<Int, String> {
        val service = ensureShell() ?: return -1 to tr("Shizuku indisponível", "Shizuku unavailable")
        val raw = try {
            service.exec(command)
        } catch (e: Exception) {
            shellService = null
            return -1 to (e.message ?: "erro")
        }
        val nl = raw.indexOf('\n')
        val code = raw.substring(0, if (nl >= 0) nl else raw.length).toIntOrNull() ?: -1
        val out = if (nl >= 0) raw.substring(nl + 1) else ""
        return code to out.trim()
    }

    private fun installedPackages(): Set<String> {
        val (_, out) = shell("pm list packages")
        return out.lineSequence()
            .map { it.removePrefix("package:").trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    // ------------------------------------------------------------ Otimizar

    /** Monta o plano (prévia) de um perfil SEM alterar nada. Espelha a web. */
    private fun buildPlan(profile: Profile, active: Set<String>): Plan {
        var remove = DebloatData.DEBLOAT_DATABASE.filter { entry ->
            (entry.brand == "all" || entry.brand == brand.first) &&
                entry.pkg in active &&
                entry.pkg !in DebloatData.VITAL_PACKAGES
        }
        if (profile != Profile.TURBO && profile != Profile.GAMING) {
            remove = remove.filter { it.tier == "safe" }
        }
        val restrict = mutableListOf<Pair<String, String>>()
        val seen = mutableSetOf<String>()
        fun addCandidates(map: Map<String, String>) {
            for ((pkg, name) in map) {
                if (pkg in active && pkg !in seen &&
                    pkg !in DebloatData.BACKGROUND_PROTECTED_PACKAGES &&
                    pkg !in DebloatData.VITAL_PACKAGES
                ) {
                    seen.add(pkg)
                    restrict.add(pkg to name)
                }
            }
        }
        addCandidates(DebloatData.BACKGROUND_RESTRICT_CANDIDATES)
        if (profile == Profile.BATTERY) addCandidates(DebloatData.BATTERY_EXTRA_BG_CANDIDATES)
        val finalRestrict = if (profile == Profile.GAMING) {
            restrict.filter { it.first !in DebloatData.GAME_MEDIA_PACKAGES }
        } else {
            restrict
        }
        return Plan(remove, finalRestrict)
    }

    private fun riskBadge(entry: DebloatData.Entry): String = when (entry.riskLevel) {
        "low" -> tr("⚠ risco baixo", "⚠ low risk")
        "medium" -> tr("⚠ risco médio", "⚠ medium risk")
        "high" -> tr("⛔ risco alto", "⛔ high risk")
        else -> ""
    }

    /** Prévia ("só analisar"): lista rolável com checkboxes; nada muda até confirmar. */
    private fun openPreview(profile: Profile) {
        if (busy.get()) return
        if (!shizukuGranted()) {
            log(tr("Ative o Shizuku e conceda a permissão antes de otimizar.",
                "Enable Shizuku and grant permission before optimizing."))
            refreshStatus()
            return
        }
        if (profile == Profile.GAMING) aotCheck.isChecked = true
        setBusy(true)
        Thread {
            try {
                val active = parsePackageList(shell("pm list packages -e --user 0").second)
                if (active.isEmpty()) {
                    log(tr("Não consegui listar os pacotes. O Shizuku está autorizado?",
                        "Could not list packages. Is Shizuku authorized?"))
                    return@Thread
                }
                val plan = buildPlan(profile, active)
                runOnUiThread { showPreviewDialog(profile, plan) }
            } catch (e: Exception) {
                log(tr("Erro ao montar a prévia: ", "Error building preview: ") + e.message)
            } finally {
                setBusy(false)
            }
        }.start()
    }

    private fun showPreviewDialog(profile: Profile, plan: Plan) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 24)
        }
        fun header(txt: String): TextView = TextView(this).apply {
            text = txt
            textSize = 16f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, 24, 0, 8)
        }
        fun note(txt: String): TextView = TextView(this).apply {
            text = txt
            textSize = 14f
            setPadding(0, 4, 0, 12)
        }
        container.addView(note(
            tr("Isto é o que SERIA feito no perfil ", "This is what WOULD be done with the ") +
                profileLabel(profile) +
                tr(". Desmarque o que não quer; nada muda até você confirmar.",
                    " profile. Uncheck anything you do not want; nothing changes until you confirm.") +
                "\n" + profileDesc(profile)
        ))

        val removeChecks = mutableMapOf<String, CheckBox>()
        val restrictChecks = mutableMapOf<String, CheckBox>()

        if (plan.remove.isEmpty() && plan.restrict.isEmpty()) {
            container.addView(note(tr(
                "Nada pendente neste perfil. Seu aparelho já está otimizado para ele.",
                "Nothing pending for this profile. Your device is already optimized for it.")))
        }
        if (plan.remove.isNotEmpty()) {
            container.addView(header(
                tr("🗑 Seriam removidos/desativados", "🗑 Would be removed/disabled") +
                    " (${plan.remove.size})"))
            for (entry in plan.remove) {
                val risk = riskBadge(entry)
                val riskNote = if (Lang.en && entry.riskNoteEn.isNotEmpty()) {
                    entry.riskNoteEn
                } else {
                    entry.riskNote
                }
                val check = CheckBox(this).apply {
                    text = buildString {
                        append("${entry.name} (${entry.tier})")
                        if (risk.isNotEmpty()) append(" · $risk")
                        append("\n${entry.pkg}\n${entry.description}")
                        if (riskNote.isNotEmpty()) append("\n⚠ $riskNote")
                    }
                    textSize = 14f
                    setPadding(8, 14, 8, 14)
                    isChecked = true
                }
                removeChecks[entry.pkg] = check
                container.addView(check)
            }
        }
        if (plan.restrict.isNotEmpty()) {
            container.addView(header(
                tr("🔋 Seriam restringidos em 2º plano", "🔋 Would be restricted in background") +
                    " (${plan.restrict.size})"))
            for ((pkg, name) in plan.restrict) {
                val check = CheckBox(this).apply {
                    text = "$name\n$pkg"
                    textSize = 14f
                    setPadding(8, 14, 8, 14)
                    isChecked = true
                }
                restrictChecks[pkg] = check
                container.addView(check)
            }
        }
        container.addView(header(tr("⚙ Ajustes que seriam aplicados", "⚙ Tweaks that would be applied")))
        container.addView(note(buildString {
            append(tr("• Animações em 0.5x e desfoques de janela desativados\n",
                "• 0.5x animations and window blurs disabled\n"))
            append(tr("• Cache de todos os apps limpo (sem apagar dados/login)\n",
                "• All app caches cleared (data/logins kept)\n"))
            append(tr("• Backup da lista de pacotes antes de qualquer mudança",
                "• Package list backup before any change"))
            if (aotCheck.isChecked || profile == Profile.GAMING) {
                append(tr("\n• Compilação AOT dos apps principais (demora alguns minutos)",
                    "\n• AOT compilation of core apps (takes a few minutes)"))
            }
        }))

        val ackCheck = CheckBox(this).apply {
            text = tr(
                "Estou ciente dos riscos: itens marcados podem fazer alguma função parar de funcionar (veja o aviso em cada item). Posso desfazer com \"Restaurar tudo\".",
                "I understand the risks: checked items may make some feature stop working (see the note on each item). I can undo with \"Restore everything\".")
            textSize = 14f
            setPadding(8, 20, 8, 20)
        }
        container.addView(ackCheck)

        fun needsAck(): Boolean {
            if (profile == Profile.TURBO || profile == Profile.GAMING) return true
            return plan.remove.any {
                it.riskLevel.isNotEmpty() && removeChecks[it.pkg]?.isChecked == true
            }
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(tr("👁 Prévia da otimização — ", "👁 Optimization preview — ") + profileLabel(profile))
            .setView(ScrollView(this).apply { addView(container) })
            .setNegativeButton(tr("Cancelar", "Cancel"), null)
            .setPositiveButton(tr("Confirmar e otimizar", "Confirm and optimize")) { _, _ ->
                val selectedRemove = plan.remove.filter { removeChecks[it.pkg]?.isChecked == true }
                val selectedRestrict = plan.restrict.filter { restrictChecks[it.first]?.isChecked == true }
                optimize(profile, selectedRemove, selectedRestrict)
            }
            .create()
        fun refreshAck() {
            ackCheck.visibility = if (needsAck()) View.VISIBLE else View.GONE
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.isEnabled =
                !needsAck() || ackCheck.isChecked
        }
        ackCheck.setOnCheckedChangeListener { _, _ -> refreshAck() }
        removeChecks.values.forEach { it.setOnCheckedChangeListener { _, _ -> refreshAck() } }
        dialog.setOnShowListener { refreshAck() }
        dialog.show()
    }

    private fun optimize(
        profile: Profile,
        selectedRemove: List<DebloatData.Entry>,
        selectedRestrict: List<Pair<String, String>>
    ) {
        if (busy.get()) return
        if (!shizukuGranted()) {
            log(tr("Ative o Shizuku e conceda a permissão antes de otimizar.",
                "Enable Shizuku and grant permission before optimizing."))
            refreshStatus()
            return
        }
        setBusy(true)
        Thread {
            try {
                runOptimize(profile, selectedRemove, selectedRestrict)
            } catch (e: Exception) {
                log(tr("Erro inesperado: ", "Unexpected error: ") + e.message)
            } finally {
                setBusy(false)
                runOnUiThread { refreshStatus() }
            }
        }.start()
    }

    private fun runOptimize(
        profile: Profile,
        targets: List<DebloatData.Entry>,
        restrictTargets: List<Pair<String, String>>
    ) {
        val modeName = profileLabel(profile)
        log("\n" + tr("=== Otimização perfil ", "=== Optimization profile ") +
            "$modeName (${brand.second}) ===")
        val installed = installedPackages()
        if (installed.isEmpty()) {
            log(tr("Não consegui listar os pacotes. O Shizuku está autorizado?",
                "Could not list packages. Is Shizuku authorized?"))
            return
        }
        val freeAtStartMB = freeStorageMB()

        // Backup antes de qualquer mudança
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        File(filesDir, BACKUP_FILE).writeText(
            "# DroidBoost backup $stamp\n" + installed.sorted().joinToString("\n")
        )
        log(tr("Backup salvo: ${installed.size} pacotes ativos registrados.",
            "Backup saved: ${installed.size} active packages recorded."))

        // 1) Debloat selecionado na prévia (nunca pacotes vitais)
        var removed = 0
        var disabled = 0
        var failed = 0
        val removedNow = mutableListOf<String>()
        for (entry in targets) {
            if (entry.pkg in DebloatData.VITAL_PACKAGES) {
                failed++
                log(tr("🔒 Bloqueado por segurança: ", "🔒 Blocked for safety: ") + entry.pkg)
                continue
            }
            val (code, out) = shell("pm uninstall -k --user 0 ${entry.pkg}")
            if (code == 0 && out.contains("Success")) {
                removed++
                removedNow.add(entry.pkg)
                log(tr("🗑 Removido: ", "🗑 Removed: ") + "${entry.name} (${entry.pkg})")
            } else {
                val (code2, out2) = shell("pm disable-user --user 0 ${entry.pkg}")
                if (code2 == 0 && out2.contains("disabled")) {
                    disabled++
                    removedNow.add(entry.pkg)
                    log(tr("🚫 Desativado: ", "🚫 Disabled: ") + "${entry.name} (${entry.pkg})")
                } else {
                    failed++
                    log(tr("⚠ Não foi possível remover ", "⚠ Could not remove ") +
                        "${entry.pkg}: ${out.ifEmpty { out2 }}")
                }
            }
        }
        if (removedNow.isNotEmpty()) {
            File(filesDir, REMOVED_FILE).appendText(removedNow.joinToString("\n") + "\n")
        }
        log(tr("Debloat: $removed removidos, $disabled desativados, $failed falhas (de ${targets.size} selecionados).",
            "Debloat: $removed removed, $disabled disabled, $failed failed (of ${targets.size} selected)."))

        // 2) Animações: 0.5x no geral; Turbo/Jogar desligam janela/transição
        val aggressiveAnim = profile == Profile.TURBO || profile == Profile.GAMING
        val winScale = if (aggressiveAnim) "0" else "0.5"
        shell("settings put global window_animation_scale $winScale")
        shell("settings put global transition_animation_scale $winScale")
        shell("settings put global animator_duration_scale 0.5")
        shell("settings put global disable_window_blurs 1")
        log(if (aggressiveAnim)
            tr("Animações de janela/transição desligadas e desfoques desativados ✔",
                "Window/transition animations off and blurs disabled ✔")
        else
            tr("Animações em 0.5x e desfoques de janela desativados ✔",
                "0.5x animations and window blurs disabled ✔"))

        // 3) Restrição de segundo plano selecionada (nunca protegidos/vitais;
        //    no Jogar, nunca jogos/mídia)
        var restricted = 0
        for ((pkg, name) in restrictTargets) {
            if (pkg in DebloatData.BACKGROUND_PROTECTED_PACKAGES ||
                pkg in DebloatData.VITAL_PACKAGES ||
                (profile == Profile.GAMING && pkg in DebloatData.GAME_MEDIA_PACKAGES)
            ) {
                log(tr("🔒 Protegido, não restringido: ", "🔒 Protected, not restricted: ") + pkg)
                continue
            }
            shell("cmd appops set $pkg RUN_IN_BACKGROUND ignore")
            shell("cmd appops set $pkg RUN_ANY_IN_BACKGROUND ignore")
            restricted++
            log(tr("🔋 Segundo plano restrito: ", "🔋 Background restricted: ") + name)
        }
        log(tr("Apps com segundo plano restrito: $restricted",
            "Apps restricted in background: $restricted"))

        // 4) Compilação AOT (opcional; ligada por padrão no Jogar)
        if (aotCheck.isChecked || profile == Profile.GAMING) {
            val toCompile = (DebloatData.CORE_APPS_TO_COMPILE[brand.first].orEmpty() +
                DebloatData.COMMON_USER_APPS_TO_COMPILE)
                .filter { it in installed }.distinct()
            log(tr("Compilando ${toCompile.size} apps (speed-profile)… pode demorar.",
                "Compiling ${toCompile.size} apps (speed-profile)… may take a while."))
            for (pkg in toCompile) {
                val (code, _) = shell("cmd package compile -m speed-profile -f $pkg")
                log(if (code == 0) tr("⚙ Compilado: ", "⚙ Compiled: ") + pkg
                    else tr("⚠ Falha ao compilar: ", "⚠ Failed to compile: ") + pkg)
            }
            for (cam in DebloatData.CAMERA_PACKAGES[brand.first].orEmpty()) {
                if (cam in installed) {
                    val (code, _) = shell("cmd package compile -m speed -f $cam")
                    log(if (code == 0) tr("📷 Câmera compilada (speed): ", "📷 Camera compiled (speed): ") + cam
                        else tr("⚠ Falha na câmera: ", "⚠ Camera compile failed: ") + cam)
                }
            }
        }

        // 5) Limpeza de cache de todos os apps (não apaga dados nem login)
        log(tr("🧹 Limpando cache de todos os apps…", "🧹 Clearing cache of all apps…"))
        val freeBeforeMB = freeStorageMB()
        shell("pm trim-caches 999999999999")
        val freeAfterMB = freeStorageMB()
        val cacheFreedMB = maxOf(0.0, freeAfterMB - freeBeforeMB)
        val spaceGainMB = maxOf(0.0, freeAfterMB - freeAtStartMB)
        log(
            if (cacheFreedMB >= 1) tr("Cache limpo: ~${fmtMB(cacheFreedMB)} de espaço livre a mais ✔",
                "Cache cleared: ~${fmtMB(cacheFreedMB)} more free space ✔")
            else tr("Cache de todos os apps limpo ✔ (sem ganho mensurável de espaço livre)",
                "All app caches cleared ✔ (no measurable free-space gain)")
        )

        HistoryStore.add(
            this,
            HistoryStore.Entry(
                atMillis = System.currentTimeMillis(),
                profile = modeName,
                removed = removed + disabled,
                restricted = restricted,
                cacheFreedMB = cacheFreedMB,
                spaceGainMB = spaceGainMB
            )
        )
        runOnUiThread { refreshHistory() }

        log("\n" + tr("✅ Otimização $modeName concluída!", "✅ $modeName optimization complete!"))
        log(tr("Resumo: $removed removidos · $disabled desativados · $restricted restritos em 2º plano · cache liberado ~${fmtMB(cacheFreedMB)}.",
            "Summary: $removed removed · $disabled disabled · $restricted restricted in background · cache freed ~${fmtMB(cacheFreedMB)}."))
        log(tr("Para desfazer: toque em \"Restaurar tudo\". Reiniciar o celular é recomendado.",
            "To undo: tap \"Restore everything\". Restarting the phone is recommended."))
        refreshDeviceData()
        showCompletion(
            tr("✅ Otimização $modeName concluída!", "✅ $modeName optimization complete!"),
            tr("$removed app(s) removido(s), $disabled desativado(s), $restricted com segundo plano restrito " +
                "e cache de todos os apps limpo (~${fmtMB(cacheFreedMB)} liberados).",
                "$removed app(s) removed, $disabled disabled, $restricted restricted in background " +
                "and all app caches cleared (~${fmtMB(cacheFreedMB)} freed).") +
                (if (failed > 0) tr("\n$failed item(ns) não puderam ser removidos.",
                    "\n$failed item(s) could not be removed.") else "") +
                tr("\n\nPara desfazer: toque em \"Restaurar tudo\". Reiniciar o celular é recomendado.",
                    "\n\nTo undo: tap \"Restore everything\". Restarting the phone is recommended.")
        )
    }

    private fun freeStorageMB(): Double {
        val (_, out) = shell("df -k /data")
        val cols = out.trim().lines().lastOrNull()?.trim()?.split(Regex("\\s+")).orEmpty()
        val availK = cols.getOrNull(3)?.toDoubleOrNull() ?: 0.0
        return availK / 1024.0
    }

    private fun restoreAll() {
        if (busy.get()) return
        if (!shizukuGranted()) {
            log(tr("Ative o Shizuku e conceda a permissão antes de restaurar.", "Enable Shizuku and grant permission before restoring."))
            refreshStatus()
            return
        }
        setBusy(true)
        Thread {
            try {
                log("\n" + tr("=== Restaurando tudo ===", "=== Restoring everything ==="))
                val removedFile = File(filesDir, REMOVED_FILE)
                val pkgs = if (removedFile.exists()) {
                    removedFile.readLines().map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                } else {
                    emptyList()
                }
                var restored = 0
                for (pkg in pkgs) {
                    val (code, out) = shell("cmd package install-existing --user 0 $pkg")
                    shell("pm enable $pkg")
                    if (code == 0 || out.contains("installed")) {
                        restored++
                        log(tr("↩ Restaurado: ", "↩ Restored: ") + pkg)
                    } else {
                        log(tr("⚠ Não foi possível restaurar ", "⚠ Could not restore ") + "$pkg: $out")
                    }
                }
                shell("settings put global window_animation_scale 1.0")
                shell("settings put global transition_animation_scale 1.0")
                shell("settings put global animator_duration_scale 1.0")
                shell("settings delete global disable_window_blurs")
                val installed = installedPackages()
                for (pkg in DebloatData.BACKGROUND_RESTRICT_CANDIDATES.keys +
                    DebloatData.BATTERY_EXTRA_BG_CANDIDATES.keys) {
                    if (pkg in installed) {
                        shell("cmd appops set $pkg RUN_IN_BACKGROUND allow")
                        shell("cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow")
                    }
                }
                if (removedFile.exists()) removedFile.delete()
                log(tr("✅ Restauração concluída: $restored pacotes de volta, animações e segundo plano normalizados.",
                    "✅ Restore complete: $restored packages back, animations and background normalized."))
                refreshDeviceData()
                showCompletion(
                    tr("✅ Restauração concluída!", "✅ Restore complete!"),
                    tr("$restored pacote(s) de volta, animações e segundo plano normalizados.",
                        "$restored package(s) back, animations and background normalized.")
                )
            } catch (e: Exception) {
                log("Erro inesperado: ${e.message}")
            } finally {
                setBusy(false)
                runOnUiThread { refreshStatus() }
            }
        }.start()
    }

    // ------------------------------------------------------------- Histórico

    private fun refreshHistory() {
        if (!::historyView.isInitialized) return
        val entries = HistoryStore.load(this)
        if (entries.isEmpty()) {
            historyView.text = tr(
                "Nenhuma otimização registrada ainda.",
                "No optimization recorded yet.")
            return
        }
        val fmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        historyView.text = entries.joinToString("\n\n") { e ->
            "${fmt.format(Date(e.atMillis))} · ${e.profile}\n" +
                tr("Removidos: ${e.removed} · Restringidos: ${e.restricted}\n",
                    "Removed: ${e.removed} · Restricted: ${e.restricted}\n") +
                tr("Cache liberado: ~${fmtMB(e.cacheFreedMB)} · Espaço ganho: ~${fmtMB(e.spaceGainMB)}",
                    "Cache freed: ~${fmtMB(e.cacheFreedMB)} · Space gained: ~${fmtMB(e.spaceGainMB)}")
        }
    }

    // ------------------------------------------------------- Arquivos grandes

    private val largeFileRoots = listOf(
        "/sdcard/Download",
        "/sdcard/DCIM",
        "/sdcard/Pictures",
        "/sdcard/Movies",
        "/sdcard/Documents",
        "/sdcard/Android/media/com.whatsapp/WhatsApp/Media"
    )

    private fun isAllowedLargePath(path: String): Boolean {
        if (!path.startsWith("/sdcard/") || path.contains("..")) return false
        if (path.contains("/Android/data") || path.contains("/.thumbnails")) return false
        return largeFileRoots.any { root -> path == root || path.startsWith("$root/") }
    }

    private fun shellQuote(path: String): String =
        "'" + path.replace("'", "'\\''") + "'"

    private fun scanLargeFiles() {
        if (busy.get()) return
        if (!shizukuGranted()) {
            log(tr("Ative o Shizuku e conceda a permissão para escanear arquivos.",
                "Enable Shizuku and grant permission to scan files."))
            refreshStatus()
            return
        }
        setBusy(true)
        Thread {
            try {
                log("\n" + tr("=== Escaneando arquivos grandes no /sdcard (timeout 25s por comando)… ===",
                    "=== Scanning large files on /sdcard (25s timeout per command)… ==="))
                val items = collectLargeFiles()
                largeFiles = items
                runOnUiThread { renderLargeFiles(items) }
                log(tr("${items.size} item(ns) grande(s) encontrado(s).",
                    "${items.size} large item(s) found."))
            } catch (e: Exception) {
                log(tr("Erro ao escanear arquivos: ", "Error scanning files: ") + e.message)
            } finally {
                setBusy(false)
            }
        }.start()
    }

    private fun collectLargeFiles(): List<LargeFileItem> {
        val roots = largeFileRoots.joinToString(" ") { shellQuote(it) }
        val items = mutableMapOf<String, LargeFileItem>()
        // Arquivos >= 20 MB (timeout do toybox; head limita a saída)
        val (_, findOut) = shell(
            "timeout 25 find $roots -type f -size +20M -exec ls -l {} + 2>/dev/null | head -n 300"
        )
        val fileRegex = Regex("""^(\S+)\s+\d+\s+\S+\s+\S+\s+(\d+)\s+\S+\s+\S+\s+(/sdcard/.+)$""")
        for (line in findOut.lineSequence()) {
            val m = fileRegex.find(line.trim()) ?: continue
            val sizeMB = (m.groupValues[2].toLongOrNull() ?: 0L) / 1_000_000.0
            val path = m.groupValues[3].trim()
            if (sizeMB >= 20 && isAllowedLargePath(path)) {
                items[path] = LargeFileItem(path, sizeMB, isDir = false)
            }
        }
        // Pastas (1º nível das raízes) >= 100 MB
        val (_, duOut) = shell("timeout 25 du -sk $roots/* 2>/dev/null | sort -nr | head -n 60")
        val duRegex = Regex("""^(\d+)\s+(/sdcard/.+)$""")
        for (line in duOut.lineSequence()) {
            val m = duRegex.find(line.trim()) ?: continue
            val sizeMB = (m.groupValues[1].toLongOrNull() ?: 0L) * 1024 / 1_000_000.0
            val path = m.groupValues[2].trim()
            if (sizeMB >= 100 && isAllowedLargePath(path) && path !in items &&
                path !in largeFileRoots
            ) {
                // du também lista arquivos; só marca como pasta o que o find
                // não trouxe (arquivo grande já entrou acima)
                items[path] = LargeFileItem(path, sizeMB, isDir = true)
            }
        }
        return items.values.sortedByDescending { it.sizeMB }.take(50)
    }

    private fun renderLargeFiles(items: List<LargeFileItem>) {
        largeListView.removeAllViews()
        largeChecks.clear()
        if (items.isEmpty()) {
            largeSummaryView.text = tr(
                "Nenhum arquivo grande (acima de 20 MB) nas pastas escaneadas. 🎉",
                "No large files (over 20 MB) in the scanned folders. 🎉")
            return
        }
        largeSummaryView.text = tr(
            "${items.size} maiores itens somando ${fmtMB(items.sumOf { it.sizeMB })}. Marque os que quer apagar:",
            "${items.size} biggest items totaling ${fmtMB(items.sumOf { it.sizeMB })}. Check the ones to delete:")
        for (item in items) {
            val check = CheckBox(this).apply {
                text = "${if (item.isDir) "📁" else "📄"} ${fmtMB(item.sizeMB)} — ${item.path}"
                textSize = 13f
                setTextColor(Color.parseColor("#D7DEE8"))
                setPadding(8, 14, 8, 14)
            }
            largeChecks[item.path] = check
            largeListView.addView(check)
        }
    }

    private fun confirmDeleteLargeFiles() {
        if (busy.get()) return
        val selected = largeFiles.filter { largeChecks[it.path]?.isChecked == true }
        if (selected.isEmpty()) {
            Toast.makeText(
                this,
                tr("Marque pelo menos um arquivo (escaneie antes). Nada é apagado sem seleção.",
                    "Check at least one file (scan first). Nothing is deleted without selection."),
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val totalMB = selected.sumOf { it.sizeMB }
        val listing = selected.take(15).joinToString("\n") {
            "• ${fmtMB(it.sizeMB)} — ${it.path}"
        }
        val extra = if (selected.size > 15) {
            tr("\n… e mais ${selected.size - 15} itens", "\n… and ${selected.size - 15} more items")
        } else {
            ""
        }
        AlertDialog.Builder(this)
            .setTitle(tr("🗑 Apagar ${selected.size} item(ns)?", "🗑 Delete ${selected.size} item(s)?"))
            .setMessage(
                tr("Isso apaga PERMANENTEMENTE os itens selecionados (~${fmtMB(totalMB)}), sem lixeira:\n\n",
                    "This PERMANENTLY deletes the selected items (~${fmtMB(totalMB)}), no trash bin:\n\n") +
                    listing + extra +
                    tr("\n\nSó os selecionados são apagados; pastas de sistema nunca são tocadas.",
                        "\n\nOnly selected items are deleted; system folders are never touched.")
            )
            .setNegativeButton(tr("Cancelar", "Cancel"), null)
            .setPositiveButton(tr("Apagar", "Delete")) { _, _ -> deleteLargeFiles(selected) }
            .show()
    }

    private fun deleteLargeFiles(selected: List<LargeFileItem>) {
        if (busy.get()) return
        if (!shizukuGranted()) {
            log(tr("Ative o Shizuku e conceda a permissão antes de apagar.",
                "Enable Shizuku and grant permission before deleting."))
            refreshStatus()
            return
        }
        setBusy(true)
        Thread {
            try {
                log("\n" + tr("=== Apagando ${selected.size} arquivo(s) selecionado(s) ===",
                    "=== Deleting ${selected.size} selected file(s) ==="))
                val freeBefore = freeStorageMB()
                var deleted = 0
                for (item in selected) {
                    if (!isAllowedLargePath(item.path) || item.path in largeFileRoots) {
                        log(tr("🔒 Bloqueado por segurança: ", "🔒 Blocked for safety: ") + item.path)
                        continue
                    }
                    shell("rm -rf -- ${shellQuote(item.path)}")
                    deleted++
                    log(tr("🗑 Apagado: ", "🗑 Deleted: ") + "${item.path} (${fmtMB(item.sizeMB)})")
                }
                val freedMB = maxOf(0.0, freeStorageMB() - freeBefore)
                log(tr("✅ Limpeza de arquivos concluída: $deleted apagados, ~${fmtMB(freedMB)} liberados.",
                    "✅ File cleanup done: $deleted deleted, ~${fmtMB(freedMB)} freed."))
                val remaining = largeFiles.filter { it !in selected }
                largeFiles = remaining
                runOnUiThread { renderLargeFiles(remaining) }
                refreshDeviceData()
                showCompletion(
                    tr("✅ Arquivos apagados!", "✅ Files deleted!"),
                    tr("$deleted item(ns) apagado(s), cerca de ${fmtMB(freedMB)} liberados.",
                        "$deleted item(s) deleted, about ${fmtMB(freedMB)} freed.")
                )
            } catch (e: Exception) {
                log(tr("Erro ao apagar arquivos: ", "Error deleting files: ") + e.message)
            } finally {
                setBusy(false)
            }
        }.start()
    }

    // ---------------------------------------------------------------- Bateria

    private fun analyzeBattery() {
        if (busy.get()) return
        if (!shizukuGranted()) {
            log(tr("Ative o Shizuku e conceda a permissão para analisar a bateria.",
                "Enable Shizuku and grant permission to analyze battery."))
            refreshStatus()
            return
        }
        setBusy(true)
        Thread {
            try {
                log("\n" + tr("=== Analisando bateria (dumpsys batterystats, estimativa)… ===",
                    "=== Analyzing battery (dumpsys batterystats, estimate)… ==="))
                val items = collectBatteryRanking()
                batteryItems = items
                runOnUiThread { renderBattery(items) }
                if (items.isEmpty()) {
                    log(tr("Sem dados de batterystats ainda (use o celular um tempo após carregar e tente de novo).",
                        "No batterystats data yet (use the phone for a while after charging and try again)."))
                } else {
                    log(tr("Ranking pronto: ${items.size} apps (estimativa desde a última carga).",
                        "Ranking ready: ${items.size} apps (estimate since last charge)."))
                }
            } catch (e: Exception) {
                log(tr("Erro ao analisar bateria: ", "Error analyzing battery: ") + e.message)
            } finally {
                setBusy(false)
            }
        }.start()
    }

    private fun collectBatteryRanking(): List<BatteryItem> {
        val (_, uidOut) = shell("pm list packages -U --user 0")
        val (_, statsOut) = shell(
            "timeout 25 dumpsys batterystats --charged 2>/dev/null | grep -A 80 'Estimated power use'"
        )
        val uidToPkg = mutableMapOf<Int, String>()
        val uidRegex = Regex("""^package:(\S+)\s+uid:(\d+)""")
        for (line in uidOut.lineSequence()) {
            val m = uidRegex.find(line.trim()) ?: continue
            m.groupValues[2].toIntOrNull()?.let { uidToPkg[it] = m.groupValues[1] }
        }
        val computedDrain = Regex("""Computed drain:\s*([\d.]+)""")
            .find(statsOut)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
        val byPkg = mutableMapOf<String, Double>()
        val uidLine = Regex("""Uid\s+(?:u0a(\d+)|(\d+)):\s*([\d.]+)""")
        for (line in statsOut.lineSequence()) {
            val m = uidLine.find(line) ?: continue
            val uid = if (m.groupValues[1].isNotEmpty()) {
                10000 + (m.groupValues[1].toIntOrNull() ?: continue)
            } else {
                m.groupValues[2].toIntOrNull() ?: continue
            }
            val pkg = uidToPkg[uid] ?: continue
            byPkg[pkg] = (byPkg[pkg] ?: 0.0) + (m.groupValues[3].toDoubleOrNull() ?: 0.0)
        }
        val total = if (computedDrain > 0) computedDrain else byPkg.values.sum()
        val active = parsePackageList(shell("pm list packages -e --user 0").second)
        return byPkg.entries
            .filter { it.key in active }
            .map { (pkg, mAh) ->
                BatteryItem(
                    pkg = pkg,
                    name = appLabel(pkg),
                    mAh = mAh,
                    percent = if (total > 0) mAh / total * 100 else 0.0,
                    isProtected = pkg in DebloatData.BACKGROUND_PROTECTED_PACKAGES ||
                        pkg in DebloatData.VITAL_PACKAGES
                )
            }
            .sortedByDescending { it.mAh }
            .take(15)
    }

    private fun renderBattery(items: List<BatteryItem>) {
        batteryListView.removeAllViews()
        batteryChecks.clear()
        if (items.isEmpty()) {
            batterySummaryView.text = tr(
                "Sem dados estimados de consumo ainda. Carregue, use o celular e analise de novo.",
                "No estimated consumption data yet. Charge, use the phone and analyze again.")
            return
        }
        batterySummaryView.text = tr(
            "Maiores consumidores estimados (mAh desde a última carga). Marque para restringir em 2º plano:",
            "Biggest estimated consumers (mAh since last charge). Check to restrict in background:")
        for (item in items) {
            val check = CheckBox(this).apply {
                text = buildString {
                    append("${item.name} — ${item.mAh.toInt()} mAh")
                    append(String.format(Locale.US, " (%.1f%%)", item.percent))
                    if (item.isProtected) append(tr(" · 🔒 Protegido", " · 🔒 Protected"))
                    append("\n${item.pkg}")
                }
                textSize = 14f
                setTextColor(Color.parseColor(if (item.isProtected) "#6B7280" else "#D7DEE8"))
                setPadding(8, 14, 8, 14)
                isEnabled = !item.isProtected
                tag = if (item.isProtected) "protected" else "selectable"
            }
            batteryChecks[item.pkg] = check
            batteryListView.addView(check)
        }
    }

    private fun confirmRestrictBattery() {
        if (busy.get()) return
        val selected = batteryItems.filter {
            !it.isProtected && batteryChecks[it.pkg]?.isChecked == true
        }
        if (selected.isEmpty()) {
            Toast.makeText(
                this,
                tr("Marque pelo menos um app na lista de bateria (analise antes).",
                    "Check at least one app in the battery list (analyze first)."),
                Toast.LENGTH_LONG
            ).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(tr("🔋 Restringir ${selected.size} app(s)?", "🔋 Restrict ${selected.size} app(s)?"))
            .setMessage(
                tr("Restringe o 2º plano de: ", "Restricts background for: ") +
                    selected.joinToString(", ") { it.name } +
                    tr(".\n\nNotificações desses apps podem atrasar. Protegidos/vitais nunca são restringidos. " +
                        "Dá para desfazer com \"Restaurar tudo\".",
                        ".\n\nNotifications from these apps may be delayed. Protected/vital apps are never restricted. " +
                        "Undo anytime with \"Restore everything\".")
            )
            .setNegativeButton(tr("Cancelar", "Cancel"), null)
            .setPositiveButton(tr("Restringir", "Restrict")) { _, _ -> restrictBattery(selected) }
            .show()
    }

    private fun restrictBattery(selected: List<BatteryItem>) {
        if (busy.get()) return
        if (!shizukuGranted()) {
            log(tr("Ative o Shizuku e conceda a permissão antes de restringir.",
                "Enable Shizuku and grant permission before restricting."))
            refreshStatus()
            return
        }
        setBusy(true)
        Thread {
            try {
                var count = 0
                for (item in selected) {
                    if (item.pkg in DebloatData.BACKGROUND_PROTECTED_PACKAGES ||
                        item.pkg in DebloatData.VITAL_PACKAGES
                    ) {
                        log(tr("🔒 Protegido, não restringido: ", "🔒 Protected, not restricted: ") + item.pkg)
                        continue
                    }
                    shell("cmd appops set ${item.pkg} RUN_IN_BACKGROUND ignore")
                    shell("cmd appops set ${item.pkg} RUN_ANY_IN_BACKGROUND ignore")
                    count++
                    log(tr("🔋 Segundo plano restrito: ", "🔋 Background restricted: ") +
                        "${item.name} (${item.pkg})")
                }
                log(tr("✅ $count app(s) restringido(s) em 2º plano.",
                    "✅ $count app(s) restricted in background."))
                showCompletion(
                    tr("✅ Bateria: restrição aplicada!", "✅ Battery: restriction applied!"),
                    tr("$count app(s) com segundo plano restrito. Desfaça com \"Restaurar tudo\" se precisar.",
                        "$count app(s) restricted in background. Undo with \"Restore everything\" if needed.")
                )
            } catch (e: Exception) {
                log(tr("Erro ao restringir: ", "Error restricting: ") + e.message)
            } finally {
                setBusy(false)
            }
        }.start()
    }

    // ------------------------------------------------------------ Agendamento

    private fun refreshScheduleInfo() {
        if (!::scheduleInfoView.isInitialized) return
        scheduleInfoView.text = if (CacheSchedule.isEnabled(this)) {
            val fmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            tr("Ativo: próxima limpeza ~${fmt.format(Date(CacheSchedule.nextRunMillis()))} " +
                "(domingo 10h, horário aproximado). Exige o Shizuku ativo na hora; " +
                "se não estiver, você recebe um aviso e tenta na semana seguinte.",
                "On: next cleanup ~${fmt.format(Date(CacheSchedule.nextRunMillis()))} " +
                "(Sunday 10am, approximate). Requires Shizuku running at that time; " +
                "otherwise you get a warning and it retries next week.")
        } else {
            tr("Desligado. Ao ligar, limpa o cache de todos os apps todo domingo ~10h " +
                "(sem apagar dados/login) e avisa o espaço liberado.",
                "Off. When on, clears all app caches every Sunday ~10am " +
                "(data/logins kept) and reports the freed space.")
        }
    }

    private fun onScheduleToggled(checked: Boolean) {
        CacheSchedule.setEnabled(this, checked)
        refreshScheduleInfo()
        if (checked) {
            // Android 13+: pede permissão de notificação; se negar, o
            // agendamento continua (só sem avisos).
            if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission("android.permission.POST_NOTIFICATIONS") !=
                PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(
                    arrayOf("android.permission.POST_NOTIFICATIONS"),
                    NOTIFICATION_REQUEST_CODE
                )
            }
            log(tr("🗓 Limpeza semanal ligada (domingo ~10h). Lembre: o Shizuku precisa estar ativo na hora.",
                "🗓 Weekly cleanup on (Sunday ~10am). Remember: Shizuku must be running at that time."))
        } else {
            log(tr("🗓 Limpeza semanal desligada.", "🗓 Weekly cleanup off."))
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == NOTIFICATION_REQUEST_CODE &&
            grantResults.firstOrNull() != PackageManager.PERMISSION_GRANTED
        ) {
            log(tr("Sem permissão de notificação: a limpeza semanal roda, mas sem avisos.",
                "No notification permission: weekly cleanup still runs, just without alerts."))
            Toast.makeText(
                this,
                tr("Limpeza semanal ativa, mas sem avisos (notificações negadas).",
                    "Weekly cleanup active, but without alerts (notifications denied)."),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun guideText(): String = if (Lang.en) GUIDE_TEXT_EN else GUIDE_TEXT

    companion object {
        private const val REQUEST_CODE = 1001
        private const val NOTIFICATION_REQUEST_CODE = 1002
        private const val BACKUP_FILE = "backup_pacotes.txt"
        private const val REMOVED_FILE = "pacotes_removidos.txt"
        private const val GUIDE_TEXT =
            "Para otimizar sem PC, o DroidBoost usa o Shizuku (grátis, sem root):\n" +
                "1. Instale o Shizuku (botão abaixo).\n" +
                "2. No celular: Configurações → Opções do desenvolvedor → ative \"Depuração sem fio\".\n" +
                "   (Sem Opções do desenvolvedor? Configurações → Sobre o telefone → toque 7x em \"Número de compilação\".)\n" +
                "3. Abra o Shizuku → \"Iniciar via depuração sem fio\" → \"Parear\" e digite o código que aparece nas Opções do desenvolvedor → Depuração sem fio → \"Parear dispositivo com código\".\n" +
                "4. No Shizuku, toque em \"Iniciar\".\n" +
                "5. Volte aqui e toque em \"Pedir permissão ao Shizuku\".\n" +
                "Requer Android 11+. Ao reiniciar o celular, repita só o passo 4."
        private const val GUIDE_TEXT_EN =
            "To optimize without a PC, DroidBoost uses Shizuku (free, no root):\n" +
                "1. Install Shizuku (button below).\n" +
                "2. On the phone: Settings → Developer options → enable \"Wireless debugging\".\n" +
                "   (No Developer options? Settings → About phone → tap \"Build number\" 7 times.)\n" +
                "3. Open Shizuku → \"Start via wireless debugging\" → \"Pair\" and enter the code shown in Developer options → Wireless debugging → \"Pair device with pairing code\".\n" +
                "4. In Shizuku, tap \"Start\".\n" +
                "5. Come back here and tap \"Request Shizuku permission\".\n" +
                "Requires Android 11+. After restarting the phone, repeat only step 4."
    }
}
