package br.com.robyy2k.droidboost

// GERADO AUTOMATICAMENTE por android/tools/generate_data.py a partir de
// src/data/debloatDb.ts — não edite na mão; rode o script para atualizar.

object DebloatData {
    data class Entry(
        val pkg: String,
        val name: String,
        val brand: String,
        val category: String,
        val tier: String,
        val description: String
    )

    val VITAL_PACKAGES: Set<String> = setOf(
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.phone",
        "com.android.server.telecom",
        "com.android.providers.telephony",
        "com.android.providers.contacts",
        "com.android.providers.settings",
        "com.android.providers.media",
        "com.android.providers.media.module",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.android.vending",
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.google.android.webview",
        "com.sec.android.app.launcher",
        "com.miui.home",
        "com.mi.android.globallauncher",
        "com.motorola.launcher3",
        "com.android.launcher3",
        "com.oppo.launcher",
        "com.google.android.apps.nexuslauncher",
        "com.samsung.android.incallui",
        "com.samsung.android.dialer",
        "com.samsung.android.honeyboard",
        "com.google.android.inputmethod.latin",
        "com.android.inputmethod.latin",
        "com.google.android.dialer",
        "com.samsung.android.authfw",
        "com.samsung.android.biometrics.app.setting",
        "com.miui.securitycenter"
    )

    val BACKGROUND_PROTECTED_PACKAGES: Set<String> = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "com.google.android.gm",
        "com.microsoft.office.outlook",
        "com.discord",
        "com.tencent.mm",
        "com.ubercab",
        "com.taxis99",
        "br.com.ifood.driver.app",
        "com.nu.production",
        "com.bradesco",
        "com.santander.app",
        "com.itau",
        "br.com.bb.android",
        "br.gov.caixa.superapp",
        "br.gov.caixa.tem",
        "br.gov.meugovbr",
        "com.picpay",
        "com.mercadopago.wallet",
        "com.intermedium",
        "com.c6bank.app",
        "com.samsung.android.spay",
        "com.google.android.apps.walletnfcrel",
        "com.google.android.apps.authenticator2",
        "com.azure.authenticator",
        "com.authy.authy",
        "ch.protonvpn.android",
        "com.tailscale.ipn"
    )

    val BACKGROUND_RESTRICT_CANDIDATES: Map<String, String> = mapOf(
        "com.shopee.br" to "Shopee",
        "com.mercadolibre" to "Mercado Livre",
        "com.amazon.mShop.android.shopping" to "Amazon Shopping",
        "com.amazon.dee.app" to "Amazon Alexa",
        "com.schibsted.bomnegocio.androidApp" to "OLX",
        "com.einnovation.temu" to "Temu",
        "com.zzkko" to "SHEIN",
        "com.alibaba.aliexpresshd" to "AliExpress",
        "com.magazineluiza.mlapp" to "Magalu",
        "br.com.brainweb.ifood" to "iFood",
        "com.mcdo.mcdonalds" to "McDonald’s",
        "burgerking.com.br.appandroid" to "Burger King",
        "br.com.voceqpad.giraffas" to "Giraffas",
        "com.zhiliaoapp.musically" to "TikTok",
        "com.ss.android.ugc.trill" to "TikTok",
        "com.instagram.android" to "Instagram",
        "com.instagram.barcelona" to "Threads",
        "com.facebook.katana" to "Facebook",
        "com.twitter.android" to "X (Twitter)",
        "com.pinterest" to "Pinterest",
        "com.kwai.video" to "Kwai",
        "com.snapchat.android" to "Snapchat",
        "io.faceapp" to "FaceApp",
        "com.crunchyroll.crunchyroid" to "Crunchyroll",
        "com.netflix.mediaclient" to "Netflix",
        "com.amazon.avod.thirdpartyclient" to "Prime Video",
        "com.disney.disneyplus" to "Disney+",
        "com.sofascore.results" to "Sofascore",
        "com.roblox.client" to "Roblox",
        "com.supercell.clashroyale" to "Clash Royale"
    )

    val DEBLOAT_DATABASE: List<Entry> = listOf(
        Entry("com.facebook.appmanager", "Meta App Manager", "all", "partner", "safe", "Serviço pré-instalado da Meta que atualiza apps em segundo plano."),
        Entry("com.facebook.services", "Meta Services", "all", "partner", "safe", "Serviço auxiliar em segundo plano do ecossistema Meta."),
        Entry("com.facebook.system", "Meta App Installer", "all", "partner", "safe", "Instalador silencioso pré-carregado da Meta."),
        Entry("com.google.android.feedback", "Google Feedback", "all", "telemetry", "safe", "Agente de envio de relatórios de feedback ao Google."),
        Entry("com.google.android.partnersetup", "Google Partner Setup", "all", "telemetry", "safe", "Configuração de parceiros de operadora/fabricante."),
        Entry("com.google.android.printservice.recommendation", "Recomendação de Impressoras", "all", "bloatware", "safe", "Serviço de busca por impressoras na rede em segundo plano."),
        Entry("com.android.dreams.basic", "Protetor de Tela Básico", "all", "bloatware", "safe", "Protetor de tela legado do Android."),
        Entry("com.android.dreams.phototable", "Protetor de Tela Fotos", "all", "bloatware", "safe", "Protetor de tela de galeria legado."),
        Entry("com.dti.samsung", "Digital Turbine (AppCloud)", "all", "partner", "safe", "Instalador de apps patrocinados de operadoras/parceiros."),
        Entry("com.aura.oobe.samsung", "AppCloud / Aura", "all", "partner", "safe", "Sugestão e instalação de apps promocionais."),
        Entry("com.samsung.android.dqagent", "Device Quality Agent", "samsung", "telemetry", "safe", "Coleta e envio de telemetria de uso para a Samsung."),
        Entry("com.sec.android.diagmonagent", "DiagMonAgent", "samsung", "telemetry", "safe", "Serviço de envio de logs e diagnósticos da Samsung."),
        Entry("com.samsung.android.knox.analytics.uploader", "Knox Analytics Uploader", "samsung", "telemetry", "safe", "Telemetria do Knox rodando em segundo plano (consome ~40 MB RAM)."),
        Entry("com.samsung.android.rubin.app", "Customization Service", "samsung", "telemetry", "safe", "Monitoramento contínuo de hábitos para personalização."),
        Entry("com.samsung.android.da.daagent", "Diagnostic Agent", "samsung", "telemetry", "safe", "Agente auxiliar de diagnóstico da Samsung."),
        Entry("com.samsung.android.beaconmanager", "Beacon Manager", "samsung", "telemetry", "safe", "Varredura contínua de beacons Bluetooth próximos."),
        Entry("com.samsung.slsi.telephony.silentlogging", "Silent Logging (Modem)", "samsung", "telemetry", "safe", "Registro silencioso de logs de telefonia Exynos."),
        Entry("com.sec.imslogger", "IMS Logger", "samsung", "telemetry", "safe", "Registro de logs de rede IMS/VoLTE."),
        Entry("com.samsung.gpuwatchapp", "GPUWatch", "samsung", "telemetry", "safe", "Monitor de GPU para desenvolvedores (~55 MB RAM)."),
        Entry("com.samsung.storyservice", "Samsung Story Service", "samsung", "bloatware", "safe", "Cria histórias automáticas na Galeria consumindo CPU/RAM em 2º plano."),
        Entry("com.samsung.android.smartswitchassistant", "Smart Switch Assistant", "samsung", "bloatware", "safe", "Assistente de migração de dados (útil só na troca de celular)."),
        Entry("com.sec.android.easyMover.Agent", "Smart Switch Agent", "samsung", "bloatware", "safe", "Serviço em segundo plano do Smart Switch."),
        Entry("com.sidia.suframa.notification", "Notificação Suframa", "samsung", "bloatware", "safe", "Aviso legal da Zona Franca de Manaus."),
        Entry("com.sec.android.usermanual", "Manual do Usuário", "samsung", "bloatware", "safe", "Atalho do manual de instruções da Samsung."),
        Entry("com.samsung.android.voc", "Samsung Members", "samsung", "bloatware", "safe", "App de comunidade e suporte da Samsung."),
        Entry("com.samsung.android.app.spage", "Samsung Free", "samsung", "bloatware", "safe", "Feed pesado de notícias/jogos na tela inicial."),
        Entry("com.samsung.sree", "Samsung Global Goals", "samsung", "bloatware", "safe", "App promocional pré-instalado com anúncios na tela de bloqueio."),
        Entry("com.snap.camerakit.plugin.v1", "Snapchat Camera Kit", "samsung", "partner", "safe", "Plugin de filtros Snapchat embutido na câmera Samsung."),
        Entry("com.sec.spp.push", "Samsung Push Service", "samsung", "telemetry", "turbo", "Notificações push da Galaxy Store e serviços Samsung."),
        Entry("com.samsung.android.game.gos", "Game Optimizing Service (GOS)", "samsung", "gaming_ar", "turbo", "Serviço que aplica throttling agressivo em jogos e apps."),
        Entry("com.samsung.android.game.gamehome", "Gaming Hub", "samsung", "gaming_ar", "turbo", "Hub de jogos da Samsung em segundo plano."),
        Entry("com.samsung.android.game.gametools", "Game Booster / Tools", "samsung", "gaming_ar", "turbo", "Overlay de ferramentas durante jogos."),
        Entry("com.samsung.android.game.honeyplayplus", "Instant Plays", "samsung", "gaming_ar", "turbo", "Jogos instantâneos pré-instalados no Gaming Hub."),
        Entry("com.samsung.android.aremoji", "AR Emoji", "samsung", "gaming_ar", "turbo", "Recursos de avatares em Realidade Aumentada."),
        Entry("com.samsung.android.aremojieditor", "AR Emoji Editor", "samsung", "gaming_ar", "turbo", "Editor de avatares AR Emoji."),
        Entry("com.sec.android.mimage.avatarstickers", "AR Emoji Stickers", "samsung", "gaming_ar", "turbo", "Pacote de figurinhas AR."),
        Entry("com.samsung.android.stickercenter", "Sticker Center", "samsung", "gaming_ar", "turbo", "Central de adesivos da câmera/galeria."),
        Entry("com.samsung.android.arzone", "AR Zone", "samsung", "gaming_ar", "turbo", "Central de recursos de Realidade Aumentada."),
        Entry("com.sec.android.app.kidshome", "Samsung Kids", "samsung", "bloatware", "turbo", "Modo infantil pré-instalado."),
        Entry("com.samsung.android.kidsinstaller", "Samsung Kids Installer", "samsung", "bloatware", "turbo", "Instalador do modo infantil."),
        Entry("com.samsung.android.dynamiclock", "Papel de Parede Dinâmico", "samsung", "bloatware", "turbo", "Serviço de troca automática de imagens na tela de bloqueio."),
        Entry("com.samsung.android.bixby.agent", "Bixby Voice", "samsung", "bloatware", "turbo", "Assistente de voz Bixby."),
        Entry("com.samsung.android.bixby.wakeup", "Bixby Wakeup", "samsung", "bloatware", "turbo", "Escuta contínua de microfone para ativar a Bixby."),
        Entry("com.miui.msa.global", "MSA (MIUI System Ads)", "xiaomi", "telemetry", "safe", "Serviço oficial de exibição de anúncios na MIUI / HyperOS."),
        Entry("com.miui.analytics", "MIUI Analytics", "xiaomi", "telemetry", "safe", "Coleta e envio contínuo de telemetria para a Xiaomi."),
        Entry("com.miui.daemon", "MIUI Daemon", "xiaomi", "telemetry", "safe", "Serviço de diagnóstico e rastreamento em segundo plano."),
        Entry("com.miui.miservice", "Serviços e Feedback Xiaomi", "xiaomi", "telemetry", "safe", "Envio de relatórios de uso e feedback."),
        Entry("com.miui.bugreport", "MIUI Bug Report", "xiaomi", "telemetry", "safe", "Coleta de relatórios de erro do sistema."),
        Entry("com.miui.hybrid", "Quick Apps (Hybrid)", "xiaomi", "bloatware", "safe", "Motor de aplicativos instantâneos e anúncios."),
        Entry("com.miui.hybrid.accessory", "Quick Apps Accessory", "xiaomi", "bloatware", "safe", "Complemento do Quick Apps."),
        Entry("com.xiaomi.mipicks", "GetApps (Loja Xiaomi)", "xiaomi", "bloatware", "safe", "Loja alternativa da Xiaomi que envia notificações e atualiza em 2º plano."),
        Entry("com.miui.android.fashiongallery", "Carrossel de Planos de Fundo", "xiaomi", "bloatware", "safe", "Exibe anúncios e notícias na tela de bloqueio consumindo RAM."),
        Entry("com.miui.yellowpage", "Páginas Amarelas MIUI", "xiaomi", "bloatware", "safe", "Diretório comercial legado da MIUI."),
        Entry("com.xiaomi.glgm", "Game Center Xiaomi", "xiaomi", "gaming_ar", "turbo", "Central de jogos com anúncios."),
        Entry("com.xiaomi.joyose", "Joyose (Throttling/Jogos)", "xiaomi", "gaming_ar", "turbo", "Serviço da Xiaomi que limita desempenho e exibe promoções em jogos."),
        Entry("com.miui.videoplayer", "Mi Video", "xiaomi", "bloatware", "turbo", "Player de vídeo com feed de anúncios em segundo plano."),
        Entry("com.miui.player", "Mi Music", "xiaomi", "bloatware", "turbo", "Player de música nativo com anúncios."),
        Entry("com.motorola.brapps", "Moto Apps Brasil (Parceiros)", "motorola", "partner", "safe", "Instalador de apps patrocinados da Motorola no Brasil."),
        Entry("com.motorola.ccc.notification", "Notificações Motorola", "motorola", "telemetry", "safe", "Notificações promocionais e pesquisas da Motorola."),
        Entry("com.motorola.ccc.devicemanagement", "Device Management Motorola", "motorola", "telemetry", "safe", "Telemetria e gerenciamento remoto de operadora."),
        Entry("com.motorola.genie", "Ajuda do Dispositivo (Moto Help)", "motorola", "bloatware", "safe", "App de suporte e diagnóstico em segundo plano."),
        Entry("com.motorola.demo", "Moto Demo", "motorola", "bloatware", "safe", "Modo demonstração de loja."),
        Entry("com.lenovo.lsf.user", "Lenovo ID / Telemetry", "motorola", "telemetry", "safe", "Serviço de conta/telemetria Lenovo."),
        Entry("com.inmobi.installer", "InMobi / App Selector", "motorola", "partner", "safe", "Instalador de anúncios e jogos sugeridos (Live Lock Screen)."),
        Entry("com.motorola.gamemode", "Moto Gametime", "motorola", "gaming_ar", "turbo", "Overlay de jogos da Motorola."),
        Entry("com.motorola.livewallpaper3", "Papel de Parede Animado Moto", "motorola", "bloatware", "turbo", "Consome RAM/GPU com planos de fundo animados."),
        Entry("com.heytap.market", "App Market (HeyTap)", "oppo_realme", "bloatware", "safe", "Loja de apps alternativa com notificações frequentes."),
        Entry("com.heytap.pictorial", "Revista da Tela de Bloqueio", "oppo_realme", "bloatware", "safe", "Carrossel de imagens e anúncios na tela de bloqueio."),
        Entry("com.heytap.browser", "Navegador HeyTap", "oppo_realme", "bloatware", "safe", "Navegador pré-instalado pesado com feed de notícias."),
        Entry("com.nearme.gamecenter", "Game Center", "oppo_realme", "gaming_ar", "turbo", "Central de jogos com promoções."),
        Entry("com.oplus.crashbox", "Oplus CrashBox", "oppo_realme", "telemetry", "safe", "Coleta de dumps e telemetria em segundo plano."),
        Entry("com.oplus.logkit", "Oplus LogKit", "oppo_realme", "telemetry", "safe", "Ferramenta de logs de sistema."),
        Entry("com.finshell.wallet", "FinShell Pay", "oppo_realme", "partner", "safe", "Carteira promocional pré-instalada.")
    )

    val CAMERA_PACKAGES: Map<String, List<String>> = mapOf(
        "samsung" to listOf("com.sec.android.app.camera"),
        "xiaomi" to listOf("com.android.camera"),
        "motorola" to listOf("com.motorola.camera3", "com.motorola.camera2"),
        "oppo_realme" to listOf("com.oplus.camera", "com.oppo.camera"),
        "google" to listOf("com.google.android.GoogleCamera"),
        "generic" to listOf("com.android.camera2", "com.android.camera")
    )

    val CORE_APPS_TO_COMPILE: Map<String, List<String>> = mapOf(
        "samsung" to listOf("com.sec.android.app.launcher", "com.android.systemui", "com.samsung.android.honeyboard", "com.sec.android.gallery3d", "com.android.settings"),
        "xiaomi" to listOf("com.miui.home", "com.mi.android.globallauncher", "com.android.systemui", "com.google.android.inputmethod.latin", "com.miui.gallery", "com.android.settings"),
        "motorola" to listOf("com.motorola.launcher3", "com.android.systemui", "com.google.android.inputmethod.latin", "com.android.settings"),
        "oppo_realme" to listOf("com.oppo.launcher", "com.android.systemui", "com.google.android.inputmethod.latin", "com.android.settings"),
        "google" to listOf("com.google.android.apps.nexuslauncher", "com.android.systemui", "com.google.android.inputmethod.latin", "com.android.settings"),
        "generic" to listOf("com.android.launcher3", "com.android.systemui", "com.google.android.inputmethod.latin", "com.android.settings")
    )

    val COMMON_USER_APPS_TO_COMPILE: List<String> = listOf(
        "com.whatsapp", "com.brave.browser", "com.android.chrome", "com.spotify.music", "com.google.android.gm", "org.telegram.messenger", "net.sourceforge.opencamera"
    )

    fun detectBrand(manufacturer: String, brand: String): Pair<String, String> {
        val m = "$manufacturer $brand".lowercase()
        return when {
            m.contains("samsung") -> "samsung" to "Samsung (One UI)"
            m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") ->
                "xiaomi" to "Xiaomi / Redmi / POCO"
            m.contains("motorola") || m.contains("moto") -> "motorola" to "Motorola"
            m.contains("realme") || m.contains("oppo") || m.contains("oneplus") ->
                "oppo_realme" to "Realme / OPPO / OnePlus"
            m.contains("google") || m.contains("pixel") -> "google" to "Google Pixel"
            else -> "generic" to manufacturer.ifEmpty { "Android" }
        }
    }
}
