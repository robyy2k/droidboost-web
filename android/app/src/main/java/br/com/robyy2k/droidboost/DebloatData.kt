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
        val description: String,
        val riskLevel: String = "",
        val riskNote: String = "",
        val riskNoteEn: String = ""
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

    val GAME_MEDIA_PACKAGES: Set<String> = setOf(
        "com.roblox.client",
        "com.supercell.clashroyale",
        "com.crunchyroll.crunchyroid",
        "com.netflix.mediaclient",
        "com.amazon.avod.thirdpartyclient",
        "com.disney.disneyplus",
        "com.spotify.music",
        "com.google.android.youtube",
        "com.dts.freefireth",
        "com.tencent.ig",
        "com.activision.callofduty.shooter",
        "com.mojang.minecraftpe"
    )

    val BATTERY_EXTRA_BG_CANDIDATES: Map<String, String> = mapOf(
        "com.spotify.music" to "Spotify",
        "com.google.android.youtube" to "YouTube",
        "com.google.android.apps.maps" to "Google Maps",
        "com.facebook.katana" to "Facebook",
        "com.samsung.android.app.spage" to "Samsung Free",
        "com.sec.android.app.sbrowser" to "Samsung Internet",
        "com.android.chrome" to "Chrome",
        "com.google.android.apps.photos" to "Google Fotos",
        "com.google.android.apps.docs" to "Google Drive",
        "com.microsoft.skydrive" to "OneDrive",
        "com.dropbox.android" to "Dropbox",
        "com.linkedin.android" to "LinkedIn",
        "com.reddit.frontpage" to "Reddit",
        "org.telegram.messenger.web" to "Telegram (web)"
    )

    val DEBLOAT_DATABASE: List<Entry> = listOf(
        Entry("com.facebook.appmanager", "Meta App Manager", "all", "partner", "safe", "Serviço pré-instalado da Meta que atualiza apps em segundo plano.", "", "", ""),
        Entry("com.facebook.services", "Meta Services", "all", "partner", "safe", "Serviço auxiliar em segundo plano do ecossistema Meta.", "low", "Apps da Meta podem perder atualizações/serviços em 2º plano.", "Meta apps may lose background updates/services."),
        Entry("com.facebook.system", "Meta App Installer", "all", "partner", "safe", "Instalador silencioso pré-carregado da Meta.", "", "", ""),
        Entry("com.google.android.feedback", "Google Feedback", "all", "telemetry", "safe", "Agente de envio de relatórios de feedback ao Google.", "", "", ""),
        Entry("com.google.android.partnersetup", "Google Partner Setup", "all", "telemetry", "safe", "Configuração de parceiros de operadora/fabricante.", "", "", ""),
        Entry("com.google.android.printservice.recommendation", "Recomendação de Impressoras", "all", "bloatware", "safe", "Serviço de busca por impressoras na rede em segundo plano.", "low", "A sugestão automática de impressoras na rede para de funcionar.", "Automatic network printer suggestions stop working."),
        Entry("com.android.dreams.basic", "Protetor de Tela Básico", "all", "bloatware", "safe", "Protetor de tela legado do Android.", "", "", ""),
        Entry("com.android.dreams.phototable", "Protetor de Tela Fotos", "all", "bloatware", "safe", "Protetor de tela de galeria legado.", "", "", ""),
        Entry("com.dti.samsung", "Digital Turbine (AppCloud)", "all", "partner", "safe", "Instalador de apps patrocinados de operadoras/parceiros.", "", "", ""),
        Entry("com.aura.oobe.samsung", "AppCloud / Aura", "all", "partner", "safe", "Sugestão e instalação de apps promocionais.", "", "", ""),
        Entry("com.samsung.android.dqagent", "Device Quality Agent", "samsung", "telemetry", "safe", "Coleta e envio de telemetria de uso para a Samsung.", "", "", ""),
        Entry("com.sec.android.diagmonagent", "DiagMonAgent", "samsung", "telemetry", "safe", "Serviço de envio de logs e diagnósticos da Samsung.", "", "", ""),
        Entry("com.samsung.android.knox.analytics.uploader", "Knox Analytics Uploader", "samsung", "telemetry", "safe", "Telemetria do Knox rodando em segundo plano (consome ~40 MB RAM).", "", "", ""),
        Entry("com.samsung.android.rubin.app", "Customization Service", "samsung", "telemetry", "safe", "Monitoramento contínuo de hábitos para personalização.", "low", "Sugestões e personalização automática da Samsung param de funcionar.", "Samsung automatic suggestions/personalization stop working."),
        Entry("com.samsung.android.da.daagent", "Diagnostic Agent", "samsung", "telemetry", "safe", "Agente auxiliar de diagnóstico da Samsung.", "", "", ""),
        Entry("com.samsung.android.beaconmanager", "Beacon Manager", "samsung", "telemetry", "safe", "Varredura contínua de beacons Bluetooth próximos.", "low", "Recursos que detectam beacons Bluetooth próximos (ex.: SmartThings) podem falhar.", "Features that detect nearby Bluetooth beacons (e.g. SmartThings) may fail."),
        Entry("com.samsung.slsi.telephony.silentlogging", "Silent Logging (Modem)", "samsung", "telemetry", "safe", "Registro silencioso de logs de telefonia Exynos.", "", "", ""),
        Entry("com.sec.imslogger", "IMS Logger", "samsung", "telemetry", "safe", "Registro de logs de rede IMS/VoLTE.", "", "", ""),
        Entry("com.samsung.gpuwatchapp", "GPUWatch", "samsung", "telemetry", "safe", "Monitor de GPU para desenvolvedores (~55 MB RAM).", "", "", ""),
        Entry("com.samsung.storyservice", "Samsung Story Service", "samsung", "bloatware", "safe", "Cria histórias automáticas na Galeria consumindo CPU/RAM em 2º plano.", "", "", ""),
        Entry("com.samsung.android.smartswitchassistant", "Smart Switch Assistant", "samsung", "bloatware", "safe", "Assistente de migração de dados (útil só na troca de celular).", "medium", "Sem ele, a migração Smart Switch (troca de celular) deixa de funcionar.", "Without it, Smart Switch migration (switching phones) stops working."),
        Entry("com.sec.android.easyMover.Agent", "Smart Switch Agent", "samsung", "bloatware", "safe", "Serviço em segundo plano do Smart Switch.", "medium", "Sem ele, o Smart Switch não transfere seus dados para outro Samsung.", "Without it, Smart Switch cannot transfer your data to another Samsung."),
        Entry("com.sidia.suframa.notification", "Notificação Suframa", "samsung", "bloatware", "safe", "Aviso legal da Zona Franca de Manaus.", "", "", ""),
        Entry("com.sec.android.usermanual", "Manual do Usuário", "samsung", "bloatware", "safe", "Atalho do manual de instruções da Samsung.", "", "", ""),
        Entry("com.samsung.android.voc", "Samsung Members", "samsung", "bloatware", "safe", "App de comunidade e suporte da Samsung.", "", "", ""),
        Entry("com.samsung.android.app.spage", "Samsung Free", "samsung", "bloatware", "safe", "Feed pesado de notícias/jogos na tela inicial.", "", "", ""),
        Entry("com.samsung.sree", "Samsung Global Goals", "samsung", "bloatware", "safe", "App promocional pré-instalado com anúncios na tela de bloqueio.", "", "", ""),
        Entry("com.snap.camerakit.plugin.v1", "Snapchat Camera Kit", "samsung", "partner", "safe", "Plugin de filtros Snapchat embutido na câmera Samsung.", "low", "Filtros do Snapchat dentro da câmera Samsung somem.", "Snapchat filters inside the Samsung camera disappear."),
        Entry("com.sec.spp.push", "Samsung Push Service", "samsung", "telemetry", "turbo", "Notificações push da Galaxy Store e serviços Samsung.", "medium", "Notificações push da Galaxy Store e de serviços Samsung param de chegar.", "Push notifications from Galaxy Store and Samsung services stop arriving."),
        Entry("com.samsung.android.game.gos", "Game Optimizing Service (GOS)", "samsung", "gaming_ar", "turbo", "Serviço que aplica throttling agressivo em jogos e apps.", "medium", "Remove o limite de desempenho em jogos: pode rodar mais rápido, mas aquecer/gastar mais bateria; recursos do Gaming Hub podem mudar.", "Removes the gaming performance cap: games may run faster but hotter/use more battery; Gaming Hub features may change."),
        Entry("com.samsung.android.game.gamehome", "Gaming Hub", "samsung", "gaming_ar", "turbo", "Hub de jogos da Samsung em segundo plano.", "low", "O Gaming Hub (biblioteca/atalhos de jogos) some.", "The Gaming Hub (game library/shortcuts) disappears."),
        Entry("com.samsung.android.game.gametools", "Game Booster / Tools", "samsung", "gaming_ar", "turbo", "Overlay de ferramentas durante jogos.", "low", "O overlay de ferramentas durante jogos (Game Booster) some.", "The in-game tools overlay (Game Booster) disappears."),
        Entry("com.samsung.android.game.honeyplayplus", "Instant Plays", "samsung", "gaming_ar", "turbo", "Jogos instantâneos pré-instalados no Gaming Hub.", "", "", ""),
        Entry("com.samsung.android.aremoji", "AR Emoji", "samsung", "gaming_ar", "turbo", "Recursos de avatares em Realidade Aumentada.", "", "", ""),
        Entry("com.samsung.android.aremojieditor", "AR Emoji Editor", "samsung", "gaming_ar", "turbo", "Editor de avatares AR Emoji.", "", "", ""),
        Entry("com.sec.android.mimage.avatarstickers", "AR Emoji Stickers", "samsung", "gaming_ar", "turbo", "Pacote de figurinhas AR.", "", "", ""),
        Entry("com.samsung.android.stickercenter", "Sticker Center", "samsung", "gaming_ar", "turbo", "Central de adesivos da câmera/galeria.", "", "", ""),
        Entry("com.samsung.android.arzone", "AR Zone", "samsung", "gaming_ar", "turbo", "Central de recursos de Realidade Aumentada.", "", "", ""),
        Entry("com.sec.android.app.kidshome", "Samsung Kids", "samsung", "bloatware", "turbo", "Modo infantil pré-instalado.", "low", "O modo infantil Samsung Kids deixa de abrir.", "Samsung Kids mode no longer opens."),
        Entry("com.samsung.android.kidsinstaller", "Samsung Kids Installer", "samsung", "bloatware", "turbo", "Instalador do modo infantil.", "", "", ""),
        Entry("com.samsung.android.dynamiclock", "Papel de Parede Dinâmico", "samsung", "bloatware", "turbo", "Serviço de troca automática de imagens na tela de bloqueio.", "low", "A troca automática de imagens da tela de bloqueio para de funcionar.", "Automatic lock-screen wallpaper rotation stops working."),
        Entry("com.samsung.android.bixby.agent", "Bixby Voice", "samsung", "bloatware", "turbo", "Assistente de voz Bixby.", "medium", "A assistente Bixby e o botão/atalho dela param de funcionar.", "The Bixby assistant and its button/shortcut stop working."),
        Entry("com.samsung.android.bixby.wakeup", "Bixby Wakeup", "samsung", "bloatware", "turbo", "Escuta contínua de microfone para ativar a Bixby.", "low", "A ativação da Bixby por voz (\"Hi Bixby\") para de funcionar.", "Voice wake-up for Bixby (\"Hi Bixby\") stops working."),
        Entry("com.miui.msa.global", "MSA (MIUI System Ads)", "xiaomi", "telemetry", "safe", "Serviço oficial de exibição de anúncios na MIUI / HyperOS.", "", "", ""),
        Entry("com.miui.analytics", "MIUI Analytics", "xiaomi", "telemetry", "safe", "Coleta e envio contínuo de telemetria para a Xiaomi.", "", "", ""),
        Entry("com.miui.daemon", "MIUI Daemon", "xiaomi", "telemetry", "safe", "Serviço de diagnóstico e rastreamento em segundo plano.", "", "", ""),
        Entry("com.miui.miservice", "Serviços e Feedback Xiaomi", "xiaomi", "telemetry", "safe", "Envio de relatórios de uso e feedback.", "", "", ""),
        Entry("com.miui.bugreport", "MIUI Bug Report", "xiaomi", "telemetry", "safe", "Coleta de relatórios de erro do sistema.", "", "", ""),
        Entry("com.miui.hybrid", "Quick Apps (Hybrid)", "xiaomi", "bloatware", "safe", "Motor de aplicativos instantâneos e anúncios.", "low", "Quick Apps (apps instantâneos) param de abrir.", "Quick Apps (instant apps) stop opening."),
        Entry("com.miui.hybrid.accessory", "Quick Apps Accessory", "xiaomi", "bloatware", "safe", "Complemento do Quick Apps.", "", "", ""),
        Entry("com.xiaomi.mipicks", "GetApps (Loja Xiaomi)", "xiaomi", "bloatware", "safe", "Loja alternativa da Xiaomi que envia notificações e atualiza em 2º plano.", "low", "Atualizações e avisos da loja GetApps param.", "GetApps store updates/notices stop."),
        Entry("com.miui.android.fashiongallery", "Carrossel de Planos de Fundo", "xiaomi", "bloatware", "safe", "Exibe anúncios e notícias na tela de bloqueio consumindo RAM.", "low", "O carrossel de imagens da tela de bloqueio para de funcionar.", "Lock-screen wallpaper carousel stops working."),
        Entry("com.miui.yellowpage", "Páginas Amarelas MIUI", "xiaomi", "bloatware", "safe", "Diretório comercial legado da MIUI.", "", "", ""),
        Entry("com.xiaomi.glgm", "Game Center Xiaomi", "xiaomi", "gaming_ar", "turbo", "Central de jogos com anúncios.", "low", "A central de jogos da Xiaomi some.", "Xiaomi game center disappears."),
        Entry("com.xiaomi.joyose", "Joyose (Throttling/Jogos)", "xiaomi", "gaming_ar", "turbo", "Serviço da Xiaomi que limita desempenho e exibe promoções em jogos.", "medium", "Remove o limite de desempenho da Xiaomi em jogos: pode rodar mais rápido, mas aquecer/gastar mais bateria.", "Removes Xiaomi gaming performance cap: may run faster but hotter/use more battery."),
        Entry("com.miui.videoplayer", "Mi Video", "xiaomi", "bloatware", "turbo", "Player de vídeo com feed de anúncios em segundo plano.", "low", "O player de vídeo padrão da Xiaomi some; vídeos abrem em outro app.", "Xiaomi default video player disappears; videos open in another app."),
        Entry("com.miui.player", "Mi Music", "xiaomi", "bloatware", "turbo", "Player de música nativo com anúncios.", "low", "O player de música padrão da Xiaomi some.", "Xiaomi default music player disappears."),
        Entry("com.motorola.brapps", "Moto Apps Brasil (Parceiros)", "motorola", "partner", "safe", "Instalador de apps patrocinados da Motorola no Brasil.", "", "", ""),
        Entry("com.motorola.ccc.notification", "Notificações Motorola", "motorola", "telemetry", "safe", "Notificações promocionais e pesquisas da Motorola.", "", "", ""),
        Entry("com.motorola.ccc.devicemanagement", "Device Management Motorola", "motorola", "telemetry", "safe", "Telemetria e gerenciamento remoto de operadora.", "medium", "Gerenciamento remoto da operadora pode parar de funcionar.", "Carrier remote device management may stop working."),
        Entry("com.motorola.genie", "Ajuda do Dispositivo (Moto Help)", "motorola", "bloatware", "safe", "App de suporte e diagnóstico em segundo plano.", "low", "O app de ajuda/diagnóstico da Motorola some.", "Motorola help/diagnostics app disappears."),
        Entry("com.motorola.demo", "Moto Demo", "motorola", "bloatware", "safe", "Modo demonstração de loja.", "", "", ""),
        Entry("com.lenovo.lsf.user", "Lenovo ID / Telemetry", "motorola", "telemetry", "safe", "Serviço de conta/telemetria Lenovo.", "", "", ""),
        Entry("com.inmobi.installer", "InMobi / App Selector", "motorola", "partner", "safe", "Instalador de anúncios e jogos sugeridos (Live Lock Screen).", "", "", ""),
        Entry("com.motorola.gamemode", "Moto Gametime", "motorola", "gaming_ar", "turbo", "Overlay de jogos da Motorola.", "low", "O overlay Moto Gametime durante jogos some.", "Moto Gametime in-game overlay disappears."),
        Entry("com.motorola.livewallpaper3", "Papel de Parede Animado Moto", "motorola", "bloatware", "turbo", "Consome RAM/GPU com planos de fundo animados.", "", "", ""),
        Entry("com.motorola.bug2go", "Moto Bug2Go", "motorola", "telemetry", "safe", "Coleta e envio de relatórios de bug/diagnóstico da Motorola.", "", "", ""),
        Entry("com.motorola.moto", "App Moto", "motorola", "bloatware", "safe", "Hub de dicas e personalização da Motorola em segundo plano.", "low", "Dicas e atalhos de personalização do app Moto somem.", "Moto app tips and customization shortcuts disappear."),
        Entry("com.motorola.timeweatherwidget", "Widget Relógio/Clima Moto", "motorola", "bloatware", "safe", "Widget de relógio e clima da Motorola com atualização em segundo plano.", "low", "O widget de relógio/clima da Motorola some da tela inicial.", "Motorola clock/weather widget disappears from home screen."),
        Entry("com.motorola.ccc.ota", "Atualizações Motorola (OTA)", "motorola", "telemetry", "turbo", "Serviço de atualização de sistema e avisos promocionais da Motorola.", "medium", "Atualizações de sistema da Motorola podem parar de chegar. Restaure antes de atualizar.", "Motorola system updates may stop arriving. Restore before updating."),
        Entry("com.motorola.actions", "Moto Actions (gestos)", "motorola", "bloatware", "turbo", "Gestos da Motorola (lanterna com chacoalhar, câmera com girar o pulso).", "low", "Os gestos Moto (lanterna, câmera) param de funcionar.", "Moto gestures (flashlight, camera twist) stop working."),
        Entry("com.motorola.motodisplay", "Moto Display (peek)", "motorola", "bloatware", "turbo", "Prévia de notificações com a tela apagada, acordando o aparelho.", "low", "A prévia de notificações na tela apagada (Moto Display) para.", "Peek notifications on the off screen (Moto Display) stop."),
        Entry("com.motorola.securevault", "Moto Secure", "motorola", "bloatware", "turbo", "Pasta segura e recursos extras de segurança da Motorola.", "medium", "A pasta segura do Moto Secure deixa de abrir. Tire os arquivos de lá antes.", "Moto Secure folder stops opening. Move your files out first."),
        Entry("com.google.android.apps.subscriptions.red", "Google One", "all", "bloatware", "turbo", "App de assinatura/armazenamento Google pré-instalado.", "low", "O app Google One some; a assinatura continua na conta.", "Google One app disappears; subscription stays on the account."),
        Entry("com.google.android.apps.youtube.music", "YouTube Music", "all", "bloatware", "turbo", "Player de música do Google pré-instalado.", "low", "O YouTube Music some; música pelo YouTube/Chrome continua.", "YouTube Music disappears; music via YouTube/Chrome still works."),
        Entry("com.google.android.videos", "Google TV", "all", "bloatware", "turbo", "Loja/player de filmes do Google pré-instalado.", "low", "O Google TV some; filmes comprados ficam na conta.", "Google TV disappears; purchased movies stay on the account."),
        Entry("com.google.android.apps.magazines", "Google Notícias", "all", "bloatware", "turbo", "Feed de notícias do Google pré-instalado com atualização em segundo plano.", "low", "O Google Notícias some.", "Google News disappears."),
        Entry("com.google.android.apps.books", "Google Play Livros", "all", "bloatware", "turbo", "Leitor de livros do Google pré-instalado.", "low", "O Play Livros some; livros ficam na conta.", "Play Books disappears; books stay on the account."),
        Entry("com.heytap.market", "App Market (HeyTap)", "oppo_realme", "bloatware", "safe", "Loja de apps alternativa com notificações frequentes.", "low", "Atualizações e avisos da loja HeyTap param.", "HeyTap store updates/notices stop."),
        Entry("com.heytap.pictorial", "Revista da Tela de Bloqueio", "oppo_realme", "bloatware", "safe", "Carrossel de imagens e anúncios na tela de bloqueio.", "low", "A revista/carrossel da tela de bloqueio para de funcionar.", "Lock-screen magazine/carousel stops working."),
        Entry("com.heytap.browser", "Navegador HeyTap", "oppo_realme", "bloatware", "safe", "Navegador pré-instalado pesado com feed de notícias.", "low", "Se ele for seu navegador padrão, links passam a abrir em outro navegador.", "If it is your default browser, links will open in another browser."),
        Entry("com.nearme.gamecenter", "Game Center", "oppo_realme", "gaming_ar", "turbo", "Central de jogos com promoções.", "low", "A central de jogos/promocoes some.", "The game center/promotions hub disappears."),
        Entry("com.oplus.crashbox", "Oplus CrashBox", "oppo_realme", "telemetry", "safe", "Coleta de dumps e telemetria em segundo plano.", "", "", ""),
        Entry("com.oplus.logkit", "Oplus LogKit", "oppo_realme", "telemetry", "safe", "Ferramenta de logs de sistema.", "", "", ""),
        Entry("com.finshell.wallet", "FinShell Pay", "oppo_realme", "partner", "safe", "Carteira promocional pré-instalada.", "medium", "Pagamentos pela carteira FinShell deixam de funcionar.", "FinShell wallet payments stop working.")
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
