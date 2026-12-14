export type BrandId = 'samsung' | 'xiaomi' | 'motorola' | 'oppo_realme' | 'google' | 'generic';

export type DebloatCategory = 'telemetry' | 'bloatware' | 'gaming_ar' | 'partner';
export type DebloatTier = 'safe' | 'turbo';

export type RiskLevel = 'low' | 'medium' | 'high';

export interface DebloatEntry {
  pkg: string;
  name: string;
  brand: BrandId | 'all';
  category: DebloatCategory;
  tier: DebloatTier;
  description: string;
  /** Preenchido quando remover pode afetar alguma função do aparelho. */
  riskLevel?: RiskLevel;
  /** Explicação curta (PT) do que pode parar de funcionar. */
  riskNote?: string;
  riskNoteEn?: string;
}

/**
 * TRAVA ABSOLUTA ANTI-BOOTLOOP:
 * Estes pacotes NUNCA podem ser desinstalados ou desativados pelo otimizador.
 */
export const VITAL_PACKAGES = new Set<string>([
  'android',
  'com.android.systemui',
  'com.android.settings',
  'com.android.phone',
  'com.android.server.telecom',
  'com.android.providers.telephony',
  'com.android.providers.contacts',
  'com.android.providers.settings',
  'com.android.providers.media',
  'com.android.providers.media.module',
  'com.android.packageinstaller',
  'com.google.android.packageinstaller',
  'com.android.permissioncontroller',
  'com.google.android.permissioncontroller',
  'com.android.vending',
  'com.google.android.gms',
  'com.google.android.gsf',
  'com.google.android.webview',
  // Launchers nativos
  'com.sec.android.app.launcher',
  'com.miui.home',
  'com.mi.android.globallauncher',
  'com.motorola.launcher3',
  'com.android.launcher3',
  'com.oppo.launcher',
  'com.google.android.apps.nexuslauncher',
  // Chamadas & Teclados
  'com.samsung.android.incallui',
  'com.samsung.android.dialer',
  'com.samsung.android.honeyboard',
  'com.google.android.inputmethod.latin',
  'com.android.inputmethod.latin',
  'com.google.android.dialer',
  // Segurança / Contas
  'com.samsung.android.authfw',
  'com.samsung.android.biometrics.app.setting',
  'com.miui.securitycenter',
]);

/**
 * Apps que NUNCA sofrem restrição de execução em segundo plano
 * (mensageiros críticos, bancos, governo, autenticadores, e-mail, VPN, trabalho).
 */
export const BACKGROUND_PROTECTED_PACKAGES = new Set<string>([
  'com.whatsapp',
  'com.whatsapp.w4b',
  'org.telegram.messenger',
  'com.google.android.gm',
  'com.microsoft.office.outlook',
  'com.discord',
  'com.tencent.mm',
  'com.ubercab',
  'com.taxis99',
  'br.com.ifood.driver.app',
  'com.nu.production',
  'com.bradesco',
  'com.santander.app',
  'com.itau',
  'br.com.bb.android',
  'br.gov.caixa.superapp',
  'br.gov.caixa.tem',
  'br.gov.meugovbr',
  'com.picpay',
  'com.mercadopago.wallet',
  'com.intermedium',
  'com.c6bank.app',
  'com.samsung.android.spay',
  'com.google.android.apps.walletnfcrel',
  'com.google.android.apps.authenticator2',
  'com.azure.authenticator',
  'com.authy.authy',
  'ch.protonvpn.android',
  'com.tailscale.ipn',
]);

/**
 * Apps pesados que drenam RAM/bateria em 2º plano e geralmente não precisam
 * de execução contínua quando fechados.
 */
export const BACKGROUND_RESTRICT_CANDIDATES: Record<string, string> = {
  'com.shopee.br': 'Shopee',
  'com.mercadolibre': 'Mercado Livre',
  'com.amazon.mShop.android.shopping': 'Amazon Shopping',
  'com.amazon.dee.app': 'Amazon Alexa',
  'com.schibsted.bomnegocio.androidApp': 'OLX',
  'com.einnovation.temu': 'Temu',
  'com.zzkko': 'SHEIN',
  'com.alibaba.aliexpresshd': 'AliExpress',
  'com.magazineluiza.mlapp': 'Magalu',
  'br.com.brainweb.ifood': 'iFood',
  'com.mcdo.mcdonalds': 'McDonald’s',
  'burgerking.com.br.appandroid': 'Burger King',
  'br.com.voceqpad.giraffas': 'Giraffas',
  'com.zhiliaoapp.musically': 'TikTok',
  'com.ss.android.ugc.trill': 'TikTok',
  'com.instagram.android': 'Instagram',
  'com.instagram.barcelona': 'Threads',
  'com.facebook.katana': 'Facebook',
  'com.twitter.android': 'X (Twitter)',
  'com.pinterest': 'Pinterest',
  'com.kwai.video': 'Kwai',
  'com.snapchat.android': 'Snapchat',
  'io.faceapp': 'FaceApp',
  'com.crunchyroll.crunchyroid': 'Crunchyroll',
  'com.netflix.mediaclient': 'Netflix',
  'com.amazon.avod.thirdpartyclient': 'Prime Video',
  'com.disney.disneyplus': 'Disney+',
  'com.sofascore.results': 'Sofascore',
  'com.roblox.client': 'Roblox',
  'com.supercell.clashroyale': 'Clash Royale',
};

/**
 * Apps de jogos/mídia que o perfil "Jogar" NUNCA restringe em 2º plano
 * (para não atrasar notificações/conteúdo de jogos e streaming).
 */
export const GAME_MEDIA_PACKAGES = new Set<string>([
  'com.roblox.client',
  'com.supercell.clashroyale',
  'com.crunchyroll.crunchyroid',
  'com.netflix.mediaclient',
  'com.amazon.avod.thirdpartyclient',
  'com.disney.disneyplus',
  'com.spotify.music',
  'com.google.android.youtube',
  'com.dts.freefireth',
  'com.tencent.ig',
  'com.activision.callofduty.shooter',
  'com.mojang.minecraftpe',
]);

/**
 * Candidatos EXTRA de restrição em 2º plano usados só no perfil "Bateria"
 * (além de BACKGROUND_RESTRICT_CANDIDATES). Protegidos/vitais são filtrados
 * na hora de montar o plano.
 */
export const BATTERY_EXTRA_BG_CANDIDATES: Record<string, string> = {
  'com.spotify.music': 'Spotify',
  'com.google.android.youtube': 'YouTube',
  'com.google.android.apps.maps': 'Google Maps',
  'com.facebook.katana': 'Facebook',
  'com.samsung.android.app.spage': 'Samsung Free',
  'com.sec.android.app.sbrowser': 'Samsung Internet',
  'com.android.chrome': 'Chrome',
  'com.google.android.apps.photos': 'Google Fotos',
  'com.google.android.apps.docs': 'Google Drive',
  'com.microsoft.skydrive': 'OneDrive',
  'com.dropbox.android': 'Dropbox',
  'com.linkedin.android': 'LinkedIn',
  'com.reddit.frontpage': 'Reddit',
  'org.telegram.messenger.web': 'Telegram (web)',
};

export const DEBLOAT_DATABASE: DebloatEntry[] = [
  // =========================================================================
  // GERAL / TODAS AS MARCAS (Telemetria Google, Meta pré-instalado, Parceiros)
  // =========================================================================
  {
    pkg: 'com.facebook.appmanager',
    name: 'Meta App Manager',
    brand: 'all',
    category: 'partner',
    tier: 'safe',
    description: 'Serviço pré-instalado da Meta que atualiza apps em segundo plano.',
  },
  {
    pkg: 'com.facebook.services',
    name: 'Meta Services',
    brand: 'all',
    category: 'partner',
    tier: 'safe',
    description: 'Serviço auxiliar em segundo plano do ecossistema Meta.',
    riskLevel: 'low',
    riskNote: 'Apps da Meta podem perder atualizações/serviços em 2º plano.',
    riskNoteEn: 'Meta apps may lose background updates/services.',
  },
  {
    pkg: 'com.facebook.system',
    name: 'Meta App Installer',
    brand: 'all',
    category: 'partner',
    tier: 'safe',
    description: 'Instalador silencioso pré-carregado da Meta.',
  },
  {
    pkg: 'com.google.android.feedback',
    name: 'Google Feedback',
    brand: 'all',
    category: 'telemetry',
    tier: 'safe',
    description: 'Agente de envio de relatórios de feedback ao Google.',
  },
  {
    pkg: 'com.google.android.partnersetup',
    name: 'Google Partner Setup',
    brand: 'all',
    category: 'telemetry',
    tier: 'safe',
    description: 'Configuração de parceiros de operadora/fabricante.',
  },
  {
    pkg: 'com.google.android.printservice.recommendation',
    name: 'Recomendação de Impressoras',
    brand: 'all',
    category: 'bloatware',
    tier: 'safe',
    description: 'Serviço de busca por impressoras na rede em segundo plano.',
    riskLevel: 'low',
    riskNote: 'A sugestão automática de impressoras na rede para de funcionar.',
    riskNoteEn: 'Automatic network printer suggestions stop working.',
  },
  {
    pkg: 'com.android.dreams.basic',
    name: 'Protetor de Tela Básico',
    brand: 'all',
    category: 'bloatware',
    tier: 'safe',
    description: 'Protetor de tela legado do Android.',
  },
  {
    pkg: 'com.android.dreams.phototable',
    name: 'Protetor de Tela Fotos',
    brand: 'all',
    category: 'bloatware',
    tier: 'safe',
    description: 'Protetor de tela de galeria legado.',
  },
  {
    pkg: 'com.dti.samsung',
    name: 'Digital Turbine (AppCloud)',
    brand: 'all',
    category: 'partner',
    tier: 'safe',
    description: 'Instalador de apps patrocinados de operadoras/parceiros.',
  },
  {
    pkg: 'com.aura.oobe.samsung',
    name: 'AppCloud / Aura',
    brand: 'all',
    category: 'partner',
    tier: 'safe',
    description: 'Sugestão e instalação de apps promocionais.',
  },

  // =========================================================================
  // SAMSUNG (One UI)
  // =========================================================================
  {
    pkg: 'com.samsung.android.dqagent',
    name: 'Device Quality Agent',
    brand: 'samsung',
    category: 'telemetry',
    tier: 'safe',
    description: 'Coleta e envio de telemetria de uso para a Samsung.',
  },
  {
    pkg: 'com.sec.android.diagmonagent',
    name: 'DiagMonAgent',
    brand: 'samsung',
    category: 'telemetry',
    tier: 'safe',
    description: 'Serviço de envio de logs e diagnósticos da Samsung.',
  },
  {
    pkg: 'com.samsung.android.knox.analytics.uploader',
    name: 'Knox Analytics Uploader',
    brand: 'samsung',
    category: 'telemetry',
    tier: 'safe',
    description: 'Telemetria do Knox rodando em segundo plano (consome ~40 MB RAM).',
  },
  {
    pkg: 'com.samsung.android.rubin.app',
    name: 'Customization Service',
    brand: 'samsung',
    category: 'telemetry',
    tier: 'safe',
    description: 'Monitoramento contínuo de hábitos para personalização.',
    riskLevel: 'low',
    riskNote: 'Sugestões e personalização automática da Samsung param de funcionar.',
    riskNoteEn: 'Samsung automatic suggestions/personalization stop working.',
  },
  {
    pkg: 'com.samsung.android.da.daagent',
    name: 'Diagnostic Agent',
    brand: 'samsung',
    category: 'telemetry',
    tier: 'safe',
    description: 'Agente auxiliar de diagnóstico da Samsung.',
  },
  {
    pkg: 'com.samsung.android.beaconmanager',
    name: 'Beacon Manager',
    brand: 'samsung',
    category: 'telemetry',
    tier: 'safe',
    description: 'Varredura contínua de beacons Bluetooth próximos.',
    riskLevel: 'low',
    riskNote: 'Recursos que detectam beacons Bluetooth próximos (ex.: SmartThings) podem falhar.',
    riskNoteEn: 'Features that detect nearby Bluetooth beacons (e.g. SmartThings) may fail.',
  },
  {
    pkg: 'com.samsung.slsi.telephony.silentlogging',
    name: 'Silent Logging (Modem)',
    brand: 'samsung',
    category: 'telemetry',
    tier: 'safe',
    description: 'Registro silencioso de logs de telefonia Exynos.',
  },
  {
    pkg: 'com.sec.imslogger',
    name: 'IMS Logger',
    brand: 'samsung',
    category: 'telemetry',
    tier: 'safe',
    description: 'Registro de logs de rede IMS/VoLTE.',
  },
  {
    pkg: 'com.samsung.gpuwatchapp',
    name: 'GPUWatch',
    brand: 'samsung',
    category: 'telemetry',
    tier: 'safe',
    description: 'Monitor de GPU para desenvolvedores (~55 MB RAM).',
  },
  {
    pkg: 'com.samsung.storyservice',
    name: 'Samsung Story Service',
    brand: 'samsung',
    category: 'bloatware',
    tier: 'safe',
    description: 'Cria histórias automáticas na Galeria consumindo CPU/RAM em 2º plano.',
  },
  {
    pkg: 'com.samsung.android.smartswitchassistant',
    name: 'Smart Switch Assistant',
    brand: 'samsung',
    category: 'bloatware',
    tier: 'safe',
    description: 'Assistente de migração de dados (útil só na troca de celular).',
    riskLevel: 'medium',
    riskNote: 'Sem ele, a migração Smart Switch (troca de celular) deixa de funcionar.',
    riskNoteEn: 'Without it, Smart Switch migration (switching phones) stops working.',
  },
  {
    pkg: 'com.sec.android.easyMover.Agent',
    name: 'Smart Switch Agent',
    brand: 'samsung',
    category: 'bloatware',
    tier: 'safe',
    description: 'Serviço em segundo plano do Smart Switch.',
    riskLevel: 'medium',
    riskNote: 'Sem ele, o Smart Switch não transfere seus dados para outro Samsung.',
    riskNoteEn: 'Without it, Smart Switch cannot transfer your data to another Samsung.',
  },
  {
    pkg: 'com.sidia.suframa.notification',
    name: 'Notificação Suframa',
    brand: 'samsung',
    category: 'bloatware',
    tier: 'safe',
    description: 'Aviso legal da Zona Franca de Manaus.',
  },
  {
    pkg: 'com.sec.android.usermanual',
    name: 'Manual do Usuário',
    brand: 'samsung',
    category: 'bloatware',
    tier: 'safe',
    description: 'Atalho do manual de instruções da Samsung.',
  },
  {
    pkg: 'com.samsung.android.voc',
    name: 'Samsung Members',
    brand: 'samsung',
    category: 'bloatware',
    tier: 'safe',
    description: 'App de comunidade e suporte da Samsung.',
  },
  {
    pkg: 'com.samsung.android.app.spage',
    name: 'Samsung Free',
    brand: 'samsung',
    category: 'bloatware',
    tier: 'safe',
    description: 'Feed pesado de notícias/jogos na tela inicial.',
  },
  {
    pkg: 'com.samsung.sree',
    name: 'Samsung Global Goals',
    brand: 'samsung',
    category: 'bloatware',
    tier: 'safe',
    description: 'App promocional pré-instalado com anúncios na tela de bloqueio.',
  },
  {
    pkg: 'com.snap.camerakit.plugin.v1',
    name: 'Snapchat Camera Kit',
    brand: 'samsung',
    category: 'partner',
    tier: 'safe',
    description: 'Plugin de filtros Snapchat embutido na câmera Samsung.',
    riskLevel: 'low',
    riskNote: 'Filtros do Snapchat dentro da câmera Samsung somem.',
    riskNoteEn: 'Snapchat filters inside the Samsung camera disappear.',
  },
  {
    pkg: 'com.sec.spp.push',
    name: 'Samsung Push Service',
    brand: 'samsung',
    category: 'telemetry',
    tier: 'turbo',
    description: 'Notificações push da Galaxy Store e serviços Samsung.',
    riskLevel: 'medium',
    riskNote: 'Notificações push da Galaxy Store e de serviços Samsung param de chegar.',
    riskNoteEn: 'Push notifications from Galaxy Store and Samsung services stop arriving.',
  },
  {
    pkg: 'com.samsung.android.game.gos',
    name: 'Game Optimizing Service (GOS)',
    brand: 'samsung',
    category: 'gaming_ar',
    tier: 'turbo',
    description: 'Serviço que aplica throttling agressivo em jogos e apps.',
    riskLevel: 'medium',
    riskNote: 'Remove o limite de desempenho em jogos: pode rodar mais rápido, mas aquecer/gastar mais bateria; recursos do Gaming Hub podem mudar.',
    riskNoteEn: 'Removes the gaming performance cap: games may run faster but hotter/use more battery; Gaming Hub features may change.',
  },
  {
    pkg: 'com.samsung.android.game.gamehome',
    name: 'Gaming Hub',
    brand: 'samsung',
    category: 'gaming_ar',
    tier: 'turbo',
    description: 'Hub de jogos da Samsung em segundo plano.',
    riskLevel: 'low',
    riskNote: 'O Gaming Hub (biblioteca/atalhos de jogos) some.',
    riskNoteEn: 'The Gaming Hub (game library/shortcuts) disappears.',
  },
  {
    pkg: 'com.samsung.android.game.gametools',
    name: 'Game Booster / Tools',
    brand: 'samsung',
    category: 'gaming_ar',
    tier: 'turbo',
    description: 'Overlay de ferramentas durante jogos.',
    riskLevel: 'low',
    riskNote: 'O overlay de ferramentas durante jogos (Game Booster) some.',
    riskNoteEn: 'The in-game tools overlay (Game Booster) disappears.',
  },
  {
    pkg: 'com.samsung.android.game.honeyplayplus',
    name: 'Instant Plays',
    brand: 'samsung',
    category: 'gaming_ar',
    tier: 'turbo',
    description: 'Jogos instantâneos pré-instalados no Gaming Hub.',
  },
  {
    pkg: 'com.samsung.android.aremoji',
    name: 'AR Emoji',
    brand: 'samsung',
    category: 'gaming_ar',
    tier: 'turbo',
    description: 'Recursos de avatares em Realidade Aumentada.',
  },
  {
    pkg: 'com.samsung.android.aremojieditor',
    name: 'AR Emoji Editor',
    brand: 'samsung',
    category: 'gaming_ar',
    tier: 'turbo',
    description: 'Editor de avatares AR Emoji.',
  },
  {
    pkg: 'com.sec.android.mimage.avatarstickers',
    name: 'AR Emoji Stickers',
    brand: 'samsung',
    category: 'gaming_ar',
    tier: 'turbo',
    description: 'Pacote de figurinhas AR.',
  },
  {
    pkg: 'com.samsung.android.stickercenter',
    name: 'Sticker Center',
    brand: 'samsung',
    category: 'gaming_ar',
    tier: 'turbo',
    description: 'Central de adesivos da câmera/galeria.',
  },
  {
    pkg: 'com.samsung.android.arzone',
    name: 'AR Zone',
    brand: 'samsung',
    category: 'gaming_ar',
    tier: 'turbo',
    description: 'Central de recursos de Realidade Aumentada.',
  },
  {
    pkg: 'com.sec.android.app.kidshome',
    name: 'Samsung Kids',
    brand: 'samsung',
    category: 'bloatware',
    tier: 'turbo',
    description: 'Modo infantil pré-instalado.',
    riskLevel: 'low',
    riskNote: 'O modo infantil Samsung Kids deixa de abrir.',
    riskNoteEn: 'Samsung Kids mode no longer opens.',
  },
  {
    pkg: 'com.samsung.android.kidsinstaller',
    name: 'Samsung Kids Installer',
    brand: 'samsung',
    category: 'bloatware',
    tier: 'turbo',
    description: 'Instalador do modo infantil.',
  },
  {
    pkg: 'com.samsung.android.dynamiclock',
    name: 'Papel de Parede Dinâmico',
    brand: 'samsung',
    category: 'bloatware',
    tier: 'turbo',
    description: 'Serviço de troca automática de imagens na tela de bloqueio.',
    riskLevel: 'low',
    riskNote: 'A troca automática de imagens da tela de bloqueio para de funcionar.',
    riskNoteEn: 'Automatic lock-screen wallpaper rotation stops working.',
  },
  {
    pkg: 'com.samsung.android.bixby.agent',
    name: 'Bixby Voice',
    brand: 'samsung',
    category: 'bloatware',
    tier: 'turbo',
    description: 'Assistente de voz Bixby.',
    riskLevel: 'medium',
    riskNote: 'A assistente Bixby e o botão/atalho dela param de funcionar.',
    riskNoteEn: 'The Bixby assistant and its button/shortcut stop working.',
  },
  {
    pkg: 'com.samsung.android.bixby.wakeup',
    name: 'Bixby Wakeup',
    brand: 'samsung',
    category: 'bloatware',
    tier: 'turbo',
    description: 'Escuta contínua de microfone para ativar a Bixby.',
    riskLevel: 'low',
    riskNote: 'A ativação da Bixby por voz ("Hi Bixby") para de funcionar.',
    riskNoteEn: 'Voice wake-up for Bixby ("Hi Bixby") stops working.',
  },

  // =========================================================================
  // XIAOMI / REDMI / POCO (MIUI / HyperOS)
  // =========================================================================
  {
    pkg: 'com.miui.msa.global',
    name: 'MSA (MIUI System Ads)',
    brand: 'xiaomi',
    category: 'telemetry',
    tier: 'safe',
    description: 'Serviço oficial de exibição de anúncios na MIUI / HyperOS.',
  },
  {
    pkg: 'com.miui.analytics',
    name: 'MIUI Analytics',
    brand: 'xiaomi',
    category: 'telemetry',
    tier: 'safe',
    description: 'Coleta e envio contínuo de telemetria para a Xiaomi.',
  },
  {
    pkg: 'com.miui.daemon',
    name: 'MIUI Daemon',
    brand: 'xiaomi',
    category: 'telemetry',
    tier: 'safe',
    description: 'Serviço de diagnóstico e rastreamento em segundo plano.',
  },
  {
    pkg: 'com.miui.miservice',
    name: 'Serviços e Feedback Xiaomi',
    brand: 'xiaomi',
    category: 'telemetry',
    tier: 'safe',
    description: 'Envio de relatórios de uso e feedback.',
  },
  {
    pkg: 'com.miui.bugreport',
    name: 'MIUI Bug Report',
    brand: 'xiaomi',
    category: 'telemetry',
    tier: 'safe',
    description: 'Coleta de relatórios de erro do sistema.',
  },
  {
    pkg: 'com.miui.hybrid',
    name: 'Quick Apps (Hybrid)',
    brand: 'xiaomi',
    category: 'bloatware',
    tier: 'safe',
    description: 'Motor de aplicativos instantâneos e anúncios.',
    riskLevel: 'low',
    riskNote: 'Quick Apps (apps instantâneos) param de abrir.',
    riskNoteEn: 'Quick Apps (instant apps) stop opening.',
  },
  {
    pkg: 'com.miui.hybrid.accessory',
    name: 'Quick Apps Accessory',
    brand: 'xiaomi',
    category: 'bloatware',
    tier: 'safe',
    description: 'Complemento do Quick Apps.',
  },
  {
    pkg: 'com.xiaomi.mipicks',
    name: 'GetApps (Loja Xiaomi)',
    brand: 'xiaomi',
    category: 'bloatware',
    tier: 'safe',
    description: 'Loja alternativa da Xiaomi que envia notificações e atualiza em 2º plano.',
    riskLevel: 'low',
    riskNote: 'Atualizações e avisos da loja GetApps param.',
    riskNoteEn: 'GetApps store updates/notices stop.',
  },
  {
    pkg: 'com.miui.android.fashiongallery',
    name: 'Carrossel de Planos de Fundo',
    brand: 'xiaomi',
    category: 'bloatware',
    tier: 'safe',
    description: 'Exibe anúncios e notícias na tela de bloqueio consumindo RAM.',
    riskLevel: 'low',
    riskNote: 'O carrossel de imagens da tela de bloqueio para de funcionar.',
    riskNoteEn: 'Lock-screen wallpaper carousel stops working.',
  },
  {
    pkg: 'com.miui.yellowpage',
    name: 'Páginas Amarelas MIUI',
    brand: 'xiaomi',
    category: 'bloatware',
    tier: 'safe',
    description: 'Diretório comercial legado da MIUI.',
  },
  {
    pkg: 'com.xiaomi.glgm',
    name: 'Game Center Xiaomi',
    brand: 'xiaomi',
    category: 'gaming_ar',
    tier: 'turbo',
    description: 'Central de jogos com anúncios.',
    riskLevel: 'low',
    riskNote: 'A central de jogos da Xiaomi some.',
    riskNoteEn: 'Xiaomi game center disappears.',
  },
  {
    pkg: 'com.xiaomi.joyose',
    name: 'Joyose (Throttling/Jogos)',
    brand: 'xiaomi',
    category: 'gaming_ar',
    tier: 'turbo',
    description: 'Serviço da Xiaomi que limita desempenho e exibe promoções em jogos.',
    riskLevel: 'medium',
    riskNote: 'Remove o limite de desempenho da Xiaomi em jogos: pode rodar mais rápido, mas aquecer/gastar mais bateria.',
    riskNoteEn: 'Removes Xiaomi gaming performance cap: may run faster but hotter/use more battery.',
  },
  {
    pkg: 'com.miui.videoplayer',
    name: 'Mi Video',
    brand: 'xiaomi',
    category: 'bloatware',
    tier: 'turbo',
    description: 'Player de vídeo com feed de anúncios em segundo plano.',
    riskLevel: 'low',
    riskNote: 'O player de vídeo padrão da Xiaomi some; vídeos abrem em outro app.',
    riskNoteEn: 'Xiaomi default video player disappears; videos open in another app.',
  },
  {
    pkg: 'com.miui.player',
    name: 'Mi Music',
    brand: 'xiaomi',
    category: 'bloatware',
    tier: 'turbo',
    description: 'Player de música nativo com anúncios.',
    riskLevel: 'low',
    riskNote: 'O player de música padrão da Xiaomi some.',
    riskNoteEn: 'Xiaomi default music player disappears.',
  },

  // =========================================================================
  // MOTOROLA (MyUX / Hello UI)
  // =========================================================================
  {
    pkg: 'com.motorola.brapps',
    name: 'Moto Apps Brasil (Parceiros)',
    brand: 'motorola',
    category: 'partner',
    tier: 'safe',
    description: 'Instalador de apps patrocinados da Motorola no Brasil.',
  },
  {
    pkg: 'com.motorola.ccc.notification',
    name: 'Notificações Motorola',
    brand: 'motorola',
    category: 'telemetry',
    tier: 'safe',
    description: 'Notificações promocionais e pesquisas da Motorola.',
  },
  {
    pkg: 'com.motorola.ccc.devicemanagement',
    name: 'Device Management Motorola',
    brand: 'motorola',
    category: 'telemetry',
    tier: 'safe',
    description: 'Telemetria e gerenciamento remoto de operadora.',
    riskLevel: 'medium',
    riskNote: 'Gerenciamento remoto da operadora pode parar de funcionar.',
    riskNoteEn: 'Carrier remote device management may stop working.',
  },
  {
    pkg: 'com.motorola.genie',
    name: 'Ajuda do Dispositivo (Moto Help)',
    brand: 'motorola',
    category: 'bloatware',
    tier: 'safe',
    description: 'App de suporte e diagnóstico em segundo plano.',
    riskLevel: 'low',
    riskNote: 'O app de ajuda/diagnóstico da Motorola some.',
    riskNoteEn: 'Motorola help/diagnostics app disappears.',
  },
  {
    pkg: 'com.motorola.demo',
    name: 'Moto Demo',
    brand: 'motorola',
    category: 'bloatware',
    tier: 'safe',
    description: 'Modo demonstração de loja.',
  },
  {
    pkg: 'com.lenovo.lsf.user',
    name: 'Lenovo ID / Telemetry',
    brand: 'motorola',
    category: 'telemetry',
    tier: 'safe',
    description: 'Serviço de conta/telemetria Lenovo.',
  },
  {
    pkg: 'com.inmobi.installer',
    name: 'InMobi / App Selector',
    brand: 'motorola',
    category: 'partner',
    tier: 'safe',
    description: 'Instalador de anúncios e jogos sugeridos (Live Lock Screen).',
  },
  {
    pkg: 'com.motorola.gamemode',
    name: 'Moto Gametime',
    brand: 'motorola',
    category: 'gaming_ar',
    tier: 'turbo',
    description: 'Overlay de jogos da Motorola.',
    riskLevel: 'low',
    riskNote: 'O overlay Moto Gametime durante jogos some.',
    riskNoteEn: 'Moto Gametime in-game overlay disappears.',
  },
  {
    pkg: 'com.motorola.livewallpaper3',
    name: 'Papel de Parede Animado Moto',
    brand: 'motorola',
    category: 'bloatware',
    tier: 'turbo',
    description: 'Consome RAM/GPU com planos de fundo animados.',
  },
  {
    pkg: 'com.motorola.bug2go',
    name: 'Moto Bug2Go',
    brand: 'motorola',
    category: 'telemetry',
    tier: 'safe',
    description: 'Coleta e envio de relatórios de bug/diagnóstico da Motorola.',
  },
  {
    pkg: 'com.motorola.moto',
    name: 'App Moto',
    brand: 'motorola',
    category: 'bloatware',
    tier: 'safe',
    description: 'Hub de dicas e personalização da Motorola em segundo plano.',
    riskLevel: 'low',
    riskNote: 'Dicas e atalhos de personalização do app Moto somem.',
    riskNoteEn: 'Moto app tips and customization shortcuts disappear.',
  },
  {
    pkg: 'com.motorola.timeweatherwidget',
    name: 'Widget Relógio/Clima Moto',
    brand: 'motorola',
    category: 'bloatware',
    tier: 'safe',
    description: 'Widget de relógio e clima da Motorola com atualização em segundo plano.',
    riskLevel: 'low',
    riskNote: 'O widget de relógio/clima da Motorola some da tela inicial.',
    riskNoteEn: 'Motorola clock/weather widget disappears from home screen.',
  },
  {
    pkg: 'com.motorola.ccc.ota',
    name: 'Atualizações Motorola (OTA)',
    brand: 'motorola',
    category: 'telemetry',
    tier: 'turbo',
    description: 'Serviço de atualização de sistema e avisos promocionais da Motorola.',
    riskLevel: 'medium',
    riskNote: 'Atualizações de sistema da Motorola podem parar de chegar. Restaure antes de atualizar.',
    riskNoteEn: 'Motorola system updates may stop arriving. Restore before updating.',
  },
  {
    pkg: 'com.motorola.actions',
    name: 'Moto Actions (gestos)',
    brand: 'motorola',
    category: 'bloatware',
    tier: 'turbo',
    description: 'Gestos da Motorola (lanterna com chacoalhar, câmera com girar o pulso).',
    riskLevel: 'low',
    riskNote: 'Os gestos Moto (lanterna, câmera) param de funcionar.',
    riskNoteEn: 'Moto gestures (flashlight, camera twist) stop working.',
  },
  {
    pkg: 'com.motorola.motodisplay',
    name: 'Moto Display (peek)',
    brand: 'motorola',
    category: 'bloatware',
    tier: 'turbo',
    description: 'Prévia de notificações com a tela apagada, acordando o aparelho.',
    riskLevel: 'low',
    riskNote: 'A prévia de notificações na tela apagada (Moto Display) para.',
    riskNoteEn: 'Peek notifications on the off screen (Moto Display) stop.',
  },
  {
    pkg: 'com.motorola.securevault',
    name: 'Moto Secure',
    brand: 'motorola',
    category: 'bloatware',
    tier: 'turbo',
    description: 'Pasta segura e recursos extras de segurança da Motorola.',
    riskLevel: 'medium',
    riskNote: 'A pasta segura do Moto Secure deixa de abrir. Tire os arquivos de lá antes.',
    riskNoteEn: 'Moto Secure folder stops opening. Move your files out first.',
  },
  {
    pkg: 'com.google.android.apps.subscriptions.red',
    name: 'Google One',
    brand: 'all',
    category: 'bloatware',
    tier: 'turbo',
    description: 'App de assinatura/armazenamento Google pré-instalado.',
    riskLevel: 'low',
    riskNote: 'O app Google One some; a assinatura continua na conta.',
    riskNoteEn: 'Google One app disappears; subscription stays on the account.',
  },
  {
    pkg: 'com.google.android.apps.youtube.music',
    name: 'YouTube Music',
    brand: 'all',
    category: 'bloatware',
    tier: 'turbo',
    description: 'Player de música do Google pré-instalado.',
    riskLevel: 'low',
    riskNote: 'O YouTube Music some; música pelo YouTube/Chrome continua.',
    riskNoteEn: 'YouTube Music disappears; music via YouTube/Chrome still works.',
  },
  {
    pkg: 'com.google.android.videos',
    name: 'Google TV',
    brand: 'all',
    category: 'bloatware',
    tier: 'turbo',
    description: 'Loja/player de filmes do Google pré-instalado.',
    riskLevel: 'low',
    riskNote: 'O Google TV some; filmes comprados ficam na conta.',
    riskNoteEn: 'Google TV disappears; purchased movies stay on the account.',
  },
  {
    pkg: 'com.google.android.apps.magazines',
    name: 'Google Notícias',
    brand: 'all',
    category: 'bloatware',
    tier: 'turbo',
    description: 'Feed de notícias do Google pré-instalado com atualização em segundo plano.',
    riskLevel: 'low',
    riskNote: 'O Google Notícias some.',
    riskNoteEn: 'Google News disappears.',
  },
  {
    pkg: 'com.google.android.apps.books',
    name: 'Google Play Livros',
    brand: 'all',
    category: 'bloatware',
    tier: 'turbo',
    description: 'Leitor de livros do Google pré-instalado.',
    riskLevel: 'low',
    riskNote: 'O Play Livros some; livros ficam na conta.',
    riskNoteEn: 'Play Books disappears; books stay on the account.',
  },

  // =========================================================================
  // REALME / OPPO / ONEPLUS (ColorOS / Realme UI / OxygenOS)
  // =========================================================================
  {
    pkg: 'com.heytap.market',
    name: 'App Market (HeyTap)',
    brand: 'oppo_realme',
    category: 'bloatware',
    tier: 'safe',
    description: 'Loja de apps alternativa com notificações frequentes.',
    riskLevel: 'low',
    riskNote: 'Atualizações e avisos da loja HeyTap param.',
    riskNoteEn: 'HeyTap store updates/notices stop.',
  },
  {
    pkg: 'com.heytap.pictorial',
    name: 'Revista da Tela de Bloqueio',
    brand: 'oppo_realme',
    category: 'bloatware',
    tier: 'safe',
    description: 'Carrossel de imagens e anúncios na tela de bloqueio.',
    riskLevel: 'low',
    riskNote: 'A revista/carrossel da tela de bloqueio para de funcionar.',
    riskNoteEn: 'Lock-screen magazine/carousel stops working.',
  },
  {
    pkg: 'com.heytap.browser',
    name: 'Navegador HeyTap',
    brand: 'oppo_realme',
    category: 'bloatware',
    tier: 'safe',
    description: 'Navegador pré-instalado pesado com feed de notícias.',
    riskLevel: 'low',
    riskNote: 'Se ele for seu navegador padrão, links passam a abrir em outro navegador.',
    riskNoteEn: 'If it is your default browser, links will open in another browser.',
  },
  {
    pkg: 'com.nearme.gamecenter',
    name: 'Game Center',
    brand: 'oppo_realme',
    category: 'gaming_ar',
    tier: 'turbo',
    description: 'Central de jogos com promoções.',
    riskLevel: 'low',
    riskNote: 'A central de jogos/promocoes some.',
    riskNoteEn: 'The game center/promotions hub disappears.',
  },
  {
    pkg: 'com.oplus.crashbox',
    name: 'Oplus CrashBox',
    brand: 'oppo_realme',
    category: 'telemetry',
    tier: 'safe',
    description: 'Coleta de dumps e telemetria em segundo plano.',
  },
  {
    pkg: 'com.oplus.logkit',
    name: 'Oplus LogKit',
    brand: 'oppo_realme',
    category: 'telemetry',
    tier: 'safe',
    description: 'Ferramenta de logs de sistema.',
  },
  {
    pkg: 'com.finshell.wallet',
    name: 'FinShell Pay',
    brand: 'oppo_realme',
    category: 'partner',
    tier: 'safe',
    description: 'Carteira promocional pré-instalada.',
    riskLevel: 'medium',
    riskNote: 'Pagamentos pela carteira FinShell deixam de funcionar.',
    riskNoteEn: 'FinShell wallet payments stop working.',
  },
];

export const CAMERA_PACKAGES: Record<BrandId, string[]> = {
  samsung: ['com.sec.android.app.camera'],
  xiaomi: ['com.android.camera'],
  motorola: ['com.motorola.camera3', 'com.motorola.camera2'],
  oppo_realme: ['com.oplus.camera', 'com.oppo.camera'],
  google: ['com.google.android.GoogleCamera'],
  generic: ['com.android.camera2', 'com.android.camera'],
};

export const CORE_APPS_TO_COMPILE: Record<BrandId, string[]> = {
  samsung: [
    'com.sec.android.app.launcher',
    'com.android.systemui',
    'com.samsung.android.honeyboard',
    'com.sec.android.gallery3d',
    'com.android.settings',
  ],
  xiaomi: [
    'com.miui.home',
    'com.mi.android.globallauncher',
    'com.android.systemui',
    'com.google.android.inputmethod.latin',
    'com.miui.gallery',
    'com.android.settings',
  ],
  motorola: [
    'com.motorola.launcher3',
    'com.android.systemui',
    'com.google.android.inputmethod.latin',
    'com.android.settings',
  ],
  oppo_realme: [
    'com.oppo.launcher',
    'com.android.systemui',
    'com.google.android.inputmethod.latin',
    'com.android.settings',
  ],
  google: [
    'com.google.android.apps.nexuslauncher',
    'com.android.systemui',
    'com.google.android.inputmethod.latin',
    'com.android.settings',
  ],
  generic: [
    'com.android.launcher3',
    'com.android.systemui',
    'com.google.android.inputmethod.latin',
    'com.android.settings',
  ],
};

export const COMMON_USER_APPS_TO_COMPILE = [
  'com.whatsapp',
  'com.brave.browser',
  'com.android.chrome',
  'com.spotify.music',
  'com.google.android.gm',
  'org.telegram.messenger',
  'net.sourceforge.opencamera',
];

export function detectBrand(manufacturer: string, brand: string): { id: BrandId; label: string } {
  const m = `${manufacturer} ${brand}`.toLowerCase();
  if (m.includes('samsung')) return { id: 'samsung', label: 'Samsung (One UI)' };
  if (m.includes('xiaomi') || m.includes('redmi') || m.includes('poco')) {
    return { id: 'xiaomi', label: 'Xiaomi / Redmi / POCO' };
  }
  if (m.includes('motorola') || m.includes('moto')) return { id: 'motorola', label: 'Motorola' };
  if (m.includes('realme') || m.includes('oppo') || m.includes('oneplus')) {
    return { id: 'oppo_realme', label: 'Realme / OPPO / OnePlus' };
  }
  if (m.includes('google') || m.includes('pixel')) return { id: 'google', label: 'Google Pixel' };
  return { id: 'generic', label: manufacturer || 'Android' };
}

export function getBrandPostTips(brand: BrandId): { title: string; detail: string }[] {
  const common = [
    {
      title: 'Desative o Google Discover na tela inicial',
      detail:
        'Segure em um espaço vazio da tela inicial → Configurações da tela inicial → desligue "Google Discover / Página de mídia" para economizar ~100 MB de RAM.',
    },
    {
      title: 'Use papel de parede estático',
      detail:
        'Papéis de parede animados consomem de 50 MB a 90 MB de RAM continuamente e aquecem a GPU.',
    },
    {
      title: 'Mantenha pelo menos 20% de espaço livre',
      detail:
        'Armazenamento acima de 85% deixa a memória flash muito mais lenta e piora engasgos ao abrir apps e câmera.',
    },
  ];

  if (brand === 'samsung') {
    return [
      {
        title: 'Ajuste o RAM Plus (Samsung)',
        detail:
          'Vá em Configurações → Assistência do aparelho → Memória → RAM Plus. Em aparelhos de 4 GB RAM, use 2 GB (ou Desativado) e reinicie.',
      },
      {
        title: 'Câmera Samsung sem travar',
        detail:
          'Na Câmera (⚙️): Otimização inteligente = Mínimo, Otimizador de cena = OFF, HDR automático = OFF, HEIF/HEVC = OFF e vídeo em FHD 30fps.',
      },
      ...common,
    ];
  }

  if (brand === 'xiaomi') {
    return [
      {
        title: 'Desative a Extensão de Memória (MIUI / HyperOS)',
        detail:
          'Vá em Configurações → Configurações adicionais → Extensão de memória → selecione Desativado (ou 2 GB) e reinicie para reduzir travamentos de I/O.',
      },
      {
        title: 'Revogue anúncios nas Configurações',
        detail:
          'Em Senhas e segurança → Autorização e revogação, desative "msa" e "Daemon" se ainda aparecerem.',
      },
      ...common,
    ];
  }

  if (brand === 'motorola') {
    return [
      {
        title: 'Verifique o RAM Boost (Motorola)',
        detail:
          'Em Configurações → Sistema → Desempenho → RAM Boost, teste desativar ou reduzir caso note engasgos ao alternar apps.',
      },
      ...common,
    ];
  }

  if (brand === 'oppo_realme') {
    return [
      {
        title: 'Ajuste a Expansão de RAM (ColorOS / Realme UI)',
        detail:
          'Em Configurações → Sobre o dispositivo → RAM → Expansão de RAM, mantenha no mínimo ou desativado em aparelhos com armazenamento quase cheio.',
      },
      ...common,
    ];
  }

  return common;
}
