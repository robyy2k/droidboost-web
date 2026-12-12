import { Adb, AdbDaemonTransport } from '@yume-chan/adb';
import { AdbDaemonWebUsbDeviceManager } from '@yume-chan/adb-daemon-webusb';
import AdbWebCredentialStore from '@yume-chan/adb-credential-web';
import {
  BACKGROUND_PROTECTED_PACKAGES,
  BACKGROUND_RESTRICT_CANDIDATES,
  CAMERA_PACKAGES,
  COMMON_USER_APPS_TO_COMPILE,
  CORE_APPS_TO_COMPILE,
  DEBLOAT_DATABASE,
  VITAL_PACKAGES,
  detectBrand,
  type BrandId,
  type DebloatEntry,
} from '../data/debloatDb';

export interface DeviceDiagnostics {
  serial: string;
  manufacturer: string;
  brandRaw: string;
  brandId: BrandId;
  brandLabel: string;
  model: string;
  androidVersion: string;
  sdkVersion: string;
  ramTotalMB: number;
  ramFreeMB: number;
  ramAvailableMB: number;
  ramUsedMB: number;
  swapTotalMB: number;
  swapUsedMB: number;
  storageTotalGB: number;
  storageUsedGB: number;
  storageAvailGB: number;
  storagePercent: number;
  batteryLevel: number;
  batteryTempC: number;
  animationScale: string;
  ramPlusMB: string | null;
  activePackages: string[];
  disabledPackages: string[];
  thirdPartyPackages: string[];
  secondaryUsers: { id: number; name: string }[];
  detectedDebloat: DebloatEntry[];
  detectedBgCandidates: { pkg: string; name: string }[];
  timestamp: string;
}

export interface StorageAppItem {
  pkg: string;
  totalMB: number;
  appMB: number;
  dataMB: number;
  isDisabled: boolean;
  isThirdParty: boolean;
  isProtected: boolean;
}

export interface OptimizeOptions {
  profile: 'safe' | 'turbo' | 'custom';
  selectedDebloatPkgs: string[];
  reduceAnimations: boolean;
  disableWindowBlurs: boolean;
  restrictBackground: boolean;
  compileCoreApps: boolean;
  compileCameraSpeed: boolean;
  adjustRamPlus2GB: boolean;
}

export interface OptimizationResult {
  before: DeviceDiagnostics;
  after: DeviceDiagnostics;
  removedCount: number;
  bgRestrictedCount: number;
  compiledCount: number;
  cacheFreedMB: number;
  backupKey: string;
}

export interface BackupRecord {
  id: string;
  createdAt: string;
  model: string;
  serial: string;
  brandLabel: string;
  packages: string[];
}

export type LogLevel = 'info' | 'success' | 'warn' | 'error';

export interface LogEntry {
  time: string;
  level: LogLevel;
  message: string;
}

const BACKUP_STORAGE_KEY = 'droidboost_backups_v1';

export function isWebUsbSupported(): boolean {
  return typeof navigator !== 'undefined' && Boolean(AdbDaemonWebUsbDeviceManager.BROWSER);
}

export function loadBackups(): BackupRecord[] {
  try {
    const raw = localStorage.getItem(BACKUP_STORAGE_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

export function saveBackup(diag: DeviceDiagnostics): BackupRecord {
  const record: BackupRecord = {
    id: `${diag.serial}_${Date.now()}`,
    createdAt: new Date().toISOString(),
    model: diag.model,
    serial: diag.serial,
    brandLabel: diag.brandLabel,
    packages: [...diag.activePackages].sort(),
  };
  const existing = loadBackups();
  const updated = [record, ...existing].slice(0, 10);
  try {
    localStorage.setItem(BACKUP_STORAGE_KEY, JSON.stringify(updated));
  } catch {
    // ignore quota errors
  }
  return record;
}

export interface OptimizerDriver {
  isDemo: boolean;
  shell(cmd: string): Promise<string>;
  getProp(key: string): Promise<string>;
  reboot(): Promise<void>;
  close(): Promise<void>;
}

const credentialStore = new AdbWebCredentialStore('DroidBoost Web');

export async function connectRealDevice(): Promise<OptimizerDriver> {
  const manager = AdbDaemonWebUsbDeviceManager.BROWSER;
  if (!manager) {
    throw new Error(
      'Seu navegador não suporta WebUSB. Use Google Chrome, Microsoft Edge, Brave ou Opera no computador.'
    );
  }

  const device = await manager.requestDevice();
  if (!device) {
    throw new Error('Nenhum dispositivo selecionado.');
  }

  let connection;
  try {
    connection = await device.connect();
  } catch (err) {
    const msg = err instanceof Error ? err.message : String(err);
    if (msg.toLowerCase().includes('claim') || msg.toLowerCase().includes('busy') || msg.toLowerCase().includes('access')) {
      throw new Error(
        'A porta USB está ocupada por outro programa (provavelmente o servidor ADB do PC). Feche outros programas ou rode "adb kill-server" no terminal e tente novamente.'
      );
    }
    throw err;
  }

  const transport = await AdbDaemonTransport.authenticate({
    serial: device.serial,
    connection,
    credentialStore,
  });

  const adb = new Adb(transport);

  return {
    isDemo: false,
    async shell(cmd: string) {
      return adb.subprocess.noneProtocol.spawnWaitText(cmd);
    },
    async getProp(key: string) {
      return (await adb.getProp(key)).trim();
    },
    async reboot() {
      await adb.power.reboot();
    },
    async close() {
      await adb.close();
    },
  };
}

/**
 * Driver de demonstração fiel para testar toda a interface sem conectar um aparelho físico.
 */
export function createDemoDriver(): OptimizerDriver {
  let optimized = false;
  let activePkgs = new Set<string>([
    'com.android.systemui',
    'com.sec.android.app.launcher',
    'com.samsung.android.honeyboard',
    'com.sec.android.app.camera',
    'com.sec.android.gallery3d',
    'com.whatsapp',
    'com.google.android.gm',
    'com.brave.browser',
    'com.spotify.music',
    'com.shopee.br',
    'com.instagram.android',
    'com.zhiliaoapp.musically',
    'com.amazon.mShop.android.shopping',
    'com.samsung.android.dqagent',
    'com.sec.android.diagmonagent',
    'com.samsung.android.knox.analytics.uploader',
    'com.samsung.android.rubin.app',
    'com.samsung.android.beaconmanager',
    'com.samsung.gpuwatchapp',
    'com.samsung.storyservice',
    'com.samsung.android.voc',
    'com.samsung.android.game.gos',
    'com.samsung.android.game.gamehome',
    'com.samsung.android.aremoji',
    'com.facebook.appmanager',
    'com.facebook.services',
    'com.google.android.feedback',
  ]);
  let disabledPkgs = new Set<string>([
    'jp.pokemon.pokemontcgp',
    'com.dts.freefireth',
  ]);
  let animScale = '1.0';
  let ramPlus = '4096';

  const delay = (ms: number) => new Promise((r) => setTimeout(r, ms));

  return {
    isDemo: true,
    async getProp(key: string) {
      await delay(20);
      if (key === 'ro.product.manufacturer') return 'samsung';
      if (key === 'ro.product.brand') return 'samsung';
      if (key === 'ro.product.model') return 'SM-A176B (Modo Demo)';
      if (key === 'ro.build.version.release') return '16';
      if (key === 'ro.build.version.sdk') return '36';
      if (key === 'ro.serialno') return 'DEMO-GALAXY-A17';
      return '';
    },
    async shell(cmd: string) {
      await delay(60);
      if (cmd.startsWith('cat /proc/meminfo')) {
        return optimized
          ? `MemTotal:        3532808 kB\nMemFree:          385000 kB\nMemAvailable:    1290000 kB\nSwapTotal:       2097152 kB\nSwapFree:        1490000 kB\n`
          : `MemTotal:        3532808 kB\nMemFree:          125248 kB\nMemAvailable:     740528 kB\nSwapTotal:       4194300 kB\nSwapFree:        1814488 kB\n`;
      }
      if (cmd.startsWith('df -k /data')) {
        const used = optimized ? 81000000 : 94000000;
        const avail = 109000000 - used;
        const pct = Math.round((used / 109000000) * 100);
        return `Filesystem 1K-blocks Used Available Use% Mounted on\n/dev/block/dm-60 109000000 ${used} ${avail} ${pct}% /data\n`;
      }
      if (cmd.startsWith('dumpsys battery')) {
        return `  level: 68\n  temperature: ${optimized ? 335 : 392}\n`;
      }
      if (cmd.startsWith('settings get global window_animation_scale')) return animScale;
      if (cmd.startsWith('settings get global ram_expand_size')) return ramPlus;
      if (cmd.startsWith('settings put global window_animation_scale')) {
        animScale = cmd.split(' ').pop() || '0.5';
        return '';
      }
      if (cmd.startsWith('settings put global ram_expand_size')) {
        ramPlus = cmd.split(' ').pop() || '2048';
        return '';
      }
      if (cmd.startsWith('pm list packages -e --user 0')) {
        return Array.from(activePkgs).map((p) => `package:${p}`).join('\n');
      }
      if (cmd.startsWith('pm list packages -d --user 0')) {
        return Array.from(disabledPkgs).map((p) => `package:${p}`).join('\n');
      }
      if (cmd.startsWith('pm list packages -e -3 --user 0')) {
        return ['com.whatsapp', 'com.brave.browser', 'com.spotify.music', 'com.shopee.br', 'com.instagram.android', 'com.zhiliaoapp.musically', 'com.amazon.mShop.android.shopping']
          .filter((p) => activePkgs.has(p))
          .map((p) => `package:${p}`)
          .join('\n');
      }
      if (cmd.startsWith('pm list users')) {
        return `Users:\n\tUserInfo{0:Proprietário:4c13} running\n`;
      }
      if (cmd.startsWith('pm uninstall')) {
        const pkg = cmd.split(' ').pop() || '';
        activePkgs.delete(pkg);
        disabledPkgs.delete(pkg);
        optimized = true;
        return 'Success';
      }
      if (cmd.startsWith('cmd package install-existing') || cmd.startsWith('pm enable')) {
        const pkg = cmd.split(' ').pop() || '';
        activePkgs.add(pkg);
        optimized = false;
        return 'Package restored';
      }
      if (cmd.startsWith('cmd package compile')) {
        optimized = true;
        return 'Success';
      }
      if (cmd.startsWith('dumpsys diskstats')) {
        return `Package Names: ["jp.pokemon.pokemontcgp","com.spotify.music","com.zhiliaoapp.musically","com.instagram.android","com.dts.freefireth","com.shopee.br","com.whatsapp"]
App Sizes: [837000000,189000000,1000000000,608000000,673000000,386000000,255000000]
App Data Sizes: [3606000000,3818000000,1438000000,1252000000,1036000000,405000000,1249000000]
App Cache Sizes: [0,0,0,0,0,0,0]`;
      }
      return '';
    },
    async reboot() {
      await delay(300);
    },
    async close() {},
  };
}

function parseKb(meminfo: string, key: string): number {
  const match = meminfo.match(new RegExp(`^${key}:\\s+(\\d+)\\s+kB`, 'm'));
  return match ? Math.round(parseInt(match[1], 10) / 1024) : 0;
}

function parsePackages(output: string): string[] {
  return output
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter((line) => line.startsWith('package:'))
    .map((line) => line.replace(/^package:/, '').trim())
    .filter(Boolean)
    .sort();
}

export async function collectDiagnostics(driver: OptimizerDriver): Promise<DeviceDiagnostics> {
  const [
    manufacturer,
    brandRaw,
    model,
    androidVersion,
    sdkVersion,
    serialProp,
    meminfo,
    dfOut,
    batteryOut,
    animScale,
    ramPlusOut,
    activeOut,
    disabledOut,
    thirdPartyOut,
    usersOut,
  ] = await Promise.all([
    driver.getProp('ro.product.manufacturer'),
    driver.getProp('ro.product.brand'),
    driver.getProp('ro.product.model'),
    driver.getProp('ro.build.version.release'),
    driver.getProp('ro.build.version.sdk'),
    driver.getProp('ro.serialno'),
    driver.shell('cat /proc/meminfo'),
    driver.shell('df -k /data'),
    driver.shell('dumpsys battery'),
    driver.shell('settings get global window_animation_scale'),
    driver.shell('settings get global ram_expand_size'),
    driver.shell('pm list packages -e --user 0'),
    driver.shell('pm list packages -d --user 0'),
    driver.shell('pm list packages -e -3 --user 0'),
    driver.shell('pm list users'),
  ]);

  const { id: brandId, label: brandLabel } = detectBrand(manufacturer, brandRaw);

  const ramTotalMB = parseKb(meminfo, 'MemTotal');
  const ramFreeMB = parseKb(meminfo, 'MemFree');
  const ramAvailableMB = parseKb(meminfo, 'MemAvailable');
  const ramUsedMB = Math.max(0, ramTotalMB - ramAvailableMB);
  const swapTotalMB = parseKb(meminfo, 'SwapTotal');
  const swapFreeMB = parseKb(meminfo, 'SwapFree');
  const swapUsedMB = Math.max(0, swapTotalMB - swapFreeMB);

  // Parse df -k /data
  let storageTotalGB = 0;
  let storageUsedGB = 0;
  let storageAvailGB = 0;
  let storagePercent = 0;
  const dfLines = dfOut.trim().split(/\r?\n/);
  if (dfLines.length >= 2) {
    const cols = dfLines[dfLines.length - 1].trim().split(/\s+/);
    if (cols.length >= 5) {
      const totalK = parseInt(cols[1], 10) || 0;
      const usedK = parseInt(cols[2], 10) || 0;
      const availK = parseInt(cols[3], 10) || 0;
      storageTotalGB = +(totalK / (1024 * 1024)).toFixed(1);
      storageUsedGB = +(usedK / (1024 * 1024)).toFixed(1);
      storageAvailGB = +(availK / (1024 * 1024)).toFixed(1);
      storagePercent = parseInt(cols[4].replace('%', ''), 10) || 0;
    }
  }

  // Parse battery
  const levelMatch = batteryOut.match(/level:\s*(\d+)/);
  const tempMatch = batteryOut.match(/temperature:\s*(\d+)/);
  const batteryLevel = levelMatch ? parseInt(levelMatch[1], 10) : 0;
  const batteryTempC = tempMatch ? +(parseInt(tempMatch[1], 10) / 10).toFixed(1) : 0;

  const activePackages = parsePackages(activeOut);
  const disabledPackages = parsePackages(disabledOut);
  const thirdPartyPackages = parsePackages(thirdPartyOut);
  const activeSet = new Set(activePackages);

  // Secondary users (ex.: Pasta Segura 150, Dual Messenger 95/999)
  const secondaryUsers: { id: number; name: string }[] = [];
  for (const line of usersOut.split(/\r?\n/)) {
    const m = line.match(/UserInfo\{(\d+):([^:}]+):/);
    if (m) {
      const uid = parseInt(m[1], 10);
      if (uid !== 0) {
        secondaryUsers.push({ id: uid, name: m[2] });
      }
    }
  }

  // Filtra debloat realmente presente no celular + marca compatível + nunca vital
  const detectedDebloat = DEBLOAT_DATABASE.filter(
    (entry) =>
      activeSet.has(entry.pkg) &&
      !VITAL_PACKAGES.has(entry.pkg) &&
      (entry.brand === 'all' || entry.brand === brandId)
  );

  // Candidatos a restrição em 2º plano instalados
  const detectedBgCandidates = Object.entries(BACKGROUND_RESTRICT_CANDIDATES)
    .filter(([pkg]) => activeSet.has(pkg) && !BACKGROUND_PROTECTED_PACKAGES.has(pkg))
    .map(([pkg, name]) => ({ pkg, name }));

  const ramPlusClean = ramPlusOut.trim();

  return {
    serial: serialProp || 'USB-DEVICE',
    manufacturer: manufacturer || 'Android',
    brandRaw: brandRaw || '',
    brandId,
    brandLabel,
    model: model || 'Dispositivo Android',
    androidVersion: androidVersion || '?',
    sdkVersion: sdkVersion || '?',
    ramTotalMB,
    ramFreeMB,
    ramAvailableMB,
    ramUsedMB,
    swapTotalMB,
    swapUsedMB,
    storageTotalGB,
    storageUsedGB,
    storageAvailGB,
    storagePercent,
    batteryLevel,
    batteryTempC,
    animationScale: animScale.trim() === 'null' || !animScale.trim() ? '1.0' : animScale.trim(),
    ramPlusMB: ramPlusClean && ramPlusClean !== 'null' && /^\d+$/.test(ramPlusClean) ? ramPlusClean : null,
    activePackages,
    disabledPackages,
    thirdPartyPackages,
    secondaryUsers,
    detectedDebloat,
    detectedBgCandidates,
    timestamp: new Date().toISOString(),
  };
}

export async function collectStorageHogs(
  driver: OptimizerDriver,
  diag: DeviceDiagnostics
): Promise<StorageAppItem[]> {
  const out = await driver.shell('dumpsys diskstats');
  let pkgNames: string[] = [];
  let appSizes: number[] = [];
  let dataSizes: number[] = [];
  let cacheSizes: number[] = [];

  for (const line of out.split(/\r?\n/)) {
    try {
      if (line.startsWith('Package Names:')) {
        pkgNames = JSON.parse(line.split('Package Names:')[1].trim());
      } else if (line.startsWith('App Sizes:')) {
        appSizes = JSON.parse(line.split('App Sizes:')[1].trim());
      } else if (line.startsWith('App Data Sizes:')) {
        dataSizes = JSON.parse(line.split('App Data Sizes:')[1].trim());
      } else if (line.startsWith('App Cache Sizes:')) {
        cacheSizes = JSON.parse(line.split('App Cache Sizes:')[1].trim());
      }
    } catch {
      // ignore parse errors on partial lines
    }
  }

  const disabledSet = new Set(diag.disabledPackages);
  const thirdSet = new Set(diag.thirdPartyPackages);

  const items: StorageAppItem[] = [];
  for (let i = 0; i < pkgNames.length; i++) {
    const pkg = pkgNames[i];
    const appB = appSizes[i] || 0;
    const dataB = dataSizes[i] || 0;
    const cacheB = cacheSizes[i] || 0;
    const totalMB = +((appB + dataB + cacheB) / 1_000_000).toFixed(1);
    if (totalMB < 50) continue;
    const isDisabled = disabledSet.has(pkg);
    const isThirdParty = thirdSet.has(pkg) || isDisabled;
    if (!isThirdParty && !isDisabled) continue;

    items.push({
      pkg,
      totalMB,
      appMB: +(appB / 1_000_000).toFixed(1),
      dataMB: +((dataB + cacheB) / 1_000_000).toFixed(1),
      isDisabled,
      isThirdParty,
      isProtected: VITAL_PACKAGES.has(pkg) || BACKGROUND_PROTECTED_PACKAGES.has(pkg),
    });
  }

  return items.sort((a, b) => b.totalMB - a.totalMB).slice(0, 30);
}

async function freeStorageMB(driver: OptimizerDriver): Promise<number> {
  const out = await driver.shell('df -k /data');
  const lines = out.trim().split(/\r?\n/);
  if (lines.length < 2) return 0;
  const cols = lines[lines.length - 1].trim().split(/\s+/);
  const availK = parseInt(cols[3], 10) || 0;
  return availK / 1024;
}

export async function runOneClickOptimization(
  driver: OptimizerDriver,
  before: DeviceDiagnostics,
  options: OptimizeOptions,
  onProgress: (percent: number, stage: string) => void,
  onLog: (level: LogLevel, message: string) => void
): Promise<OptimizationResult> {
  // 1. Backup automático
  onProgress(5, 'Criando backup de segurança dos pacotes ativos...');
  const backup = saveBackup(before);
  onLog('success', `Backup salvo (${backup.packages.length} pacotes ativos registrados).`);

  // 2. Debloat seguro
  let pkgsToRemove: string[] = [];
  if (options.profile === 'custom') {
    pkgsToRemove = options.selectedDebloatPkgs;
  } else if (options.profile === 'safe') {
    pkgsToRemove = before.detectedDebloat.filter((d) => d.tier === 'safe').map((d) => d.pkg);
  } else {
    pkgsToRemove = before.detectedDebloat.map((d) => d.pkg);
  }

  // Trava final anti-bootloop
  pkgsToRemove = pkgsToRemove.filter((pkg) => !VITAL_PACKAGES.has(pkg));

  let removedCount = 0;
  if (pkgsToRemove.length > 0) {
    onProgress(15, `Removendo ${pkgsToRemove.length} bloatwares seguros...`);
    for (let i = 0; i < pkgsToRemove.length; i++) {
      const pkg = pkgsToRemove[i];
      const pct = 15 + Math.round(((i + 1) / pkgsToRemove.length) * 35);
      onProgress(pct, `Debloat (${i + 1}/${pkgsToRemove.length}): ${pkg}`);
      const res = await driver.shell(`pm uninstall -k --user 0 ${pkg}`);
      if (res.includes('Success')) {
        removedCount++;
        onLog('success', `Removido (user 0): ${pkg}`);
      } else {
        const res2 = await driver.shell(`pm disable-user --user 0 ${pkg}`);
        if (res2.includes('disabled-user')) {
          removedCount++;
          onLog('success', `Desativado (user 0): ${pkg}`);
        } else {
          onLog('warn', `Ignorado (${pkg}): protegido pelo sistema.`);
        }
      }
    }
  } else {
    onLog('info', 'Nenhum bloatware pendente para remover neste perfil.');
  }

  // 3. Ajustes de fluidez e interface
  onProgress(55, 'Aplicando ajustes de fluidez e animações...');
  if (options.reduceAnimations) {
    await driver.shell('settings put global window_animation_scale 0.5');
    await driver.shell('settings put global transition_animation_scale 0.5');
    await driver.shell('settings put global animator_duration_scale 0.5');
    onLog('success', 'Escalas de animação reduzidas para 0.5x.');
  }

  if (options.disableWindowBlurs) {
    await driver.shell('settings put global disable_window_blurs 1');
    onLog('success', 'Desfoques pesados de janela desativados (menor carga na GPU).');
  }

  if (options.adjustRamPlus2GB && before.brandId === 'samsung' && before.ramPlusMB === '4096') {
    await driver.shell('settings put global ram_expand_size 2048');
    onLog('info', 'RAM Plus sugerido para 2048 MB (confirme em Assistência do aparelho → Memória).');
  }

  // 4. Restrição de execução em segundo plano
  let bgRestrictedCount = 0;
  if (options.restrictBackground && before.detectedBgCandidates.length > 0) {
    onProgress(65, 'Restringindo apps pesados em segundo plano...');
    for (const item of before.detectedBgCandidates) {
      if (BACKGROUND_PROTECTED_PACKAGES.has(item.pkg)) continue;
      await driver.shell(`cmd appops set ${item.pkg} RUN_IN_BACKGROUND ignore`);
      await driver.shell(`cmd appops set ${item.pkg} RUN_ANY_IN_BACKGROUND ignore`);
      bgRestrictedCount++;
      onLog('success', `2º plano restrito: ${item.name} (${item.pkg})`);
    }
  }

  // 5. Compilação AOT de apps principais e câmera
  let compiledCount = 0;
  const activeSet = new Set(before.activePackages);
  if (options.compileCoreApps) {
    const coreTargets = [
      ...(CORE_APPS_TO_COMPILE[before.brandId] || CORE_APPS_TO_COMPILE.generic),
      ...COMMON_USER_APPS_TO_COMPILE,
    ].filter((pkg) => activeSet.has(pkg));

    const uniqueTargets = Array.from(new Set(coreTargets));
    for (let i = 0; i < uniqueTargets.length; i++) {
      const pkg = uniqueTargets[i];
      const pct = 72 + Math.round(((i + 1) / Math.max(1, uniqueTargets.length)) * 18);
      onProgress(pct, `Compilando perfil (${i + 1}/${uniqueTargets.length}): ${pkg}`);
      const out = await driver.shell(`cmd package compile -m speed-profile -f ${pkg}`);
      if (out.includes('Success')) {
        compiledCount++;
        onLog('success', `Otimizado (speed-profile): ${pkg}`);
      }
    }
  }

  if (options.compileCameraSpeed) {
    const camTargets = (CAMERA_PACKAGES[before.brandId] || CAMERA_PACKAGES.generic).filter((p) =>
      activeSet.has(p)
    );
    for (const camPkg of camTargets) {
      onProgress(92, `Compilando câmera nativa em modo speed: ${camPkg}`);
      const out = await driver.shell(`cmd package compile -m speed -f ${camPkg}`);
      if (out.includes('Success')) {
        compiledCount++;
        onLog('success', `Câmera compilada em modo speed: ${camPkg}`);
      }
    }
  }

  // 6. Limpeza de cache de todos os apps (não apaga dados nem login)
  onProgress(94, 'Limpando cache de todos os apps...');
  const freeBeforeMB = await freeStorageMB(driver);
  await driver.shell('pm trim-caches 999999999999');
  const freeAfterMB = await freeStorageMB(driver);
  const cacheFreedMB = Math.max(0, Math.round(freeAfterMB - freeBeforeMB));
  onLog(
    'success',
    cacheFreedMB > 0
      ? `Cache de todos os apps limpo: ~${cacheFreedMB} MB de espaço livre a mais.`
      : 'Cache de todos os apps limpo (sem ganho mensurável de espaço livre).'
  );

  // 7. Novo diagnóstico pós-otimização
  onProgress(96, 'Medindo ganho de RAM e atualizando diagnóstico...');
  const after = await collectDiagnostics(driver);
  onProgress(100, 'Otimização concluída com sucesso!');
  onLog('success', 'Relatório Antes vs. Depois pronto.');

  return {
    before,
    after,
    removedCount,
    bgRestrictedCount,
    compiledCount,
    cacheFreedMB,
    backupKey: backup.id,
  };
}

export async function restoreFromBackup(
  driver: OptimizerDriver,
  backup: BackupRecord,
  onProgress: (percent: number, stage: string) => void,
  onLog: (level: LogLevel, message: string) => void
): Promise<void> {
  onProgress(5, 'Iniciando restauração de pacotes...');
  const currentOut = await driver.shell('pm list packages -e --user 0');
  const currentSet = new Set(parsePackages(currentOut));

  const missing = backup.packages.filter((pkg) => !currentSet.has(pkg));
  onLog('info', `${missing.length} pacotes serão reativados para o usuário 0.`);

  for (let i = 0; i < missing.length; i++) {
    const pkg = missing[i];
    const pct = 10 + Math.round(((i + 1) / Math.max(1, missing.length)) * 75);
    onProgress(pct, `Restaurando (${i + 1}/${missing.length}): ${pkg}`);
    await driver.shell(`cmd package install-existing --user 0 ${pkg}`);
    await driver.shell(`pm enable --user 0 ${pkg}`);
    onLog('success', `Restaurado: ${pkg}`);
  }

  onProgress(90, 'Restaurando animações e desfoques padrão...');
  await driver.shell('settings put global window_animation_scale 1.0');
  await driver.shell('settings put global transition_animation_scale 1.0');
  await driver.shell('settings put global animator_duration_scale 1.0');
  await driver.shell('settings delete global disable_window_blurs');

  // Libera background de candidatos padrão
  for (const pkg of Object.keys(BACKGROUND_RESTRICT_CANDIDATES)) {
    if (currentSet.has(pkg)) {
      await driver.shell(`cmd appops set ${pkg} RUN_IN_BACKGROUND allow`);
      await driver.shell(`cmd appops set ${pkg} RUN_ANY_IN_BACKGROUND allow`);
    }
  }

  onProgress(100, 'Restauração concluída!');
  onLog('success', 'Todos os pacotes e ajustes padrão foram restaurados.');
}

export async function uninstallUserPackages(
  driver: OptimizerDriver,
  pkgs: string[],
  onLog: (level: LogLevel, message: string) => void
): Promise<number> {
  let count = 0;
  for (const pkg of pkgs) {
    if (VITAL_PACKAGES.has(pkg)) {
      onLog('warn', `Bloqueado por segurança: ${pkg}`);
      continue;
    }
    await driver.shell(`pm clear --user 0 ${pkg}`);
    const out = await driver.shell(`pm uninstall ${pkg}`);
    if (out.includes('Success')) {
      count++;
      onLog('success', `Desinstalado completamente: ${pkg}`);
    } else {
      const out2 = await driver.shell(`pm uninstall --user 0 ${pkg}`);
      if (out2.includes('Success')) {
        count++;
        onLog('success', `Removido para usuário 0: ${pkg}`);
      } else {
        onLog('error', `Não foi possível remover ${pkg}: ${out2.trim() || out.trim()}`);
      }
    }
  }
  return count;
}
