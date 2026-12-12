import { useEffect, useMemo, useState } from 'react';
import {
  Activity, AlertTriangle, Battery, CalendarClock, CheckCircle2, Download, Eye,
  FolderOpen, HardDrive, History, Info, Languages, Layers, Play, Power, RefreshCw,
  RotateCcw, ShieldCheck, Smartphone, Sparkles, Terminal, Trash2, Usb, X, Zap,
} from 'lucide-react';
import { getBrandPostTips, type DebloatEntry } from './data/debloatDb';
import { STRINGS, loadLang, saveLang, type Lang } from './i18n';
import Landing, { APK_URL } from './components/Landing';
import { addHistory, clearHistory, loadHistory, type HistoryEntry } from './services/history';
import {
  buildPlan, collectBatteryRanking, collectDiagnostics, collectStorageHogs,
  connectRealDevice, createDemoDriver, deleteLargeFiles, isWebUsbSupported,
  loadBackups, restoreFromBackup, restrictBackgroundPackages, runOneClickOptimization,
  saveBackup, scanLargeFiles, uninstallUserPackages,
  type BackupRecord, type BatteryAppItem, type DeviceDiagnostics, type LargeFileItem,
  type LogEntry, type LogLevel, type OptimizationPlan, type OptimizationResult,
  type OptimizerDriver, type ProfileId, type StorageAppItem,
} from './services/adbClient';

type ViewId = 'landing' | 'optimizer' | 'history';
type TabId = 'optimize' | 'storage' | 'battery' | 'backup' | 'history';

function formatMB(mb: number): string {
  return mb >= 1024 ? `${(mb / 1024).toFixed(1)} GB` : `${Math.round(mb)} MB`;
}

function downloadTextFile(filename: string, content: string) {
  const blob = new Blob([content], { type: 'text/plain;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  a.click();
  URL.revokeObjectURL(url);
}

export default function App() {
  const webUsbOk = useMemo(() => isWebUsbSupported(), []);
  const [lang, setLang] = useState<Lang>(() => loadLang());
  const t = STRINGS[lang];
  const [view, setView] = useState<ViewId>('landing');

  const [driver, setDriver] = useState<OptimizerDriver | null>(null);
  const [diag, setDiag] = useState<DeviceDiagnostics | null>(null);
  const [connecting, setConnecting] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const [activeTab, setActiveTab] = useState<TabId>('optimize');
  const [profile, setProfile] = useState<ProfileId>('balanced');
  const [customSelected, setCustomSelected] = useState<Set<string>>(new Set());

  const [reduceAnimations, setReduceAnimations] = useState(true);
  const [disableWindowBlurs, setDisableWindowBlurs] = useState(true);
  const [restrictBackground, setRestrictBackground] = useState(true);
  const [compileCoreApps, setCompileCoreApps] = useState(true);
  const [compileCameraSpeed, setCompileCameraSpeed] = useState(true);
  const [adjustRamPlus2GB, setAdjustRamPlus2GB] = useState(true);

  const [busy, setBusy] = useState(false);
  const [progress, setProgress] = useState(0);
  const [stage, setStage] = useState('');
  const [logs, setLogs] = useState<LogEntry[]>([]);
  const [result, setResult] = useState<OptimizationResult | null>(null);

  // Prévia
  const [preview, setPreview] = useState<OptimizationPlan | null>(null);
  const [previewRemove, setPreviewRemove] = useState<Set<string>>(new Set());
  const [previewRestrict, setPreviewRestrict] = useState<Set<string>>(new Set());
  const [ackRisk, setAckRisk] = useState(false);

  // Espaço / arquivos / bateria
  const [storageApps, setStorageApps] = useState<StorageAppItem[]>([]);
  const [loadingStorage, setLoadingStorage] = useState(false);
  const [selectedUninstall, setSelectedUninstall] = useState<Set<string>>(new Set());
  const [largeFiles, setLargeFiles] = useState<LargeFileItem[] | null>(null);
  const [scanningFiles, setScanningFiles] = useState(false);
  const [selectedFiles, setSelectedFiles] = useState<Set<string>>(new Set());
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [batteryApps, setBatteryApps] = useState<BatteryAppItem[] | null>(null);
  const [loadingBattery, setLoadingBattery] = useState(false);
  const [selectedBattery, setSelectedBattery] = useState<Set<string>>(new Set());

  const [backups, setBackups] = useState<BackupRecord[]>(() => loadBackups());
  const [history, setHistory] = useState<HistoryEntry[]>(() => loadHistory());

  useEffect(() => { saveLang(lang); }, [lang]);

  const pushLog = (level: LogLevel, message: string) => {
    const time = new Date().toLocaleTimeString(lang === 'en' ? 'en-US' : 'pt-BR', { hour12: false });
    setLogs((prev) => [...prev, { time, level, message }]);
  };

  const applyProfileDefaults = (p: ProfileId) => {
    setProfile(p);
    // Regras documentadas na UI; toggles refletem o perfil (usuário pode ajustar).
    setReduceAnimations(true);
    setDisableWindowBlurs(true);
    setRestrictBackground(true);
    setCompileCoreApps(true); // AOT ligado em todos; destaque no Jogar
    setCompileCameraSpeed(p === 'turbo' || p === 'gaming');
    setAdjustRamPlus2GB(true);
  };

  const handleConnect = async (demo = false) => {
    setErrorMsg(null);
    setConnecting(true);
    setResult(null);
    setLogs([]);
    try {
      const drv = demo ? createDemoDriver() : await connectRealDevice();
      setDriver(drv);
      pushLog('info', demo
        ? (lang === 'en' ? 'Connected in Demo Mode.' : 'Conectado em Modo Demonstração.')
        : (lang === 'en' ? 'USB device authorized via WebADB.' : 'Dispositivo USB autorizado via WebADB.'));
      const info = await collectDiagnostics(drv);
      setDiag(info);
      setCustomSelected(new Set(info.detectedDebloat.filter((d) => d.tier === 'safe').map((d) => d.pkg)));
      pushLog('success', lang === 'en'
        ? `Detected: ${info.model} (${info.brandLabel}) • Android ${info.androidVersion} • ${info.activePackages.length} active packages.`
        : `Detectado: ${info.model} (${info.brandLabel}) • Android ${info.androidVersion} • ${info.activePackages.length} pacotes ativos.`);
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : String(err));
      setDriver(null);
      setDiag(null);
    } finally {
      setConnecting(false);
    }
  };

  const handleDisconnect = async () => {
    if (driver) { try { await driver.close(); } catch { /* ignore */ } }
    setDriver(null); setDiag(null); setResult(null);
    setStorageApps([]); setSelectedUninstall(new Set());
    setLargeFiles(null); setBatteryApps(null); setPreview(null);
    setLogs([]); setProgress(0); setStage('');
  };

  const handleRefreshDiag = async () => {
    if (!driver || busy) return;
    setBusy(true);
    setStage(lang === 'en' ? 'Refreshing diagnostics...' : 'Atualizando diagnóstico...');
    try {
      setDiag(await collectDiagnostics(driver));
      pushLog('info', lang === 'en' ? 'Diagnostics refreshed.' : 'Diagnóstico atualizado.');
    } catch (err) {
      pushLog('error', `${err instanceof Error ? err.message : String(err)}`);
    } finally { setBusy(false); setStage(''); }
  };

  const plan = useMemo(
    () => (diag ? buildPlan(diag, profile, customSelected) : null),
    [diag, profile, customSelected]
  );

  const openPreview = () => {
    if (!plan) return;
    setPreview(plan);
    setPreviewRemove(new Set(plan.remove.map((d) => d.pkg)));
    setPreviewRestrict(new Set(restrictBackground ? plan.restrict.map((r) => r.pkg) : []));
    setAckRisk(false);
  };

  const previewHasRisk = useMemo(
    () => !!preview?.remove.some((d) => d.riskLevel && previewRemove.has(d.pkg)),
    [preview, previewRemove]
  );
  const needsAck = profile === 'turbo' || profile === 'gaming' || previewHasRisk;

  const handleRunOptimize = async () => {
    if (!driver || !diag || busy || !preview) return;
    setBusy(true);
    setResult(null);
    setProgress(0);
    setLogs([]);
    try {
      const optResult = await runOneClickOptimization(
        driver, diag,
        {
          profile,
          selectedDebloatPkgs: Array.from(previewRemove),
          selectedBgPkgs: Array.from(previewRestrict),
          explicitSelection: true,
          reduceAnimations, disableWindowBlurs,
          restrictBackground: previewRestrict.size > 0,
          compileCoreApps, compileCameraSpeed, adjustRamPlus2GB,
          lang,
        },
        (pct, stg) => { setProgress(pct); setStage(stg); },
        pushLog
      );
      setResult(optResult);
      setDiag(optResult.after);
      setBackups(loadBackups());
      setPreview(null);
      const spaceGainMB = Math.max(0, Math.round((optResult.after.storageAvailGB - optResult.before.storageAvailGB) * 1024));
      setHistory(addHistory({
        profile, model: optResult.before.model,
        removed: optResult.removedCount, restricted: optResult.bgRestrictedCount,
        cacheFreedMB: optResult.cacheFreedMB, spaceGainMB,
      }));
    } catch (err) {
      pushLog('error', `${lang === 'en' ? 'Optimization failed' : 'Falha durante otimização'}: ${err instanceof Error ? err.message : String(err)}`);
    } finally { setBusy(false); }
  };

  const handleLoadStorage = async () => {
    if (!driver || !diag) return;
    setLoadingStorage(true);
    try {
      setStorageApps(await collectStorageHogs(driver, diag));
      setSelectedUninstall(new Set());
    } catch (err) {
      pushLog('error', `${err instanceof Error ? err.message : String(err)}`);
    } finally { setLoadingStorage(false); }
  };

  const handleUninstallSelected = async () => {
    if (!driver || !diag || selectedUninstall.size === 0 || busy) return;
    if (!window.confirm(t.confirmUninstall)) return;
    setBusy(true);
    try {
      const removed = await uninstallUserPackages(driver, Array.from(selectedUninstall), pushLog);
      pushLog('success', lang === 'en' ? `${removed} app(s) removed.` : `${removed} app(s) removido(s).`);
      const fresh = await collectDiagnostics(driver);
      setDiag(fresh);
      setStorageApps(await collectStorageHogs(driver, fresh));
      setSelectedUninstall(new Set());
    } finally { setBusy(false); }
  };

  const handleScanFiles = async () => {
    if (!driver || busy) return;
    setScanningFiles(true);
    try {
      const items = await scanLargeFiles(driver);
      setLargeFiles(items);
      setSelectedFiles(new Set());
      pushLog('info', lang === 'en' ? `${items.length} large item(s) found.` : `${items.length} item(ns) grande(s) encontrado(s).`);
    } catch (err) {
      pushLog('error', `${err instanceof Error ? err.message : String(err)}`);
    } finally { setScanningFiles(false); }
  };

  const handleDeleteFiles = async () => {
    if (!driver || !largeFiles || selectedFiles.size === 0 || busy) return;
    setConfirmDelete(false);
    setBusy(true);
    try {
      const items = largeFiles.filter((f) => selectedFiles.has(f.path));
      await deleteLargeFiles(driver, items, pushLog, lang);
      setLargeFiles(largeFiles.filter((f) => !selectedFiles.has(f.path)));
      setSelectedFiles(new Set());
      setDiag(await collectDiagnostics(driver));
    } finally { setBusy(false); }
  };

  const handleScanBattery = async () => {
    if (!driver || !diag || busy) return;
    setLoadingBattery(true);
    try {
      const items = await collectBatteryRanking(driver, diag);
      setBatteryApps(items);
      setSelectedBattery(new Set(items.filter((i) => !i.isProtected).slice(0, 5).map((i) => i.pkg)));
    } catch (err) {
      pushLog('error', `${err instanceof Error ? err.message : String(err)}`);
    } finally { setLoadingBattery(false); }
  };

  const handleRestrictBattery = async () => {
    if (!driver || selectedBattery.size === 0 || busy) return;
    setBusy(true);
    try {
      const n = await restrictBackgroundPackages(driver, Array.from(selectedBattery), pushLog, lang);
      pushLog('success', lang === 'en' ? `${n} app(s) restricted in background.` : `${n} app(s) restringido(s) em 2º plano.`);
    } finally { setBusy(false); }
  };

  const handleManualBackup = () => {
    if (!diag) return;
    const rec = saveBackup(diag);
    setBackups(loadBackups());
    downloadTextFile(`backup_${diag.model.replace(/\s+/g, '_')}.txt`, rec.packages.join('\n'));
    pushLog('success', lang === 'en' ? `Manual backup saved (${rec.packages.length} packages).` : `Backup manual salvo e baixado (${rec.packages.length} pacotes).`);
  };

  const handleRestore = async (rec: BackupRecord) => {
    if (!driver || busy) return;
    setBusy(true); setProgress(0); setLogs([]);
    try {
      await restoreFromBackup(driver, rec, (pct, stg) => { setProgress(pct); setStage(stg); }, pushLog);
      setDiag(await collectDiagnostics(driver));
    } catch (err) {
      pushLog('error', `${err instanceof Error ? err.message : String(err)}`);
    } finally { setBusy(false); }
  };

  const handleRemoveSecondaryUser = async (uid: number, name: string) => {
    if (!driver || busy) return;
    setBusy(true);
    try {
      const out = await driver.shell(`pm remove-user ${uid}`);
      if (out.includes('Success')) {
        pushLog('success', lang === 'en' ? `Secondary profile ${uid} (${name}) removed!` : `Perfil secundário ${uid} (${name}) removido com sucesso!`);
        setDiag(await collectDiagnostics(driver));
      } else {
        pushLog('warn', `${uid}: ${out.trim()}`);
      }
    } finally { setBusy(false); }
  };

  const handleReboot = async () => {
    if (!driver || busy) return;
    try {
      await driver.reboot();
      pushLog('info', lang === 'en' ? 'Reboot command sent.' : 'Comando de reinicialização enviado ao aparelho.');
      await handleDisconnect();
    } catch (err) {
      pushLog('error', `${err instanceof Error ? err.message : String(err)}`);
    }
  };

  const toggleIn = (setter: React.Dispatch<React.SetStateAction<Set<string>>>, key: string) =>
    setter((prev) => { const n = new Set(prev); if (n.has(key)) n.delete(key); else n.add(key); return n; });

  const brandTips = diag ? getBrandPostTips(diag.brandId) : [];
  const profiles: { id: ProfileId; title: string; badge: string; desc: string }[] = [
    { id: 'balanced', title: t.pBalanced, badge: t.pBalancedBadge, desc: t.pBalancedDesc },
    { id: 'gaming', title: t.pGaming, badge: t.pGamingBadge, desc: t.pGamingDesc },
    { id: 'battery', title: t.pBattery, badge: t.pBatteryBadge, desc: t.pBatteryDesc },
    { id: 'safe', title: t.pSafe, badge: t.pSafeBadge, desc: t.pSafeDesc },
    { id: 'turbo', title: t.pTurbo, badge: t.pTurboBadge, desc: t.pTurboDesc },
    { id: 'custom', title: t.pCustom, badge: t.pCustomBadge, desc: t.pCustomDesc },
  ];
  const profileLabel = (id: string) => profiles.find((p) => p.id === id)?.title || id;

  const riskBadge = (d: DebloatEntry) => {
    if (!d.riskLevel) return null;
    const label = d.riskLevel === 'high' ? t.riskHigh : d.riskLevel === 'medium' ? t.riskMedium : t.riskLow;
    const cls = d.riskLevel === 'low'
      ? 'bg-amber-500/15 text-amber-300 border-amber-500/30'
      : 'bg-rose-500/15 text-rose-300 border-rose-500/30';
    return <span className={`text-[10px] font-semibold px-1.5 py-0.5 rounded border ${cls}`}>⚠ {label}</span>;
  };

  const historyPanel = (
    <div className="p-5 rounded-2xl bg-slate-900/80 border border-slate-800 space-y-4">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h2 className="font-bold text-white flex items-center gap-2"><History className="w-5 h-5 text-emerald-400" />{t.historyTitle}</h2>
          <p className="text-xs text-slate-400 mt-0.5">{t.historySub}</p>
        </div>
        {history.length > 0 && (
          <button
            onClick={() => { if (window.confirm(t.confirmClearHistory)) setHistory(clearHistory()); }}
            className="px-3.5 py-2 rounded-xl bg-rose-500/15 hover:bg-rose-500/25 border border-rose-500/30 text-rose-300 text-xs font-semibold flex items-center gap-1.5 transition cursor-pointer"
          >
            <Trash2 className="w-3.5 h-3.5" /> {t.clearHistory}
          </button>
        )}
      </div>
      {history.length === 0 ? (
        <p className="text-sm text-slate-400 py-8 text-center">{t.noHistory}</p>
      ) : (
        <div className="divide-y divide-slate-800/80 border border-slate-800 rounded-xl overflow-hidden">
          {history.map((h) => (
            <div key={h.id} className="px-4 py-3 text-xs flex flex-wrap gap-x-5 gap-y-1 items-center">
              <span className="font-semibold text-slate-100">
                {new Date(h.at).toLocaleString(lang === 'en' ? 'en-US' : 'pt-BR')}
              </span>
              <span className="text-slate-400">{h.model}</span>
              <span>{t.hProfile}: <strong className="text-emerald-300">{profileLabel(h.profile)}</strong></span>
              <span>{t.hRemoved}: <strong className="text-slate-100">{h.removed}</strong></span>
              <span>{t.hRestricted}: <strong className="text-slate-100">{h.restricted}</strong></span>
              <span>{t.hCache}: <strong className="text-amber-300">{formatMB(h.cacheFreedMB)}</strong></span>
              <span>{t.hSpace}: <strong className="text-cyan-300">{formatMB(h.spaceGainMB)}</strong></span>
            </div>
          ))}
        </div>
      )}
    </div>
  );

  const logConsole = logs.length > 0 && (
    <div className="rounded-2xl bg-slate-950 border border-slate-800 overflow-hidden">
      <div className="px-4 py-2.5 border-b border-slate-800 text-xs text-slate-400">
        <span className="flex items-center gap-2 font-mono">
          <Terminal className="w-3.5 h-3.5 text-emerald-400" /> {t.consoleTitle} ({logs.length} {t.events})
        </span>
      </div>
      <div className="p-3 max-h-56 overflow-y-auto font-mono text-[11px] space-y-1">
        {logs.map((l, idx) => (
          <div key={idx} className="flex gap-2">
            <span className="text-slate-600 shrink-0">[{l.time}]</span>
            <span className={l.level === 'success' ? 'text-emerald-400' : l.level === 'warn' ? 'text-amber-300' : l.level === 'error' ? 'text-rose-400' : 'text-slate-300'}>
              {l.message}
            </span>
          </div>
        ))}
      </div>
    </div>
  );

  return (
    <div className="min-h-screen flex flex-col">
      <header className="sticky top-0 z-30 border-b border-slate-800/80 bg-slate-950/80 backdrop-blur-md">
        <div className="max-w-6xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-3">
          <button onClick={() => setView('landing')} className="flex items-center gap-3 text-left cursor-pointer shrink-0">
            <span className="w-9 h-9 rounded-xl bg-gradient-to-br from-emerald-400 to-cyan-500 flex items-center justify-center shadow-lg shadow-emerald-500/20">
              <Zap className="w-5 h-5 text-slate-950 fill-slate-950" />
            </span>
            <span>
              <span className="flex items-center gap-2">
                <span className="font-bold text-lg tracking-tight text-white">DroidBoost</span>
                <span className="text-[11px] font-semibold uppercase tracking-wider px-2 py-0.5 rounded-full bg-emerald-500/15 text-emerald-300 border border-emerald-500/30">WebADB</span>
              </span>
              <span className="text-xs text-slate-400 hidden lg:block">{t.tagline}</span>
            </span>
          </button>

          <nav className="flex items-center gap-1.5">
            {([
              { id: 'landing' as ViewId, label: t.navHome },
              { id: 'optimizer' as ViewId, label: t.navOptimize },
              { id: 'history' as ViewId, label: t.navHistory },
            ]).map((n) => (
              <button
                key={n.id}
                onClick={() => setView(n.id)}
                className={`px-3 py-2 rounded-lg text-xs sm:text-sm font-medium transition cursor-pointer ${
                  view === n.id ? 'bg-emerald-500/15 text-emerald-300 border border-emerald-500/30' : 'text-slate-400 hover:text-slate-200 hover:bg-slate-900 border border-transparent'
                }`}
              >
                {n.label}
              </button>
            ))}
            <a href={APK_URL} className="hidden md:flex px-3 py-2 rounded-lg bg-emerald-500 text-slate-950 text-xs sm:text-sm font-bold items-center gap-1.5 hover:bg-emerald-400 transition">
              <Download className="w-4 h-4" /> APK
            </a>
            <button
              onClick={() => setLang(lang === 'pt' ? 'en' : 'pt')}
              title="PT / EN"
              className="px-2.5 py-2 rounded-lg bg-slate-900 hover:bg-slate-800 border border-slate-800 text-slate-200 text-xs font-bold flex items-center gap-1.5 transition cursor-pointer"
            >
              <Languages className="w-4 h-4 text-cyan-400" /> {lang === 'pt' ? 'EN' : 'PT'}
            </button>
          </nav>
        </div>
        {diag && view === 'optimizer' && (
          <div className="max-w-6xl mx-auto px-4 sm:px-6 pb-3 flex items-center gap-2 flex-wrap">
            <span className="flex items-center gap-2 px-3 py-1.5 rounded-lg bg-slate-900 border border-slate-800 text-xs">
              <span className="w-2 h-2 rounded-full bg-emerald-400 animate-pulse" />
              <span className="font-medium text-slate-200">{diag.model}</span>
              <span className="text-slate-500">•</span>
              <span className="text-cyan-300">{diag.brandLabel}</span>
            </span>
            <button onClick={handleRefreshDiag} disabled={busy} title={t.refreshDiag} className="p-2 rounded-lg bg-slate-900 hover:bg-slate-800 border border-slate-800 text-slate-300 transition disabled:opacity-50 cursor-pointer">
              <RefreshCw className={`w-4 h-4 ${busy ? 'animate-spin' : ''}`} />
            </button>
            <button onClick={handleReboot} disabled={busy} className="px-3 py-2 rounded-lg bg-slate-900 hover:bg-amber-500/20 hover:text-amber-300 border border-slate-800 text-slate-300 text-xs font-medium flex items-center gap-1.5 transition disabled:opacity-50 cursor-pointer">
              <Power className="w-3.5 h-3.5" /> {t.reboot}
            </button>
            <button onClick={handleDisconnect} disabled={busy} className="px-3 py-2 rounded-lg bg-slate-900 hover:bg-rose-500/20 hover:text-rose-300 border border-slate-800 text-slate-300 text-xs font-medium transition disabled:opacity-50 cursor-pointer">
              {t.disconnect}
            </button>
          </div>
        )}
      </header>

      <main className="flex-1 max-w-6xl w-full mx-auto px-4 sm:px-6 py-8">
        {view === 'landing' && <Landing t={t} onOptimize={() => setView('optimizer')} />}
        {view === 'history' && <div className="max-w-3xl mx-auto">{historyPanel}</div>}

        {view === 'optimizer' && (!diag ? (
          <div className="max-w-3xl mx-auto space-y-8 py-6">
            <div className="text-center space-y-4">
              <div className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full bg-emerald-500/10 border border-emerald-500/25 text-emerald-300 text-xs font-medium">
                <ShieldCheck className="w-4 h-4" /> {t.heroBadge}
              </div>
              <h1 className="text-3xl sm:text-5xl font-extrabold tracking-tight text-white leading-tight">
                {t.connectTitle1}{' '}
                <span className="bg-gradient-to-r from-emerald-400 to-cyan-400 bg-clip-text text-transparent">{t.connectTitle2}</span>
              </h1>
              <p className="text-slate-400 text-base sm:text-lg max-w-2xl mx-auto">{t.connectSub}</p>
            </div>

            {!webUsbOk && (
              <div className="p-4 rounded-xl bg-amber-500/10 border border-amber-500/30 flex items-start gap-3 text-amber-200 text-sm">
                <AlertTriangle className="w-5 h-5 shrink-0 mt-0.5 text-amber-400" />
                <div>
                  <p className="font-semibold">{t.noWebUsbTitle}</p>
                  <p className="text-amber-200/80 mt-0.5">{t.noWebUsbBody}</p>
                </div>
              </div>
            )}
            {errorMsg && (
              <div className="p-4 rounded-xl bg-rose-500/10 border border-rose-500/30 flex items-start gap-3 text-rose-200 text-sm">
                <AlertTriangle className="w-5 h-5 shrink-0 mt-0.5 text-rose-400" />
                <div><p className="font-semibold">{t.connectFail}</p><p className="text-rose-200/85 mt-1">{errorMsg}</p></div>
              </div>
            )}

            <div className="flex flex-col sm:flex-row items-center justify-center gap-3 pt-2">
              <button onClick={() => handleConnect(false)} disabled={connecting || !webUsbOk}
                className="w-full sm:w-auto px-8 py-4 rounded-2xl bg-gradient-to-r from-emerald-500 to-cyan-500 hover:from-emerald-400 hover:to-cyan-400 text-slate-950 font-bold text-base shadow-xl shadow-emerald-500/20 flex items-center justify-center gap-2.5 transition cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed">
                <Usb className="w-5 h-5" /> {connecting ? t.connecting : t.connectUsb}
              </button>
              <button onClick={() => handleConnect(true)} disabled={connecting}
                className="w-full sm:w-auto px-6 py-4 rounded-2xl bg-slate-900 hover:bg-slate-800 border border-slate-700/80 text-slate-200 font-semibold text-sm flex items-center justify-center gap-2 transition cursor-pointer">
                <Play className="w-4 h-4 text-emerald-400" /> {t.demoBtn}
              </button>
              <a href={APK_URL} className="w-full sm:w-auto px-6 py-4 rounded-2xl bg-slate-900 hover:bg-slate-800 border border-emerald-500/40 text-emerald-300 font-semibold text-sm flex items-center justify-center gap-2 transition">
                <Download className="w-4 h-4" /> {t.downloadApk}
              </a>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 pt-4">
              {[
                { step: '1', title: t.step1t, desc: t.step1d },
                { step: '2', title: t.step2t, desc: t.step2d },
                { step: '3', title: t.step3t, desc: t.step3d },
              ].map((item) => (
                <div key={item.step} className="p-5 rounded-2xl bg-slate-900/70 border border-slate-800/80 space-y-2">
                  <div className="w-7 h-7 rounded-lg bg-emerald-500/15 border border-emerald-500/30 text-emerald-300 font-bold text-sm flex items-center justify-center">{item.step}</div>
                  <h3 className="font-semibold text-slate-100 text-sm">{item.title}</h3>
                  <p className="text-xs text-slate-400 leading-relaxed">{item.desc}</p>
                </div>
              ))}
            </div>

            <div className="p-4 rounded-xl bg-slate-900/50 border border-slate-800/70 flex items-start gap-3 text-xs text-slate-400">
              <Info className="w-4 h-4 shrink-0 mt-0.5 text-cyan-400" />
              <p>{t.adbTip} <code className="px-1.5 py-0.5 rounded bg-slate-800 text-emerald-300">adb kill-server</code></p>
            </div>
            <p className="flex items-start gap-2 text-xs text-cyan-200 bg-cyan-500/10 border border-cyan-500/25 rounded-xl px-4 py-3">
              <CalendarClock className="w-4 h-4 shrink-0 mt-0.5" /> {t.scheduleNote}
            </p>
          </div>
        ) : (
          <div className="space-y-6">
            {driver?.isDemo && (
              <div className="px-4 py-2.5 rounded-xl bg-cyan-500/10 border border-cyan-500/30 text-cyan-200 text-xs">{t.demoBanner}</div>
            )}

            <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
              <div className="p-4 rounded-2xl bg-slate-900/80 border border-slate-800 space-y-2">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span className="flex items-center gap-1.5"><Zap className="w-4 h-4 text-emerald-400" /> {t.ramAvail}</span>
                  <span className="font-mono text-slate-300">{(diag.ramTotalMB / 1024).toFixed(1)} GB</span>
                </div>
                <div className="text-2xl font-bold text-white">{diag.ramAvailableMB} <span className="text-sm font-normal text-slate-400">MB</span></div>
                <div className="w-full h-1.5 bg-slate-800 rounded-full overflow-hidden">
                  <div className="h-full bg-gradient-to-r from-emerald-400 to-cyan-400" style={{ width: `${Math.min(100, Math.round((diag.ramUsedMB / Math.max(1, diag.ramTotalMB)) * 100))}%` }} />
                </div>
                <p className="text-[11px] text-slate-400">{t.swapUsed}: <span className="text-slate-200">{diag.swapUsedMB} MB</span> / {diag.swapTotalMB} MB</p>
              </div>
              <div className="p-4 rounded-2xl bg-slate-900/80 border border-slate-800 space-y-2">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span className="flex items-center gap-1.5"><HardDrive className="w-4 h-4 text-cyan-400" /> {t.storage}</span>
                  <span className={`font-semibold ${diag.storagePercent >= 85 ? 'text-rose-400' : 'text-emerald-400'}`}>{diag.storagePercent}%</span>
                </div>
                <div className="text-2xl font-bold text-white">{diag.storageAvailGB} <span className="text-sm font-normal text-slate-400">{t.gbFree}</span></div>
                <div className="w-full h-1.5 bg-slate-800 rounded-full overflow-hidden">
                  <div className={`h-full ${diag.storagePercent >= 85 ? 'bg-rose-500' : 'bg-cyan-400'}`} style={{ width: `${Math.min(100, diag.storagePercent)}%` }} />
                </div>
                <p className="text-[11px] text-slate-400">{diag.storageUsedGB} {t.gbUsedOf} {diag.storageTotalGB} GB</p>
              </div>
              <div className="p-4 rounded-2xl bg-slate-900/80 border border-slate-800 space-y-2">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span className="flex items-center gap-1.5"><Layers className="w-4 h-4 text-violet-400" /> {t.bloatDetected}</span>
                  <span className="font-mono text-slate-300">{diag.activePackages.length} apps</span>
                </div>
                <div className="text-2xl font-bold text-white">{diag.detectedDebloat.length} <span className="text-sm font-normal text-slate-400">{t.safeToClean}</span></div>
                <p className="text-[11px] text-slate-400">+ {diag.detectedBgCandidates.length} {t.heavyBg}</p>
              </div>
              <div className="p-4 rounded-2xl bg-slate-900/80 border border-slate-800 space-y-2">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span className="flex items-center gap-1.5"><Activity className="w-4 h-4 text-amber-400" /> {t.health}</span>
                  <span className="text-slate-300">Android {diag.androidVersion}</span>
                </div>
                <div className="text-2xl font-bold text-white">{diag.batteryTempC}°C <span className="text-sm font-normal text-slate-400">• {diag.batteryLevel}%</span></div>
                <p className="text-[11px] text-slate-400">{t.animations}: <strong className="text-slate-200">{diag.animationScale}x</strong>{diag.ramPlusMB ? ` • RAM Plus: ${diag.ramPlusMB} MB` : ''}</p>
              </div>
            </div>

            {diag.secondaryUsers.length > 0 && (
              <div className="p-4 rounded-2xl bg-amber-500/10 border border-amber-500/30 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                <div className="flex items-start gap-3">
                  <AlertTriangle className="w-5 h-5 text-amber-400 shrink-0 mt-0.5" />
                  <div className="text-sm">
                    <p className="font-semibold text-amber-200">{t.secondaryTitle} ({diag.secondaryUsers.map((u) => `${u.name} #${u.id}`).join(', ')})</p>
                    <p className="text-xs text-amber-200/80 mt-0.5">{t.secondaryBody}</p>
                  </div>
                </div>
                <div className="flex gap-2 shrink-0">
                  {diag.secondaryUsers.map((u) => (
                    <button key={u.id} disabled={busy} onClick={() => handleRemoveSecondaryUser(u.id, u.name)}
                      className="px-3 py-2 rounded-xl bg-amber-500/20 hover:bg-amber-500/30 border border-amber-500/40 text-amber-200 text-xs font-semibold transition cursor-pointer disabled:opacity-50">
                      {t.removeProfile} #{u.id}
                    </button>
                  ))}
                </div>
              </div>
            )}

            <div className="flex items-center gap-2 border-b border-slate-800 pb-3 overflow-x-auto">
              {[
                { id: 'optimize' as TabId, label: t.tabOptimize, icon: Sparkles },
                { id: 'storage' as TabId, label: t.tabStorage, icon: Trash2 },
                { id: 'battery' as TabId, label: t.tabBattery, icon: Battery },
                { id: 'backup' as TabId, label: `${t.tabBackup} (${backups.length})`, icon: RotateCcw },
                { id: 'history' as TabId, label: t.tabHistory, icon: History },
              ].map((tab) => {
                const Icon = tab.icon;
                const active = activeTab === tab.id;
                return (
                  <button key={tab.id}
                    onClick={() => { setActiveTab(tab.id); if (tab.id === 'storage' && storageApps.length === 0) handleLoadStorage(); }}
                    className={`px-4 py-2 rounded-xl text-sm font-medium flex items-center gap-2 transition cursor-pointer whitespace-nowrap ${active ? 'bg-emerald-500/15 text-emerald-300 border border-emerald-500/30' : 'text-slate-400 hover:text-slate-200 hover:bg-slate-900 border border-transparent'}`}>
                    <Icon className="w-4 h-4" /> {tab.label}
                  </button>
                );
              })}
            </div>

            {activeTab === 'optimize' && (
              <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                <div className="lg:col-span-2 space-y-5">
                  <div className="p-5 rounded-2xl bg-slate-900/80 border border-slate-800 space-y-4">
                    <div className="flex items-center justify-between">
                      <h2 className="font-bold text-white flex items-center gap-2">
                        <Smartphone className="w-5 h-5 text-emerald-400" /> {t.profileTitle} ({diag.brandLabel})
                      </h2>
                      <span className="text-xs text-slate-400">{plan ? plan.remove.length + plan.restrict.length : 0} {t.selectedPkgs}</span>
                    </div>

                    <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
                      {profiles.map((p) => (
                        <button key={p.id} onClick={() => applyProfileDefaults(p.id)} disabled={busy}
                          className={`text-left p-4 rounded-xl border transition cursor-pointer ${profile === p.id ? 'bg-emerald-500/10 border-emerald-500/50 ring-1 ring-emerald-500/30' : 'bg-slate-950/60 border-slate-800 hover:border-slate-700'}`}>
                          <div className="flex items-center justify-between mb-1">
                            <span className="font-bold text-sm text-white">{p.title}</span>
                            <span className="text-[10px] font-semibold px-2 py-0.5 rounded-full bg-slate-800 text-emerald-300">{p.badge}</span>
                          </div>
                          <p className="text-xs text-slate-400 leading-relaxed">{p.desc}</p>
                        </button>
                      ))}
                    </div>

                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 pt-2">
                      {[
                        { label: t.optAnim, checked: reduceAnimations, set: setReduceAnimations },
                        { label: t.optBlur, checked: disableWindowBlurs, set: setDisableWindowBlurs },
                        { label: `${t.optBg} (${plan?.restrict.length ?? 0})`, checked: restrictBackground, set: setRestrictBackground },
                        { label: t.optCompile, checked: compileCoreApps, set: setCompileCoreApps },
                        { label: t.optCamera, checked: compileCameraSpeed, set: setCompileCameraSpeed },
                        ...(diag.brandId === 'samsung' ? [{ label: t.optRamPlus, checked: adjustRamPlus2GB, set: setAdjustRamPlus2GB }] : []),
                      ].map((opt) => (
                        <label key={opt.label} className="flex items-center gap-2.5 px-3 py-2.5 rounded-xl bg-slate-950/60 border border-slate-800/80 text-xs text-slate-200 cursor-pointer hover:border-slate-700">
                          <input type="checkbox" checked={opt.checked} onChange={(e) => opt.set(e.target.checked)} disabled={busy} className="accent-emerald-500 w-4 h-4" />
                          <span>{opt.label}</span>
                        </label>
                      ))}
                    </div>

                    {profile === 'custom' && (
                      <div className="pt-3 border-t border-slate-800 space-y-2 max-h-64 overflow-y-auto pr-1">
                        {diag.detectedDebloat.length === 0 ? (
                          <p className="text-xs text-emerald-300">{t.alreadyClean}</p>
                        ) : diag.detectedDebloat.map((item) => (
                          <label key={item.pkg} className="flex items-start gap-3 p-2.5 rounded-xl bg-slate-950/70 border border-slate-800/70 hover:border-slate-700 cursor-pointer">
                            <input type="checkbox" checked={customSelected.has(item.pkg)} onChange={() => toggleIn(setCustomSelected, item.pkg)} className="accent-emerald-500 mt-0.5 w-4 h-4" />
                            <div className="min-w-0 flex-1">
                              <div className="flex items-center gap-2 flex-wrap">
                                <span className="text-xs font-semibold text-white">{item.name}</span>
                                <span className="text-[10px] px-1.5 py-0.5 rounded bg-slate-800 text-slate-400">{item.tier === 'safe' ? t.tierSafe : t.tierTurbo}</span>
                                {riskBadge(item)}
                              </div>
                              <p className="text-[11px] text-slate-400">{item.description}</p>
                              {item.riskNote && <p className="text-[11px] text-amber-300">⚠ {lang === 'en' && item.riskNoteEn ? item.riskNoteEn : item.riskNote}</p>}
                              <p className="text-[10px] font-mono text-slate-500 truncate">{item.pkg}</p>
                            </div>
                          </label>
                        ))}
                      </div>
                    )}

                    <div className="pt-2">
                      <button onClick={openPreview} disabled={busy}
                        className="w-full py-4 rounded-2xl bg-gradient-to-r from-emerald-500 to-cyan-500 hover:from-emerald-400 hover:to-cyan-400 text-slate-950 font-extrabold text-base shadow-xl shadow-emerald-500/20 flex items-center justify-center gap-2.5 transition cursor-pointer disabled:opacity-50">
                        <Eye className="w-5 h-5" /> {busy ? t.optimizing : t.reviewBtn}
                      </button>
                      <p className="text-[11px] text-center text-slate-500 mt-2">{t.reviewNote}</p>
                    </div>
                  </div>

                  {(busy || progress > 0) && (
                    <div className="p-4 rounded-2xl bg-slate-900/80 border border-slate-800 space-y-2">
                      <div className="flex items-center justify-between text-xs">
                        <span className="text-slate-200 font-medium">{stage}</span>
                        <span className="font-mono text-emerald-400 font-bold">{progress}%</span>
                      </div>
                      <div className="w-full h-2 bg-slate-800 rounded-full overflow-hidden">
                        <div className="h-full bg-gradient-to-r from-emerald-400 to-cyan-400 transition-all duration-300" style={{ width: `${progress}%` }} />
                      </div>
                    </div>
                  )}

                  {result && (
                    <div className="p-5 rounded-2xl bg-emerald-500/10 border border-emerald-500/30 space-y-4">
                      <div className="flex items-center gap-2 text-emerald-300 font-bold">
                        <CheckCircle2 className="w-5 h-5" /> {t.resultTitle}
                      </div>
                      <div className="grid grid-cols-2 sm:grid-cols-5 gap-3">
                        <div className="p-3 rounded-xl bg-slate-950/70 border border-slate-800">
                          <p className="text-[11px] text-slate-400">{t.rRam}</p>
                          <p className="text-sm font-bold text-white mt-1">{result.before.ramAvailableMB} → <span className="text-emerald-400">{result.after.ramAvailableMB} MB</span></p>
                        </div>
                        {[
                          [t.rRemoved, result.removedCount, 'text-emerald-400'],
                          [t.rRestricted, result.bgRestrictedCount, 'text-cyan-400'],
                          [t.rCompiled, result.compiledCount, 'text-violet-400'],
                        ].map(([label, value, cls]) => (
                          <div key={label as string} className="p-3 rounded-xl bg-slate-950/70 border border-slate-800">
                            <p className="text-[11px] text-slate-400">{label}</p>
                            <p className={`text-lg font-bold mt-0.5 ${cls}`}>{value}</p>
                          </div>
                        ))}
                        <div className="p-3 rounded-xl bg-slate-950/70 border border-slate-800">
                          <p className="text-[11px] text-slate-400">{t.rCache}</p>
                          <p className="text-lg font-bold text-amber-400 mt-0.5">{formatMB(result.cacheFreedMB)}</p>
                        </div>
                      </div>
                    </div>
                  )}

                  {logConsole}
                </div>

                <div className="space-y-4">
                  <div className="p-5 rounded-2xl bg-slate-900/80 border border-slate-800 space-y-3">
                    <h3 className="font-bold text-sm text-white flex items-center gap-2">
                      <ShieldCheck className="w-4 h-4 text-cyan-400" /> {t.tipsTitle} ({diag.brandLabel})
                    </h3>
                    <div className="space-y-3">
                      {brandTips.map((tip) => (
                        <div key={tip.title} className="p-3 rounded-xl bg-slate-950/60 border border-slate-800/80 space-y-1">
                          <p className="text-xs font-semibold text-emerald-300">{tip.title}</p>
                          <p className="text-[11px] text-slate-400 leading-relaxed">{tip.detail}</p>
                        </div>
                      ))}
                    </div>
                  </div>
                  <p className="flex items-start gap-2 text-xs text-cyan-200 bg-cyan-500/10 border border-cyan-500/25 rounded-xl px-4 py-3">
                    <CalendarClock className="w-4 h-4 shrink-0 mt-0.5" /> {t.scheduleNote}
                  </p>
                </div>
              </div>
            )}

            {activeTab === 'storage' && (
              <div className="space-y-6">
                <div className="p-5 rounded-2xl bg-slate-900/80 border border-slate-800 space-y-4">
                  <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                    <div>
                      <h2 className="font-bold text-white">{t.storageTitle}</h2>
                      <p className="text-xs text-slate-400 mt-0.5">{t.storageSub}</p>
                    </div>
                    <div className="flex gap-2">
                      <button onClick={handleLoadStorage} disabled={loadingStorage || busy} className="px-3.5 py-2 rounded-xl bg-slate-800 hover:bg-slate-700 text-xs font-medium text-slate-200 transition cursor-pointer">
                        {loadingStorage ? t.analyzing : t.reanalyze}
                      </button>
                      <button onClick={handleUninstallSelected} disabled={selectedUninstall.size === 0 || busy}
                        className="px-4 py-2 rounded-xl bg-rose-500 hover:bg-rose-400 text-slate-950 text-xs font-bold flex items-center gap-1.5 transition cursor-pointer disabled:opacity-40">
                        <Trash2 className="w-3.5 h-3.5" /> {t.uninstall} ({selectedUninstall.size})
                      </button>
                    </div>
                  </div>
                  {loadingStorage ? (
                    <p className="text-sm text-slate-400 py-8 text-center">{t.readingDisk}</p>
                  ) : storageApps.length === 0 ? (
                    <p className="text-sm text-slate-400 py-8 text-center">{t.noBigApps}</p>
                  ) : (
                    <div className="divide-y divide-slate-800/80 border border-slate-800 rounded-xl overflow-hidden">
                      {storageApps.map((item) => (
                        <label key={item.pkg} className={`flex items-center justify-between gap-3 px-4 py-3 text-xs transition ${item.isProtected ? 'opacity-50 cursor-not-allowed bg-slate-950/40' : 'hover:bg-slate-800/40 cursor-pointer'}`}>
                          <div className="flex items-center gap-3 min-w-0">
                            <input type="checkbox" disabled={item.isProtected || busy} checked={selectedUninstall.has(item.pkg)}
                              onChange={() => toggleIn(setSelectedUninstall, item.pkg)} className="accent-rose-500 w-4 h-4 shrink-0" />
                            <div className="min-w-0">
                              <div className="flex items-center gap-2 flex-wrap">
                                <span className="font-mono text-slate-100 truncate">{item.pkg}</span>
                                {item.isDisabled && <span className="px-1.5 py-0.5 rounded bg-amber-500/20 text-amber-300 text-[10px] font-semibold">{t.disabledTag}</span>}
                                {item.isProtected && <span className="px-1.5 py-0.5 rounded bg-emerald-500/15 text-emerald-300 text-[10px] font-semibold">{t.protectedTag}</span>}
                              </div>
                              <p className="text-[11px] text-slate-500">App: {item.appMB} MB • Data/Cache: {item.dataMB} MB</p>
                            </div>
                          </div>
                          <span className="font-bold text-slate-100 shrink-0 font-mono">{item.totalMB >= 1000 ? `${(item.totalMB / 1000).toFixed(2)} GB` : `${item.totalMB} MB`}</span>
                        </label>
                      ))}
                    </div>
                  )}
                </div>

                <div className="p-5 rounded-2xl bg-slate-900/80 border border-slate-800 space-y-4">
                  <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                    <div>
                      <h2 className="font-bold text-white flex items-center gap-2"><FolderOpen className="w-5 h-5 text-cyan-400" />{t.filesTitle}</h2>
                      <p className="text-xs text-slate-400 mt-0.5">{t.filesSub}</p>
                    </div>
                    <div className="flex gap-2">
                      <button onClick={handleScanFiles} disabled={scanningFiles || busy} className="px-3.5 py-2 rounded-xl bg-slate-800 hover:bg-slate-700 text-xs font-medium text-slate-200 transition cursor-pointer">
                        {scanningFiles ? t.scanning : t.scanFiles}
                      </button>
                      <button onClick={() => setConfirmDelete(true)} disabled={selectedFiles.size === 0 || busy}
                        className="px-4 py-2 rounded-xl bg-rose-500 hover:bg-rose-400 text-slate-950 text-xs font-bold flex items-center gap-1.5 transition cursor-pointer disabled:opacity-40">
                        <Trash2 className="w-3.5 h-3.5" /> {t.deleteSelected} ({selectedFiles.size})
                      </button>
                    </div>
                  </div>
                  {largeFiles !== null && (largeFiles.length === 0 ? (
                    <p className="text-sm text-slate-400 py-8 text-center">{t.noFiles}</p>
                  ) : (
                    <div className="divide-y divide-slate-800/80 border border-slate-800 rounded-xl overflow-hidden">
                      {largeFiles.map((f) => (
                        <label key={f.path} className="flex items-center justify-between gap-3 px-4 py-3 text-xs hover:bg-slate-800/40 cursor-pointer">
                          <div className="flex items-center gap-3 min-w-0">
                            <input type="checkbox" checked={selectedFiles.has(f.path)} onChange={() => toggleIn(setSelectedFiles, f.path)} className="accent-rose-500 w-4 h-4 shrink-0" />
                            <div className="min-w-0">
                              <span className="font-mono text-slate-100 break-all">{f.path}</span>
                              <span className="ml-2 px-1.5 py-0.5 rounded bg-slate-800 text-slate-400 text-[10px]">{f.isDir ? t.folderTag : t.fileTag}</span>
                            </div>
                          </div>
                          <span className="font-bold text-slate-100 shrink-0 font-mono">{formatMB(f.sizeMB)}</span>
                        </label>
                      ))}
                    </div>
                  ))}
                  {logConsole}
                </div>
              </div>
            )}

            {activeTab === 'battery' && (
              <div className="p-5 rounded-2xl bg-slate-900/80 border border-slate-800 space-y-4">
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                  <div>
                    <h2 className="font-bold text-white flex items-center gap-2"><Battery className="w-5 h-5 text-amber-400" />{t.batteryTitle}</h2>
                    <p className="text-xs text-slate-400 mt-0.5">{t.batterySub}</p>
                  </div>
                  <div className="flex gap-2">
                    <button onClick={handleScanBattery} disabled={loadingBattery || busy} className="px-3.5 py-2 rounded-xl bg-slate-800 hover:bg-slate-700 text-xs font-medium text-slate-200 transition cursor-pointer">
                      {loadingBattery ? t.analyzing : t.scanBattery}
                    </button>
                    <button onClick={handleRestrictBattery} disabled={selectedBattery.size === 0 || busy}
                      className="px-4 py-2 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-bold transition cursor-pointer disabled:opacity-40">
                      {t.restrictWorst} ({selectedBattery.size})
                    </button>
                  </div>
                </div>
                {batteryApps !== null && (batteryApps.length === 0 ? (
                  <p className="text-sm text-slate-400 py-8 text-center">{t.noBattery}</p>
                ) : (
                  <div className="divide-y divide-slate-800/80 border border-slate-800 rounded-xl overflow-hidden">
                    {batteryApps.map((item) => (
                      <label key={item.pkg} className={`flex items-center justify-between gap-3 px-4 py-3 text-xs ${item.isProtected ? 'opacity-60' : 'hover:bg-slate-800/40 cursor-pointer'}`}>
                        <div className="flex items-center gap-3 min-w-0">
                          <input type="checkbox" disabled={item.isProtected || busy} checked={selectedBattery.has(item.pkg)}
                            onChange={() => toggleIn(setSelectedBattery, item.pkg)} className="accent-amber-500 w-4 h-4 shrink-0" />
                          <div className="min-w-0">
                            <span className="font-semibold text-slate-100">{item.name}</span>
                            {item.isProtected && <span className="ml-2 px-1.5 py-0.5 rounded bg-emerald-500/15 text-emerald-300 text-[10px] font-semibold">{t.protectedBg}</span>}
                            <p className="text-[10px] font-mono text-slate-500 truncate">{item.pkg}</p>
                          </div>
                        </div>
                        <span className="text-right shrink-0">
                          <span className="block font-bold text-amber-300 font-mono">~{item.mAh} mAh</span>
                          <span className="block text-[10px] text-slate-500">{item.percent}% {t.estShare}</span>
                        </span>
                      </label>
                    ))}
                  </div>
                ))}
                {logConsole}
              </div>
            )}

            {activeTab === 'backup' && (
              <div className="p-5 rounded-2xl bg-slate-900/80 border border-slate-800 space-y-4">
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                  <div>
                    <h2 className="font-bold text-white">{t.backupTitle}</h2>
                    <p className="text-xs text-slate-400 mt-0.5">{t.backupSub}</p>
                  </div>
                  <button onClick={handleManualBackup} disabled={busy}
                    className="px-4 py-2 rounded-xl bg-emerald-500/15 hover:bg-emerald-500/25 border border-emerald-500/30 text-emerald-300 text-xs font-semibold flex items-center gap-1.5 transition cursor-pointer">
                    <Download className="w-4 h-4" /> {t.createBackup}
                  </button>
                </div>
                {backups.length === 0 ? (
                  <p className="text-sm text-slate-400 py-8 text-center">{t.noBackups}</p>
                ) : (
                  <div className="space-y-3">
                    {backups.map((b) => (
                      <div key={b.id} className="p-4 rounded-xl bg-slate-950/70 border border-slate-800 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                        <div>
                          <p className="text-sm font-semibold text-white">{b.model} <span className="text-xs font-normal text-slate-400">({b.brandLabel})</span></p>
                          <p className="text-xs text-slate-400 mt-0.5">
                            {new Date(b.createdAt).toLocaleString(lang === 'en' ? 'en-US' : 'pt-BR')} • <strong className="text-slate-200">{b.packages.length}</strong> {t.savedPkgs}
                          </p>
                        </div>
                        <div className="flex items-center gap-2">
                          <button onClick={() => downloadTextFile(`backup_${b.model.replace(/\s+/g, '_')}.txt`, b.packages.join('\n'))}
                            className="px-3 py-2 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-200 text-xs font-medium flex items-center gap-1.5 cursor-pointer">
                            <Download className="w-3.5 h-3.5" /> .txt
                          </button>
                          <button onClick={() => handleRestore(b)} disabled={busy}
                            className="px-3.5 py-2 rounded-lg bg-amber-500/20 hover:bg-amber-500/30 border border-amber-500/40 text-amber-200 text-xs font-semibold flex items-center gap-1.5 cursor-pointer disabled:opacity-50">
                            <RotateCcw className="w-3.5 h-3.5" /> {t.restoreAll}
                          </button>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
                {(busy || progress > 0) && (
                  <div className="space-y-2">
                    <div className="flex justify-between text-xs"><span className="text-slate-200">{stage}</span><span className="font-mono text-emerald-400 font-bold">{progress}%</span></div>
                    <div className="w-full h-2 bg-slate-800 rounded-full overflow-hidden">
                      <div className="h-full bg-gradient-to-r from-emerald-400 to-cyan-400 transition-all" style={{ width: `${progress}%` }} />
                    </div>
                  </div>
                )}
                {logConsole}
              </div>
            )}

            {activeTab === 'history' && historyPanel}
          </div>
        ))}
      </main>

      <footer className="border-t border-slate-900 py-4 text-center text-xs text-slate-500">{t.footer}</footer>

      {/* MODAL PRÉVIA */}
      {preview && (
        <div className="fixed inset-0 z-50 bg-slate-950/80 backdrop-blur-sm flex items-end sm:items-center justify-center p-0 sm:p-6" role="dialog" aria-modal="true">
          <div className="w-full max-w-2xl max-h-[92vh] flex flex-col rounded-t-3xl sm:rounded-3xl bg-slate-900 border border-slate-700 shadow-2xl">
            <div className="flex items-start justify-between gap-3 p-5 border-b border-slate-800">
              <div>
                <h2 className="font-bold text-white flex items-center gap-2"><Eye className="w-5 h-5 text-emerald-400" />{t.previewTitle}</h2>
                <p className="text-xs text-slate-400 mt-1">{t.previewSub} ({profileLabel(profile)})</p>
              </div>
              <button onClick={() => setPreview(null)} className="p-2 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-300 cursor-pointer"><X className="w-4 h-4" /></button>
            </div>

            <div className="overflow-y-auto p-5 space-y-5">
              {preview.remove.length === 0 && preview.restrict.length === 0 && (
                <p className="text-sm text-emerald-300 text-center py-6">{t.previewEmpty}</p>
              )}

              {preview.remove.length > 0 && (
                <section className="space-y-2">
                  <div className="flex items-center justify-between">
                    <h3 className="text-sm font-bold text-rose-300">{t.previewRemove} ({previewRemove.size}/{preview.remove.length})</h3>
                    <span className="flex gap-2 text-[11px]">
                      <button onClick={() => setPreviewRemove(new Set(preview.remove.map((d) => d.pkg)))} className="text-emerald-300 hover:underline cursor-pointer">{t.selectAll}</button>
                      <button onClick={() => setPreviewRemove(new Set())} className="text-slate-400 hover:underline cursor-pointer">{t.selectNone}</button>
                    </span>
                  </div>
                  {preview.remove.map((item) => (
                    <label key={item.pkg} className="flex items-start gap-3 p-3 rounded-xl bg-slate-950/70 border border-slate-800 hover:border-slate-700 cursor-pointer">
                      <input type="checkbox" checked={previewRemove.has(item.pkg)} onChange={() => toggleIn(setPreviewRemove, item.pkg)} className="accent-rose-500 mt-0.5 w-4 h-4" />
                      <div className="min-w-0 flex-1">
                        <div className="flex items-center gap-2 flex-wrap">
                          <span className="text-xs font-semibold text-white">{item.name}</span>
                          <span className="text-[10px] px-1.5 py-0.5 rounded bg-slate-800 text-slate-400">{item.tier === 'safe' ? t.tierSafe : t.tierTurbo}</span>
                          {riskBadge(item)}
                        </div>
                        <p className="text-[11px] text-slate-400">{item.description}</p>
                        {item.riskNote && <p className="text-[11px] text-amber-300">⚠ {lang === 'en' && item.riskNoteEn ? item.riskNoteEn : item.riskNote}</p>}
                        <p className="text-[10px] font-mono text-slate-500 truncate">{item.pkg}</p>
                      </div>
                    </label>
                  ))}
                </section>
              )}

              {preview.restrict.length > 0 && (
                <section className="space-y-2">
                  <div className="flex items-center justify-between">
                    <h3 className="text-sm font-bold text-amber-300">{t.previewRestrict} ({previewRestrict.size}/{preview.restrict.length})</h3>
                    <span className="flex gap-2 text-[11px]">
                      <button onClick={() => setPreviewRestrict(new Set(preview.restrict.map((r) => r.pkg)))} className="text-emerald-300 hover:underline cursor-pointer">{t.selectAll}</button>
                      <button onClick={() => setPreviewRestrict(new Set())} className="text-slate-400 hover:underline cursor-pointer">{t.selectNone}</button>
                    </span>
                  </div>
                  {preview.restrict.map((item) => (
                    <label key={item.pkg} className="flex items-start gap-3 p-3 rounded-xl bg-slate-950/70 border border-slate-800 hover:border-slate-700 cursor-pointer">
                      <input type="checkbox" checked={previewRestrict.has(item.pkg)} onChange={() => toggleIn(setPreviewRestrict, item.pkg)} className="accent-amber-500 mt-0.5 w-4 h-4" />
                      <div className="min-w-0 flex-1">
                        <span className="text-xs font-semibold text-white">{item.name}</span>
                        <p className="text-[11px] text-slate-400">{t.bgReason}</p>
                        <p className="text-[10px] font-mono text-slate-500 truncate">{item.pkg}</p>
                      </div>
                    </label>
                  ))}
                </section>
              )}

              <section className="space-y-1.5">
                <h3 className="text-sm font-bold text-cyan-300">{t.previewSettings}</h3>
                <ul className="text-xs text-slate-300 space-y-1 list-disc pl-5">
                  {reduceAnimations && <li>{t.optAnim}</li>}
                  {disableWindowBlurs && <li>{t.optBlur}</li>}
                  {compileCoreApps && <li>{t.optCompile}</li>}
                  {compileCameraSpeed && <li>{t.optCamera}</li>}
                  {adjustRamPlus2GB && diag?.brandId === 'samsung' && <li>{t.optRamPlus}</li>}
                  <li>{lang === 'en' ? 'Clear cache of all apps (pm trim-caches)' : 'Limpar cache de todos os apps (pm trim-caches)'}</li>
                  <li>{lang === 'en' ? 'Automatic backup before any change' : 'Backup automático antes de qualquer alteração'}</li>
                </ul>
              </section>

              {needsAck && (
                <label className="flex items-start gap-3 p-4 rounded-xl bg-rose-500/10 border border-rose-500/30 cursor-pointer">
                  <input type="checkbox" checked={ackRisk} onChange={(e) => setAckRisk(e.target.checked)} className="accent-rose-500 mt-0.5 w-4 h-4" />
                  <span className="text-xs text-rose-200">{t.ackRisk}</span>
                </label>
              )}
            </div>

            <div className="flex gap-3 p-5 border-t border-slate-800">
              <button onClick={() => setPreview(null)} className="px-5 py-3.5 rounded-2xl bg-slate-800 hover:bg-slate-700 text-slate-200 text-sm font-semibold cursor-pointer">
                {t.cancel}
              </button>
              <button onClick={handleRunOptimize} disabled={busy || (needsAck && !ackRisk)}
                className="flex-1 py-3.5 rounded-2xl bg-gradient-to-r from-emerald-500 to-cyan-500 hover:from-emerald-400 hover:to-cyan-400 text-slate-950 font-extrabold flex items-center justify-center gap-2 transition cursor-pointer disabled:opacity-40 disabled:cursor-not-allowed">
                <Zap className="w-5 h-5 fill-slate-950" /> {t.confirmRun} ({previewRemove.size + previewRestrict.size})
              </button>
            </div>
          </div>
        </div>
      )}

      {/* MODAL CONFIRMAR APAGAR ARQUIVOS */}
      {confirmDelete && largeFiles && (
        <div className="fixed inset-0 z-50 bg-slate-950/80 backdrop-blur-sm flex items-center justify-center p-4" role="dialog" aria-modal="true">
          <div className="w-full max-w-lg rounded-3xl bg-slate-900 border border-rose-500/40 shadow-2xl p-6 space-y-4">
            <h2 className="font-bold text-white flex items-center gap-2"><AlertTriangle className="w-5 h-5 text-rose-400" />{t.confirmDeleteTitle}</h2>
            <p className="text-sm text-slate-300">{t.confirmDeleteBody}</p>
            <ul className="max-h-48 overflow-y-auto space-y-1.5 text-xs font-mono text-rose-200 bg-slate-950/70 border border-slate-800 rounded-xl p-3">
              {largeFiles.filter((f) => selectedFiles.has(f.path)).map((f) => (
                <li key={f.path} className="break-all">{f.path} <span className="text-slate-400">({formatMB(f.sizeMB)})</span></li>
              ))}
            </ul>
            <div className="flex gap-3">
              <button onClick={() => setConfirmDelete(false)} className="px-5 py-3 rounded-2xl bg-slate-800 hover:bg-slate-700 text-slate-200 text-sm font-semibold cursor-pointer">{t.cancel}</button>
              <button onClick={handleDeleteFiles} disabled={busy} className="flex-1 py-3 rounded-2xl bg-rose-500 hover:bg-rose-400 text-slate-950 font-extrabold cursor-pointer disabled:opacity-40">
                {t.confirmDeleteBtn} ({selectedFiles.size})
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
