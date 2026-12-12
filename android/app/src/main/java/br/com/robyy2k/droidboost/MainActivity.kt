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
                log("Permissão do Shizuku concedida ✔")
            } else {
                log("Permissão do Shizuku negada. Sem ela o DroidBoost não consegue otimizar.")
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

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
            setBackgroundColor(Color.parseColor("#0B0F14"))
        }

        fun text(txt: String, size: Float, color: String, bold: Boolean = false): TextView =
            TextView(this).apply {
                text = txt
                textSize = size
                setTextColor(Color.parseColor(color))
                if (bold) setTypeface(typeface, Typeface.BOLD)
                setPadding(0, 8, 0, 8)
            }

        fun button(label: String, primary: Boolean = false, onClick: () -> Unit): Button =
            Button(this).apply {
                text = label
                isAllCaps = false
                textSize = 16f
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor(if (primary) "#16A34A" else "#1F2937"))
                setPadding(24, 28, 24, 28)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = 16 }
                setOnClickListener { onClick() }
                actionButtons.add(this)
            }

        root.addView(text("⚡ DroidBoost", 28f, "#FFFFFF", bold = true))
        root.addView(
            text(
                "Otimizador Android 1-clique no próprio celular, sem PC e sem root (via Shizuku).",
                15f, "#9CA3AF"
            )
        )
        statusView = text("", 15f, "#E5E7EB")
        root.addView(statusView)

        guideView = text(GUIDE_TEXT, 14f, "#FBBF24")
        root.addView(guideView)

        root.addView(button("Abrir o app Shizuku") { openShizuku() })
        root.addView(button("Baixar o Shizuku (Play Store)") {
            openUrl("https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api")
        })
        root.addView(button("Pedir permissão ao Shizuku") { requestShizukuPermission() })

        root.addView(text("📱 Dados do celular", 18f, "#FFFFFF", bold = true))
        deviceView = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.parseColor("#E5E7EB"))
            setBackgroundColor(Color.parseColor("#111827"))
            setPadding(24, 24, 24, 24)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 8 }
        }
        root.addView(deviceView)
        root.addView(button("🔄 Atualizar dados") { refreshDeviceData() })

        aotCheck = CheckBox(this).apply {
            text = "Compilar apps principais (AOT) — demora alguns minutos"
            textSize = 15f
            setTextColor(Color.parseColor("#E5E7EB"))
            setPadding(0, 24, 0, 8)
        }
        root.addView(aotCheck)

        root.addView(button("🚀 Otimizar — modo Seguro", primary = true) { optimize(turbo = false) })
        root.addView(button("🔥 Otimizar — modo Turbo") { optimize(turbo = true) })
        root.addView(button("↩ Restaurar tudo") { restoreAll() })

        root.addView(text("🧹 Limpeza de Espaço", 18f, "#FFFFFF", bold = true))
        root.addView(
            text(
                "Lista os maiores apps e jogos (acima de 50 MB) para desinstalar e liberar espaço. " +
                    "Apps vitais e protegidos (bancos, mensageiros, autenticadores…) nunca são removidos.",
                14f, "#9CA3AF"
            )
        )
        root.addView(button("🔍 Analisar armazenamento") { analyzeStorage() })
        storageSummaryView = text("", 14f, "#E5E7EB")
        root.addView(storageSummaryView)
        storageListView = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(storageListView)
        root.addView(button("🗑 Desinstalar selecionados") { confirmUninstallSelected() })

        root.addView(text("Registro", 16f, "#FFFFFF", bold = true))
        logView = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.parseColor("#A7F3D0"))
            typeface = Typeface.MONOSPACE
            setPadding(16, 16, 16, 16)
        }
        logScroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#111827"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 700
            ).apply { topMargin = 8 }
            addView(logView)
        }
        root.addView(logScroll)

        setContentView(ScrollView(this).apply { addView(root) })
        log("Aparelho: ${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}")
        log("Marca detectada: ${brand.second}")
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
        local.append("Aparelho: ${Build.MANUFACTURER} ${Build.MODEL}\n")
        local.append("Marca detectada: ${brand.second}\n")
        local.append("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})\n")
        local.append("RAM: ${fmtMB(ramTotalMB - ramAvailMB)} usados de ${fmtMB(ramTotalMB)}")
        local.append(" · ${fmtMB(ramAvailMB)} disponíveis\n")
        local.append("Armazenamento: ${fmtGB(storageUsedGB)} usados de ${fmtGB(storageTotalGB)}")
        local.append(" ($storagePct%) · ${fmtGB(storageAvailGB)} livres")
        if (battLevel >= 0) {
            local.append("\nBateria: $battLevel%")
            if (battTemp >= 0) local.append(String.format(Locale.US, " · %.1f °C", battTemp))
        }
        if (!shizukuGranted()) {
            local.append("\n\nAtive o Shizuku para ver RAM livre/swap, RAM Plus, escala de animação,")
            local.append(" contagem de pacotes, usuários e bloatware detectado.")
            deviceView.text = local.toString()
            return
        }
        deviceView.text = local.toString() + "\n\nCarregando detalhes via Shizuku…"
        if (!dataLoading.compareAndSet(false, true)) return
        Thread {
            try {
                val extra = collectShellDeviceData()
                runOnUiThread { deviceView.text = local.toString() + extra }
            } catch (e: Exception) {
                runOnUiThread { deviceView.text = local.toString() + "\n\nDetalhes indisponíveis: ${e.message}" }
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
        if (ramFree > 0) sb.append("\nRAM livre: ${fmtMB(ramFree)}")
        if (swapTotal > 0) {
            sb.append("\nSwap: ${fmtMB(swapTotal - swapFree)} usados de ${fmtMB(swapTotal)}")
        }
        val dfCols = dfOut.trim().lines().lastOrNull()?.trim()?.split(Regex("\\s+")).orEmpty()
        if (dfCols.size >= 5) {
            val totalGB = (dfCols[1].toDoubleOrNull() ?: 0.0) / (1024 * 1024)
            val usedGB = (dfCols[2].toDoubleOrNull() ?: 0.0) / (1024 * 1024)
            val availGB = (dfCols[3].toDoubleOrNull() ?: 0.0) / (1024 * 1024)
            sb.append("\nArmazenamento (/data): ${fmtGB(usedGB)} de ${fmtGB(totalGB)}")
            sb.append(" (${dfCols[4]}) · ${fmtGB(availGB)} livres")
        }
        Regex("temperature:\\s*(\\d+)").find(batteryOut)?.let {
            val tempC = (it.groupValues[1].toDoubleOrNull() ?: 0.0) / 10.0
            sb.append(String.format(Locale.US, "\nTemperatura da bateria: %.1f °C", tempC))
        }
        val anim = animScale.trim().let { if (it.isEmpty() || it == "null") "1.0" else it }
        sb.append("\nEscala de animação: ${anim}x")
        val ramPlusClean = ramPlus.trim()
        if (ramPlusClean.matches(Regex("\\d+"))) {
            sb.append("\nRAM Plus (expansão): ${fmtMB(ramPlusClean.toDouble())}")
        }
        sb.append("\nPacotes: ${active.size} ativos · ${disabled.size} desativados · ${thirdParty.size} de terceiros")
        val secondaryUsers = Regex("UserInfo\\{(\\d+):([^:}]+):").findAll(usersOut)
            .map { it.groupValues[1].toInt() to it.groupValues[2] }
            .filter { it.first != 0 }.toList()
        if (secondaryUsers.isNotEmpty()) {
            sb.append("\nUsuários secundários: " +
                secondaryUsers.joinToString(", ") { "${it.second} (${it.first})" })
        }
        val detectedDebloat = DebloatData.DEBLOAT_DATABASE.count { entry ->
            entry.pkg in active && entry.pkg !in DebloatData.VITAL_PACKAGES &&
                (entry.brand == "all" || entry.brand == brand.first)
        }
        val detectedBg = DebloatData.BACKGROUND_RESTRICT_CANDIDATES.keys.count { pkg ->
            pkg in active && pkg !in DebloatData.BACKGROUND_PROTECTED_PACKAGES
        }
        sb.append("\nBloatware detectado: $detectedDebloat apps · candidatos a restrição em 2º plano: $detectedBg")
        val stamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        sb.append("\nAtualizado às $stamp")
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
            log("Ative o Shizuku e conceda a permissão para analisar o armazenamento.")
            refreshStatus()
            return
        }
        setBusy(true)
        Thread {
            try {
                log("\n=== Analisando armazenamento (dumpsys diskstats)… ===")
                val items = collectStorageHogs()
                storageItems = items
                runOnUiThread { renderStorageList(items) }
                val totalMB = items.sumOf { it.totalMB }
                log("Análise pronta: ${items.size} apps grandes somando ${fmtMB(totalMB)}.")
            } catch (e: Exception) {
                log("Erro ao analisar armazenamento: ${e.message}")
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
            storageSummaryView.text = "Nenhum app grande (acima de 50 MB) encontrado. 🎉"
            return
        }
        val totalMB = items.sumOf { it.totalMB }
        storageSummaryView.text =
            "${items.size} maiores apps somando ${fmtMB(totalMB)}. Marque os que quer desinstalar:"
        for (item in items) {
            val badges = buildString {
                if (item.isDisabled) append(" · 🚫 Desativado")
                if (item.isProtected) append(" · 🔒 Protegido")
            }
            val check = CheckBox(this).apply {
                text = "${item.label} — ${fmtMB(item.totalMB)}$badges\n" +
                    "${item.pkg}\nApp ${fmtMB(item.appMB)} · Dados/cache ${fmtMB(item.dataMB)}"
                textSize = 14f
                setTextColor(Color.parseColor(if (item.isProtected) "#6B7280" else "#E5E7EB"))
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
                "Marque pelo menos um app na lista (analise o armazenamento antes).",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val totalMB = selected.sumOf { it.totalMB }
        val names = selected.take(10).joinToString("\n") { "• ${it.label} (${fmtMB(it.totalMB)})" }
        val extra = if (selected.size > 10) "\n… e mais ${selected.size - 10} apps" else ""
        AlertDialog.Builder(this)
            .setTitle("🗑 Desinstalar ${selected.size} app(s)?")
            .setMessage(
                "Isso desinstala os apps selecionados e apaga os dados deles, " +
                    "liberando cerca de ${fmtMB(totalMB)}.\n\n$names$extra\n\n" +
                    "Apps vitais/protegidos nunca são removidos. Essa ação não tem desfazer " +
                    "para apps de terceiros (seria preciso reinstalar pela loja)."
            )
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Desinstalar") { _, _ -> uninstallSelected(selected) }
            .show()
    }

    private fun uninstallSelected(selected: List<StorageItem>) {
        if (busy.get()) return
        if (!shizukuGranted()) {
            log("Ative o Shizuku e conceda a permissão antes de desinstalar.")
            refreshStatus()
            return
        }
        setBusy(true)
        Thread {
            var removed = 0
            var failed = 0
            var freedMB = 0.0
            try {
                log("\n=== Limpeza de Espaço: desinstalando ${selected.size} app(s) ===")
                for (item in selected) {
                    if (item.pkg in DebloatData.VITAL_PACKAGES || item.isProtected) {
                        failed++
                        log("🔒 Bloqueado por segurança: ${item.pkg}")
                        continue
                    }
                    shell("pm clear --user 0 ${item.pkg}")
                    val (code, out) = shell("pm uninstall ${item.pkg}")
                    if (code == 0 && out.contains("Success")) {
                        removed++
                        freedMB += item.totalMB
                        log("🗑 Desinstalado: ${item.label} (${item.pkg}) — ${fmtMB(item.totalMB)}")
                    } else {
                        val (code2, out2) = shell("pm uninstall --user 0 ${item.pkg}")
                        if (code2 == 0 && out2.contains("Success")) {
                            removed++
                            freedMB += item.totalMB
                            log("🗑 Removido p/ usuário 0: ${item.label} (${item.pkg}) — ${fmtMB(item.totalMB)}")
                        } else {
                            failed++
                            log("⚠ Não foi possível remover ${item.pkg}: ${out2.ifEmpty { out }}")
                        }
                    }
                }
                log("✅ Limpeza concluída: $removed removidos, $failed falhas, ~${fmtMB(freedMB)} liberados.")
                // Reanalisa a lista e atualiza o painel antes do aviso final
                val items = collectStorageHogs()
                storageItems = items
                runOnUiThread { renderStorageList(items) }
                refreshDeviceData()
                showCompletion(
                    "✅ Limpeza concluída!",
                    "$removed app(s) desinstalado(s) e cerca de ${fmtMB(freedMB)} liberados." +
                        if (failed > 0) "\n$failed app(s) não puderam ser removidos (veja o Registro)." else ""
                )
            } catch (e: Exception) {
                log("Erro inesperado na limpeza: ${e.message}")
                showCompletion("⚠ Limpeza interrompida", "Algo deu errado: ${e.message}\nVeja o Registro para detalhes.")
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
                "Shizuku: ❌ não está ativo (instale e ative — guia abaixo)" to true
            !shizukuGranted() ->
                "Shizuku: ⚠ ativo, mas sem permissão para o DroidBoost" to false
            else ->
                "Shizuku: ✅ ativo e autorizado — pronto para otimizar" to false
        }
        statusView.text = "Marca: ${brand.second}\n$status"
        guideView.visibility = if (showGuide) View.VISIBLE else View.GONE
    }

    private fun openShizuku() {
        val intent = packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
        if (intent != null) {
            startActivity(intent)
        } else {
            log("Shizuku não instalado — abrindo a Play Store…")
            openUrl("https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api")
        }
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            log("Não foi possível abrir: $url")
        }
    }

    private fun requestShizukuPermission() {
        if (!shizukuRunning()) {
            log("Shizuku não está ativo. Siga o guia para ativar primeiro.")
            refreshStatus()
            return
        }
        if (shizukuGranted()) {
            log("Permissão já concedida ✔")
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
            log("Falha ao conectar no Shizuku: ${e.message}")
            null
        }
    }

    /** Executa comando shell; retorna (exitCode, saída). */
    private fun shell(command: String): Pair<Int, String> {
        val service = ensureShell() ?: return -1 to "Shizuku indisponível"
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

    private fun optimize(turbo: Boolean) {
        if (busy.get()) return
        if (!shizukuGranted()) {
            log("Ative o Shizuku e conceda a permissão antes de otimizar.")
            refreshStatus()
            return
        }
        setBusy(true)
        Thread {
            try {
                runOptimize(turbo)
            } catch (e: Exception) {
                log("Erro inesperado: ${e.message}")
            } finally {
                setBusy(false)
                runOnUiThread { refreshStatus() }
            }
        }.start()
    }

    private fun runOptimize(turbo: Boolean) {
        val modeName = if (turbo) "Turbo" else "Seguro"
        log("\n=== Otimização modo $modeName (${brand.second}) ===")
        val installed = installedPackages()
        if (installed.isEmpty()) {
            log("Não consegui listar os pacotes. O Shizuku está autorizado?")
            return
        }

        // Backup antes de qualquer mudança
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        File(filesDir, BACKUP_FILE).writeText(
            "# DroidBoost backup $stamp\n" + installed.sorted().joinToString("\n")
        )
        log("Backup salvo: ${installed.size} pacotes ativos registrados.")

        // 1) Debloat por marca (nunca pacotes vitais)
        val targets = DebloatData.DEBLOAT_DATABASE.filter { entry ->
            (entry.brand == "all" || entry.brand == brand.first) &&
                (turbo || entry.tier == "safe") &&
                entry.pkg in installed &&
                entry.pkg !in DebloatData.VITAL_PACKAGES
        }
        var removed = 0
        var disabled = 0
        var failed = 0
        val removedNow = mutableListOf<String>()
        for (entry in targets) {
            val (code, out) = shell("pm uninstall -k --user 0 ${entry.pkg}")
            if (code == 0 && out.contains("Success")) {
                removed++
                removedNow.add(entry.pkg)
                log("🗑 Removido: ${entry.name} (${entry.pkg})")
            } else {
                val (code2, out2) = shell("pm disable-user --user 0 ${entry.pkg}")
                if (code2 == 0 && out2.contains("disabled")) {
                    disabled++
                    removedNow.add(entry.pkg)
                    log("🚫 Desativado: ${entry.name} (${entry.pkg})")
                } else {
                    failed++
                    log("⚠ Não foi possível remover ${entry.pkg}: ${out.ifEmpty { out2 }}")
                }
            }
        }
        if (removedNow.isNotEmpty()) {
            File(filesDir, REMOVED_FILE).appendText(removedNow.joinToString("\n") + "\n")
        }
        log("Debloat: $removed removidos, $disabled desativados, $failed falhas (de ${targets.size} candidatos).")

        // 2) Animações 0.5x + sem desfoque de janela
        shell("settings put global window_animation_scale 0.5")
        shell("settings put global transition_animation_scale 0.5")
        shell("settings put global animator_duration_scale 0.5")
        shell("settings put global disable_window_blurs 1")
        log("Animações em 0.5x e desfoques de janela desativados ✔")

        // 3) Restrição de segundo plano (só candidatos, nunca protegidos)
        var restricted = 0
        for ((pkg, name) in DebloatData.BACKGROUND_RESTRICT_CANDIDATES) {
            if (pkg in installed && pkg !in DebloatData.BACKGROUND_PROTECTED_PACKAGES) {
                shell("cmd appops set $pkg RUN_IN_BACKGROUND ignore")
                shell("cmd appops set $pkg RUN_ANY_IN_BACKGROUND ignore")
                restricted++
                log("🔋 Segundo plano restrito: $name")
            }
        }
        log("Apps com segundo plano restrito: $restricted")

        // 4) Compilação AOT (opcional)
        if (aotCheck.isChecked) {
            val toCompile = (DebloatData.CORE_APPS_TO_COMPILE[brand.first].orEmpty() +
                DebloatData.COMMON_USER_APPS_TO_COMPILE)
                .filter { it in installed }
            log("Compilando ${toCompile.size} apps (speed-profile)… pode demorar.")
            for (pkg in toCompile) {
                val (code, _) = shell("cmd package compile -m speed-profile -f $pkg")
                log(if (code == 0) "⚙ Compilado: $pkg" else "⚠ Falha ao compilar: $pkg")
            }
            for (cam in DebloatData.CAMERA_PACKAGES[brand.first].orEmpty()) {
                if (cam in installed) {
                    val (code, _) = shell("cmd package compile -m speed -f $cam")
                    log(if (code == 0) "📷 Câmera compilada (speed): $cam" else "⚠ Falha na câmera: $cam")
                }
            }
        }

        // 5) Limpeza de cache de todos os apps (não apaga dados nem login)
        log("🧹 Limpando cache de todos os apps…")
        val freeBeforeMB = freeStorageMB()
        shell("pm trim-caches 999999999999")
        val freeAfterMB = freeStorageMB()
        val cacheFreedMB = maxOf(0.0, freeAfterMB - freeBeforeMB)
        log(
            if (cacheFreedMB >= 1) "Cache limpo: ~${fmtMB(cacheFreedMB)} de espaço livre a mais ✔"
            else "Cache de todos os apps limpo ✔ (sem ganho mensurável de espaço livre)"
        )

        log("\n✅ Otimização $modeName concluída!")
        log("Resumo: $removed removidos · $disabled desativados · $restricted restritos em 2º plano · cache liberado ~${fmtMB(cacheFreedMB)}.")
        log("Para desfazer: toque em \"Restaurar tudo\". Reiniciar o celular é recomendado.")
        refreshDeviceData()
        showCompletion(
            "✅ Otimização $modeName concluída!",
            "$removed app(s) removido(s), $disabled desativado(s), $restricted com segundo plano restrito " +
                "e cache de todos os apps limpo (~${fmtMB(cacheFreedMB)} liberados)." +
                if (failed > 0) "\n$failed item(ns) não puderam ser removidos." else "" +
                "\n\nPara desfazer: toque em \"Restaurar tudo\". Reiniciar o celular é recomendado."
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
            log("Ative o Shizuku e conceda a permissão antes de restaurar.")
            refreshStatus()
            return
        }
        setBusy(true)
        Thread {
            try {
                log("\n=== Restaurando tudo ===")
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
                        log("↩ Restaurado: $pkg")
                    } else {
                        log("⚠ Não foi possível restaurar $pkg: $out")
                    }
                }
                shell("settings put global window_animation_scale 1.0")
                shell("settings put global transition_animation_scale 1.0")
                shell("settings put global animator_duration_scale 1.0")
                shell("settings delete global disable_window_blurs")
                val installed = installedPackages()
                for (pkg in DebloatData.BACKGROUND_RESTRICT_CANDIDATES.keys) {
                    if (pkg in installed) {
                        shell("cmd appops set $pkg RUN_IN_BACKGROUND allow")
                        shell("cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow")
                    }
                }
                if (removedFile.exists()) removedFile.delete()
                log("✅ Restauração concluída: $restored pacotes de volta, animações e segundo plano normalizados.")
                refreshDeviceData()
                showCompletion(
                    "✅ Restauração concluída!",
                    "$restored pacote(s) de volta, animações e segundo plano normalizados."
                )
            } catch (e: Exception) {
                log("Erro inesperado: ${e.message}")
            } finally {
                setBusy(false)
                runOnUiThread { refreshStatus() }
            }
        }.start()
    }

    companion object {
        private const val REQUEST_CODE = 1001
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
    }
}
