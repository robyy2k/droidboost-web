package br.com.robyy2k.droidboost

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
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
    private val actionButtons = mutableListOf<Button>()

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
    }

    private fun log(msg: String) {
        runOnUiThread {
            logView.append("$msg\n")
            logScroll.post { logScroll.fullScroll(View.FOCUS_DOWN) }
        }
    }

    private fun setBusy(value: Boolean) {
        busy.set(value)
        runOnUiThread { actionButtons.forEach { it.isEnabled = !value } }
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

        log("\n✅ Otimização $modeName concluída!")
        log("Resumo: $removed removidos · $disabled desativados · $restricted restritos em 2º plano.")
        log("Para desfazer: toque em \"Restaurar tudo\". Reiniciar o celular é recomendado.")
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
