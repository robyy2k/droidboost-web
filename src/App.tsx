import { useMemo, useState } from 'react';
import {
  Activity,
  AlertTriangle,
  CheckCircle2,
  Cpu,
  Download,
  HardDrive,
  Info,
  Layers,
  Play,
  Power,
  RefreshCw,
  RotateCcw,
  ShieldCheck,
  Smartphone,
  Sparkles,
  Terminal,
  Trash2,
  Usb,
  Zap,
} from 'lucide-react';
import { getBrandPostTips } from './data/debloatDb';
import {
  collectDiagnostics,
  collectStorageHogs,
  connectRealDevice,
  createDemoDriver,
  isWebUsbSupported,
  loadBackups,
  restoreFromBackup,
  runOneClickOptimization,
  saveBackup,
  uninstallUserPackages,
  type BackupRecord,
  type DeviceDiagnostics,
  type LogEntry,
  type LogLevel,
  type OptimizationResult,
  type OptimizerDriver,
  type StorageAppItem,
} from './services/adbClient';

type TabId = 'optimize' | 'storage' | 'backup';
type ProfileId = 'safe' | 'turbo' | 'custom';

function formatTimeNow(): string {
  return new Date().toLocaleTimeString('pt-BR', { hour12: false });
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
  const [driver, setDriver] = useState<OptimizerDriver | null>(null);
  const [diag, setDiag] = useState<DeviceDiagnostics | null>(null);
  const [connecting, setConnecting] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const [activeTab, setActiveTab] = useState<TabId>('optimize');
  const [profile, setProfile] = useState<ProfileId>('safe');
  const [customSelected, setCustomSelected] = useState<Set<string>>(new Set());

  // Opções avançadas (já vêm com os melhores padrões ligados)
  const [reduceAnimations, setReduceAnimations] = useState(true);
  const [disableWindowBlurs, setDisableWindowBlurs] = useState(true);
  const [restrictBackground, setRestrictBackground] = useState(true);
  const [compileCoreApps, setCompileCoreApps] = useState(true);
  const [compileCameraSpeed, setCompileCameraSpeed] = useState(true);
  const [adjustRamPlus2GB, setAdjustRamPlus2GB] = useState(true);

  // Estado de execução
  const [busy, setBusy] = useState(false);
  const [progress, setProgress] = useState(0);
  const [stage, setStage] = useState('');
  const [logs, setLogs] = useState<LogEntry[]>([]);
  const [result, setResult] = useState<OptimizationResult | null>(null);

  // Aba de espaço
  const [storageApps, setStorageApps] = useState<StorageAppItem[]>([]);
  const [loadingStorage, setLoadingStorage] = useState(false);
  const [selectedUninstall, setSelectedUninstall] = useState<Set<string>>(new Set());

  // Aba de backups
  const [backups, setBackups] = useState<BackupRecord[]>(() => loadBackups());

  const pushLog = (level: LogLevel, message: string) => {
    setLogs((prev) => [...prev, { time: formatTimeNow(), level, message }]);
  };

  const handleConnect = async (demo = false) => {
    setErrorMsg(null);
    setConnecting(true);
    setResult(null);
    setLogs([]);
    try {
      const drv = demo ? createDemoDriver() : await connectRealDevice();
      setDriver(drv);
      pushLog('info', demo ? 'Conectado em Modo Demonstração.' : 'Dispositivo USB autorizado via WebADB.');
      const info = await collectDiagnostics(drv);
      setDiag(info);
      setCustomSelected(new Set(info.detectedDebloat.filter((d) => d.tier === 'safe').map((d) => d.pkg)));
      pushLog(
        'success',
        `Detectado: ${info.model} (${info.brandLabel}) • Android ${info.androidVersion} • ${info.activePackages.length} pacotes ativos.`
      );
    } catch (err) {
      const msg = err instanceof Error ? err.message : String(err);
      setErrorMsg(msg);
      setDriver(null);
      setDiag(null);
    } finally {
      setConnecting(false);
    }
  };

  const handleDisconnect = async () => {
    if (driver) {
      try {
        await driver.close();
      } catch {
        // ignore
      }
    }
    setDriver(null);
    setDiag(null);
    setResult(null);
    setStorageApps([]);
    setSelectedUninstall(new Set());
    setLogs([]);
    setProgress(0);
    setStage('');
  };

  const handleRefreshDiag = async () => {
    if (!driver || busy) return;
    setBusy(true);
    setStage('Atualizando diagnóstico...');
    try {
      const info = await collectDiagnostics(driver);
      setDiag(info);
      pushLog('info', 'Diagnóstico atualizado.');
    } catch (err) {
      pushLog('error', `Erro ao atualizar: ${err instanceof Error ? err.message : String(err)}`);
    } finally {
      setBusy(false);
      setStage('');
    }
  };

  const handleRunOptimize = async () => {
    if (!driver || !diag || busy) return;
    setBusy(true);
    setResult(null);
    setProgress(0);
    setLogs([]);
    try {
      const optResult = await runOneClickOptimization(
        driver,
        diag,
        {
          profile,
          selectedDebloatPkgs: Array.from(customSelected),
          reduceAnimations,
          disableWindowBlurs,
          restrictBackground,
          compileCoreApps,
          compileCameraSpeed: profile === 'turbo' ? true : compileCameraSpeed,
          adjustRamPlus2GB,
        },
        (pct, stg) => {
          setProgress(pct);
          setStage(stg);
        },
        pushLog
      );
      setResult(optResult);
      setDiag(optResult.after);
      setBackups(loadBackups());
    } catch (err) {
      pushLog('error', `Falha durante otimização: ${err instanceof Error ? err.message : String(err)}`);
    } finally {
      setBusy(false);
    }
  };

  const handleLoadStorage = async () => {
    if (!driver || !diag) return;
    setLoadingStorage(true);
    try {
      const items = await collectStorageHogs(driver, diag);
      setStorageApps(items);
      setSelectedUninstall(new Set());
    } catch (err) {
      pushLog('error', `Erro ao analisar espaço: ${err instanceof Error ? err.message : String(err)}`);
    } finally {
      setLoadingStorage(false);
    }
  };

  const handleUninstallSelected = async () => {
    if (!driver || !diag || selectedUninstall.size === 0 || busy) return;
    setBusy(true);
    try {
      const removed = await uninstallUserPackages(driver, Array.from(selectedUninstall), pushLog);
      pushLog('success', `${removed} app(s) removido(s). Atualizando espaço...`);
      const fresh = await collectDiagnostics(driver);
      setDiag(fresh);
      const items = await collectStorageHogs(driver, fresh);
      setStorageApps(items);
      setSelectedUninstall(new Set());
    } finally {
      setBusy(false);
    }
  };

  const handleManualBackup = () => {
    if (!diag) return;
    const rec = saveBackup(diag);
    setBackups(loadBackups());
    downloadTextFile(`backup_${diag.model.replace(/\s+/g, '_')}.txt`, rec.packages.join('\n'));
    pushLog('success', `Backup manual salvo e baixado (${rec.packages.length} pacotes).`);
  };

  const handleRestore = async (rec: BackupRecord) => {
    if (!driver || busy) return;
    setBusy(true);
    setProgress(0);
    setLogs([]);
    try {
      await restoreFromBackup(
        driver,
        rec,
        (pct, stg) => {
          setProgress(pct);
          setStage(stg);
        },
        pushLog
      );
      const fresh = await collectDiagnostics(driver);
      setDiag(fresh);
    } catch (err) {
      pushLog('error', `Erro ao restaurar: ${err instanceof Error ? err.message : String(err)}`);
    } finally {
      setBusy(false);
    }
  };

  const handleRemoveSecondaryUser = async (uid: number, name: string) => {
    if (!driver || busy) return;
    setBusy(true);
    try {
      const out = await driver.shell(`pm remove-user ${uid}`);
      if (out.includes('Success')) {
        pushLog('success', `Perfil secundário ${uid} (${name}) removido com sucesso!`);
        const fresh = await collectDiagnostics(driver);
        setDiag(fresh);
      } else {
        pushLog('warn', `Não foi possível remover perfil ${uid}: ${out.trim()}`);
      }
    } finally {
      setBusy(false);
    }
  };

  const handleReboot = async () => {
    if (!driver || busy) return;
    try {
      await driver.reboot();
      pushLog('info', 'Comando de reinicialização enviado ao aparelho.');
      await handleDisconnect();
    } catch (err) {
      pushLog('error', `Erro ao reiniciar: ${err instanceof Error ? err.message : String(err)}`);
    }
  };

  const countForProfile = useMemo(() => {
    if (!diag) return 0;
    if (profile === 'safe') return diag.detectedDebloat.filter((d) => d.tier === 'safe').length;
    if (profile === 'turbo') return diag.detectedDebloat.length;
    return customSelected.size;
  }, [diag, profile, customSelected]);

  const toggleCustomPkg = (pkg: string) => {
    setCustomSelected((prev) => {
      const next = new Set(prev);
      if (next.has(pkg)) next.delete(pkg);
      else next.add(pkg);
      return next;
    });
  };

  const brandTips = diag ? getBrandPostTips(diag.brandId) : [];

  return (
    <div className="min-h-screen flex flex-col">
      {/* Header */}
      <header className="sticky top-0 z-30 border-b border-slate-800/80 bg-slate-950/80 backdrop-blur-md">
        <div className="max-w-6xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-9 h-9 rounded-xl bg-gradient-to-br from-emerald-400 to-cyan-500 flex items-center justify-center shadow-lg shadow-emerald-500/20">
              <Zap className="w-5 h-5 text-slate-950 fill-slate-950" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <span className="font-bold text-lg tracking-tight text-white">DroidBoost</span>
                <span className="text-[11px] font-semibold uppercase tracking-wider px-2 py-0.5 rounded-full bg-emerald-500/15 text-emerald-300 border border-emerald-500/30">
                  WebADB
                </span>
              </div>
              <p className="text-xs text-slate-400 hidden sm:block">
                Otimizador Android 1-Clique • Direto no navegador, sem instalar nada
              </p>
            </div>
          </div>

          {diag && (
            <div className="flex items-center gap-2">
              <div className="hidden md:flex items-center gap-2 px-3 py-1.5 rounded-lg bg-slate-900 border border-slate-800 text-xs">
                <span className="w-2 h-2 rounded-full bg-emerald-400 animate-pulse" />
                <span className="font-medium text-slate-200">{diag.model}</span>
                <span className="text-slate-500">•</span>
                <span className="text-cyan-300">{diag.brandLabel}</span>
              </div>
              <button
                onClick={handleRefreshDiag}
                disabled={busy}
                title="Atualizar diagnóstico"
                className="p-2 rounded-lg bg-slate-900 hover:bg-slate-800 border border-slate-800 text-slate-300 transition disabled:opacity-50"
              >
                <RefreshCw className={`w-4 h-4 ${busy ? 'animate-spin' : ''}`} />
              </button>
              <button
                onClick={handleReboot}
                disabled={busy}
                title="Reiniciar celular"
                className="px-3 py-2 rounded-lg bg-slate-900 hover:bg-amber-500/20 hover:text-amber-300 hover:border-amber-500/40 border border-slate-800 text-slate-300 text-xs font-medium flex items-center gap-1.5 transition disabled:opacity-50"
              >
                <Power className="w-3.5 h-3.5" />
                <span className="hidden sm:inline">Reiniciar</span>
              </button>
              <button
                onClick={handleDisconnect}
                disabled={busy}
                className="px-3 py-2 rounded-lg bg-slate-900 hover:bg-rose-500/20 hover:text-rose-300 hover:border-rose-500/40 border border-slate-800 text-slate-300 text-xs font-medium transition disabled:opacity-50"
              >
                Desconectar
              </button>
            </div>
          )}
        </div>
      </header>

      <main className="flex-1 max-w-6xl w-full mx-auto px-4 sm:px-6 py-8">
        {/* TELA DE CONEXÃO */}
        {!diag ? (
          <div className="max-w-3xl mx-auto space-y-8 py-6">
            <div className="text-center space-y-4">
              <div className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full bg-emerald-500/10 border border-emerald-500/25 text-emerald-300 text-xs font-medium">
                <ShieldCheck className="w-4 h-4" />
                100% Local no seu navegador • Backup automático • Trava anti-bootloop
              </div>
              <h1 className="text-3xl sm:text-5xl font-extrabold tracking-tight text-white leading-tight">
                Deixe seu Android mais rápido{' '}
                <span className="bg-gradient-to-r from-emerald-400 to-cyan-400 bg-clip-text text-transparent">
                  com 1 clique
                </span>
              </h1>
              <p className="text-slate-400 text-base sm:text-lg max-w-2xl mx-auto">
                Detecta automaticamente sua fabricante (Samsung, Xiaomi, Motorola, Realme/OPPO e
                Android puro), remove telemetria e bloatwares seguros, acelera animações, restringe
                apps pesados e compila o sistema — sem root e sem instalar programas no PC.
              </p>
            </div>

            {!webUsbOk && (
              <div className="p-4 rounded-xl bg-amber-500/10 border border-amber-500/30 flex items-start gap-3 text-amber-200 text-sm">
                <AlertTriangle className="w-5 h-5 shrink-0 mt-0.5 text-amber-400" />
                <div>
                  <p className="font-semibold">Navegador sem suporte a WebUSB</p>
                  <p className="text-amber-200/80 mt-0.5">
                    Abra este site no <strong>Google Chrome</strong>, <strong>Microsoft Edge</strong>,{' '}
                    <strong>Brave</strong> ou <strong>Opera</strong> no computador para conectar seu
                    celular via cabo USB.
                  </p>
                </div>
              </div>
            )}

            {errorMsg && (
              <div className="p-4 rounded-xl bg-rose-500/10 border border-rose-500/30 flex items-start gap-3 text-rose-200 text-sm">
                <AlertTriangle className="w-5 h-5 shrink-0 mt-0.5 text-rose-400" />
                <div>
                  <p className="font-semibold">Não foi possível conectar</p>
                  <p className="text-rose-200/85 mt-1">{errorMsg}</p>
                </div>
              </div>
            )}

            {/* Botões principais */}
            <div className="flex flex-col sm:flex-row items-center justify-center gap-3 pt-2">
              <button
                onClick={() => handleConnect(false)}
                disabled={connecting || !webUsbOk}
                className="w-full sm:w-auto px-8 py-4 rounded-2xl bg-gradient-to-r from-emerald-500 to-cyan-500 hover:from-emerald-400 hover:to-cyan-400 text-slate-950 font-bold text-base shadow-xl shadow-emerald-500/20 flex items-center justify-center gap-2.5 transition cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed"
              >
                <Usb className="w-5 h-5" />
                {connecting ? 'Aguardando autorização no celular...' : 'Conectar Celular via USB'}
              </button>

              <button
                onClick={() => handleConnect(true)}
                disabled={connecting}
                className="w-full sm:w-auto px-6 py-4 rounded-2xl bg-slate-900 hover:bg-slate-800 border border-slate-700/80 text-slate-200 font-semibold text-sm flex items-center justify-center gap-2 transition cursor-pointer"
              >
                <Play className="w-4 h-4 text-emerald-400" />
                Testar em Modo Demonstração
              </button>
            </div>

            {/* Passo a passo visual */}
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 pt-4">
              {[
                {
                  step: '1',
                  title: 'Ative a Depuração USB',
                  desc: 'No celular: Configurações → Sobre o telefone → toque 7x em "Número da compilação" → Opções do desenvolvedor → Depuração USB.',
                },
                {
                  step: '2',
                  title: 'Conecte o Cabo USB',
                  desc: 'Ligue o celular no computador, clique em "Conectar Celular" acima e aceite o aviso "Permitir depuração USB" na tela do celular.',
                },
                {
                  step: '3',
                  title: 'Clique em Otimizar',
                  desc: 'O DroidBoost faz backup automático, limpa bloatwares da sua marca, otimiza animações/2º plano e mostra o ganho real de RAM.',
                },
              ].map((item) => (
                <div
                  key={item.step}
                  className="p-5 rounded-2xl bg-slate-900/70 border border-slate-800/80 space-y-2"
                >
                  <div className="w-7 h-7 rounded-lg bg-emerald-500/15 border border-emerald-500/30 text-emerald-300 font-bold text-sm flex items-center justify-center">
                    {item.step}
                  </div>
                  <h3 className="font-semibold text-slate-100 text-sm">{item.title}</h3>
                  <p className="text-xs text-slate-400 leading-relaxed">{item.desc}</p>
                </div>
              ))}
            </div>

            <div className="p-4 rounded-xl bg-slate-900/50 border border-slate-800/70 flex items-start gap-3 text-xs text-slate-400">
              <Info className="w-4 h-4 shrink-0 mt-0.5 text-cyan-400" />
              <p>
                <strong className="text-slate-200">Dica técnica:</strong> se você já usa{' '}
                <code className="text-emerald-300">adb</code> no terminal deste computador, rode{' '}
                <code className="px-1.5 py-0.5 rounded bg-slate-800 text-emerald-300">
                  adb kill-server
                </code>{' '}
                antes de clicar em Conectar para liberar a interface USB para o navegador.
              </p>
            </div>
          </div>
        ) : (
          /* DASHBOARD CONECTADO */
          <div className="space-y-6">
            {driver?.isDemo && (
              <div className="px-4 py-2.5 rounded-xl bg-cyan-500/10 border border-cyan-500/30 text-cyan-200 text-xs flex items-center justify-between">
                <span>
                  <strong>Modo Demonstração ativo:</strong> simulando um Samsung Galaxy A17 5G para
                  você explorar todas as funções sem alterar nenhum aparelho real.
                </span>
              </div>
            )}

            {/* Cards de Diagnóstico */}
            <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
              {/* RAM */}
              <div className="p-4 rounded-2xl bg-slate-900/80 border border-slate-800 space-y-2">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span className="flex items-center gap-1.5">
                    <Cpu className="w-4 h-4 text-emerald-400" /> RAM Disponível
                  </span>
                  <span className="font-mono text-slate-300">
                    {(diag.ramTotalMB / 1024).toFixed(1)} GB
                  </span>
                </div>
                <div className="text-2xl font-bold text-white">
                  {diag.ramAvailableMB} <span className="text-sm font-normal text-slate-400">MB</span>
                </div>
                <div className="w-full h-1.5 bg-slate-800 rounded-full overflow-hidden">
                  <div
                    className="h-full bg-gradient-to-r from-emerald-400 to-cyan-400 transition-all"
                    style={{
                      width: `${Math.min(100, Math.round((diag.ramUsedMB / Math.max(1, diag.ramTotalMB)) * 100))}%`,
                    }}
                  />
                </div>
                <p className="text-[11px] text-slate-400">
                  Swap em uso: <span className="text-slate-200">{diag.swapUsedMB} MB</span> /{' '}
                  {diag.swapTotalMB} MB
                </p>
              </div>

              {/* Armazenamento */}
              <div className="p-4 rounded-2xl bg-slate-900/80 border border-slate-800 space-y-2">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span className="flex items-center gap-1.5">
                    <HardDrive className="w-4 h-4 text-cyan-400" /> Armazenamento
                  </span>
                  <span
                    className={`font-semibold ${
                      diag.storagePercent >= 85 ? 'text-rose-400' : 'text-emerald-400'
                    }`}
                  >
                    {diag.storagePercent}%
                  </span>
                </div>
                <div className="text-2xl font-bold text-white">
                  {diag.storageAvailGB}{' '}
                  <span className="text-sm font-normal text-slate-400">GB livres</span>
                </div>
                <div className="w-full h-1.5 bg-slate-800 rounded-full overflow-hidden">
                  <div
                    className={`h-full transition-all ${
                      diag.storagePercent >= 85 ? 'bg-rose-500' : 'bg-cyan-400'
                    }`}
                    style={{ width: `${Math.min(100, diag.storagePercent)}%` }}
                  />
                </div>
                <p className="text-[11px] text-slate-400">
                  {diag.storageUsedGB} GB usados de {diag.storageTotalGB} GB
                </p>
              </div>

              {/* Pacotes & Bloat */}
              <div className="p-4 rounded-2xl bg-slate-900/80 border border-slate-800 space-y-2">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span className="flex items-center gap-1.5">
                    <Layers className="w-4 h-4 text-violet-400" /> Bloatware Detectado
                  </span>
                  <span className="font-mono text-slate-300">{diag.activePackages.length} apps</span>
                </div>
                <div className="text-2xl font-bold text-white">
                  {diag.detectedDebloat.length}{' '}
                  <span className="text-sm font-normal text-slate-400">seguros p/ limpar</span>
                </div>
                <p className="text-[11px] text-slate-400">
                  + {diag.detectedBgCandidates.length} apps pesados em 2º plano
                </p>
              </div>

              {/* Sistema & Temperatura */}
              <div className="p-4 rounded-2xl bg-slate-900/80 border border-slate-800 space-y-2">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span className="flex items-center gap-1.5">
                    <Activity className="w-4 h-4 text-amber-400" /> Saúde & Fluidez
                  </span>
                  <span className="text-slate-300">Android {diag.androidVersion}</span>
                </div>
                <div className="text-2xl font-bold text-white">
                  {diag.batteryTempC}°C{' '}
                  <span className="text-sm font-normal text-slate-400">
                    • {diag.batteryLevel}% bat.
                  </span>
                </div>
                <p className="text-[11px] text-slate-400">
                  Animações: <strong className="text-slate-200">{diag.animationScale}x</strong>
                  {diag.ramPlusMB ? ` • RAM Plus: ${diag.ramPlusMB} MB` : ''}
                </p>
              </div>
            </div>

            {/* Alerta de Perfil Secundário (ex: Pasta Segura / Dual Messenger) */}
            {diag.secondaryUsers.length > 0 && (
              <div className="p-4 rounded-2xl bg-amber-500/10 border border-amber-500/30 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                <div className="flex items-start gap-3">
                  <AlertTriangle className="w-5 h-5 text-amber-400 shrink-0 mt-0.5" />
                  <div className="text-sm">
                    <p className="font-semibold text-amber-200">
                      Perfil secundário ativo detectado (
                      {diag.secondaryUsers.map((u) => `${u.name} #${u.id}`).join(', ')})
                    </p>
                    <p className="text-xs text-amber-200/80 mt-0.5">
                      Perfis secundários (Pasta Segura / Dual Messenger) duplicam o Google Play
                      Services e consomem ~80 MB de RAM fixos. Remova apenas se você NÃO usa.
                    </p>
                  </div>
                </div>
                <div className="flex gap-2 shrink-0">
                  {diag.secondaryUsers.map((u) => (
                    <button
                      key={u.id}
                      disabled={busy}
                      onClick={() => handleRemoveSecondaryUser(u.id, u.name)}
                      className="px-3 py-2 rounded-xl bg-amber-500/20 hover:bg-amber-500/30 border border-amber-500/40 text-amber-200 text-xs font-semibold transition cursor-pointer disabled:opacity-50"
                    >
                      Remover Perfil #{u.id}
                    </button>
                  ))}
                </div>
              </div>
            )}

            {/* Navegação por Abas */}
            <div className="flex items-center gap-2 border-b border-slate-800 pb-3">
              {[
                { id: 'optimize' as TabId, label: 'Otimizar (1 Clique)', icon: Sparkles },
                { id: 'storage' as TabId, label: 'Limpeza de Espaço', icon: Trash2 },
                { id: 'backup' as TabId, label: `Backup & Restaurar (${backups.length})`, icon: RotateCcw },
              ].map((t) => {
                const Icon = t.icon;
                const active = activeTab === t.id;
                return (
                  <button
                    key={t.id}
                    onClick={() => {
                      setActiveTab(t.id);
                      if (t.id === 'storage' && storageApps.length === 0) {
                        handleLoadStorage();
                      }
                    }}
                    className={`px-4 py-2 rounded-xl text-sm font-medium flex items-center gap-2 transition cursor-pointer ${
                      active
                        ? 'bg-emerald-500/15 text-emerald-300 border border-emerald-500/30'
                        : 'text-slate-400 hover:text-slate-200 hover:bg-slate-900 border border-transparent'
                    }`}
                  >
                    <Icon className="w-4 h-4" />
                    {t.label}
                  </button>
                );
              })}
            </div>

            {/* ABA 1: OTIMIZAR 1-CLIQUE */}
            {activeTab === 'optimize' && (
              <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                <div className="lg:col-span-2 space-y-5">
                  {/* Escolha do Perfil */}
                  <div className="p-5 rounded-2xl bg-slate-900/80 border border-slate-800 space-y-4">
                    <div className="flex items-center justify-between">
                      <h2 className="font-bold text-white flex items-center gap-2">
                        <Smartphone className="w-5 h-5 text-emerald-400" />
                        Perfil de Otimização ({diag.brandLabel})
                      </h2>
                      <span className="text-xs text-slate-400">
                        {countForProfile} pacote(s) selecionado(s)
                      </span>
                    </div>

                    <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                      {[
                        {
                          id: 'safe' as ProfileId,
                          title: 'Seguro',
                          badge: 'Recomendado',
                          desc: 'Telemetria, anúncios da fabricante, parceiros Meta/operadora + fluidez.',
                        },
                        {
                          id: 'turbo' as ProfileId,
                          title: 'Turbo',
                          badge: 'Máximo',
                          desc: 'Tudo do Seguro + GOS/Game Hub, AR Emoji, extras pesados e câmera em speed.',
                        },
                        {
                          id: 'custom' as ProfileId,
                          title: 'Personalizado',
                          badge: 'Manual',
                          desc: 'Escolha exatamente quais bloatwares deseja remover antes de iniciar.',
                        },
                      ].map((p) => (
                        <button
                          key={p.id}
                          onClick={() => setProfile(p.id)}
                          disabled={busy}
                          className={`text-left p-4 rounded-xl border transition cursor-pointer ${
                            profile === p.id
                              ? 'bg-emerald-500/10 border-emerald-500/50 ring-1 ring-emerald-500/30'
                              : 'bg-slate-950/60 border-slate-800 hover:border-slate-700'
                          }`}
                        >
                          <div className="flex items-center justify-between mb-1">
                            <span className="font-bold text-sm text-white">{p.title}</span>
                            <span className="text-[10px] font-semibold px-2 py-0.5 rounded-full bg-slate-800 text-emerald-300">
                              {p.badge}
                            </span>
                          </div>
                          <p className="text-xs text-slate-400 leading-relaxed">{p.desc}</p>
                        </button>
                      ))}
                    </div>

                    {/* Ajustes incluídos */}
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 pt-2">
                      {[
                        {
                          label: 'Animações em 0.5x (2x mais ágil)',
                          checked: reduceAnimations,
                          set: setReduceAnimations,
                        },
                        {
                          label: 'Desativar desfoques pesados de janela',
                          checked: disableWindowBlurs,
                          set: setDisableWindowBlurs,
                        },
                        {
                          label: `Restringir 2º plano (${diag.detectedBgCandidates.length} apps pesados)`,
                          checked: restrictBackground,
                          set: setRestrictBackground,
                        },
                        {
                          label: 'Compilar apps principais (speed-profile)',
                          checked: compileCoreApps,
                          set: setCompileCoreApps,
                        },
                        {
                          label: 'Compilar Câmera Nativa em modo speed',
                          checked: compileCameraSpeed,
                          set: setCompileCameraSpeed,
                        },
                        ...(diag.brandId === 'samsung'
                          ? [
                              {
                                label: 'Ajustar RAM Plus para 2 GB (se 4 GB)',
                                checked: adjustRamPlus2GB,
                                set: setAdjustRamPlus2GB,
                              },
                            ]
                          : []),
                      ].map((opt) => (
                        <label
                          key={opt.label}
                          className="flex items-center gap-2.5 px-3 py-2.5 rounded-xl bg-slate-950/60 border border-slate-800/80 text-xs text-slate-200 cursor-pointer hover:border-slate-700"
                        >
                          <input
                            type="checkbox"
                            checked={opt.checked}
                            onChange={(e) => opt.set(e.target.checked)}
                            disabled={busy}
                            className="accent-emerald-500 w-4 h-4 rounded"
                          />
                          <span>{opt.label}</span>
                        </label>
                      ))}
                    </div>

                    {/* Lista Personalizada */}
                    {profile === 'custom' && (
                      <div className="pt-3 border-t border-slate-800 space-y-2 max-h-64 overflow-y-auto pr-1">
                        {diag.detectedDebloat.length === 0 ? (
                          <p className="text-xs text-emerald-300">
                            Seu aparelho já está limpo! Nenhum bloatware conhecido encontrado.
                          </p>
                        ) : (
                          diag.detectedDebloat.map((item) => (
                            <label
                              key={item.pkg}
                              className="flex items-start gap-3 p-2.5 rounded-xl bg-slate-950/70 border border-slate-800/70 hover:border-slate-700 cursor-pointer"
                            >
                              <input
                                type="checkbox"
                                checked={customSelected.has(item.pkg)}
                                onChange={() => toggleCustomPkg(item.pkg)}
                                className="accent-emerald-500 mt-0.5 w-4 h-4"
                              />
                              <div className="min-w-0 flex-1">
                                <div className="flex items-center gap-2">
                                  <span className="text-xs font-semibold text-white">
                                    {item.name}
                                  </span>
                                  <span className="text-[10px] px-1.5 py-0.5 rounded bg-slate-800 text-slate-400">
                                    {item.tier === 'safe' ? 'Seguro' : 'Turbo'}
                                  </span>
                                </div>
                                <p className="text-[11px] text-slate-400">{item.description}</p>
                                <p className="text-[10px] font-mono text-slate-500 truncate">
                                  {item.pkg}
                                </p>
                              </div>
                            </label>
                          ))
                        )}
                      </div>
                    )}

                    {/* BOTÃO PRINCIPAL 1-CLIQUE */}
                    <div className="pt-2">
                      <button
                        onClick={handleRunOptimize}
                        disabled={busy}
                        className="w-full py-4 rounded-2xl bg-gradient-to-r from-emerald-500 to-cyan-500 hover:from-emerald-400 hover:to-cyan-400 text-slate-950 font-extrabold text-base shadow-xl shadow-emerald-500/20 flex items-center justify-center gap-2.5 transition cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed"
                      >
                        <Zap className="w-5 h-5 fill-slate-950" />
                        {busy ? 'Otimizando seu Android...' : 'OTIMIZAR AGORA (1 CLIQUE)'}
                      </button>
                      <p className="text-[11px] text-center text-slate-500 mt-2">
                        Backup automático feito antes de qualquer alteração • Pacotes vitais do
                        sistema protegidos contra remoção
                      </p>
                    </div>
                  </div>

                  {/* Barra de Progresso */}
                  {(busy || progress > 0) && (
                    <div className="p-4 rounded-2xl bg-slate-900/80 border border-slate-800 space-y-2">
                      <div className="flex items-center justify-between text-xs">
                        <span className="text-slate-200 font-medium">{stage}</span>
                        <span className="font-mono text-emerald-400 font-bold">{progress}%</span>
                      </div>
                      <div className="w-full h-2 bg-slate-800 rounded-full overflow-hidden">
                        <div
                          className="h-full bg-gradient-to-r from-emerald-400 to-cyan-400 transition-all duration-300"
                          style={{ width: `${progress}%` }}
                        />
                      </div>
                    </div>
                  )}

                  {/* Comparativo Antes vs Depois */}
                  {result && (
                    <div className="p-5 rounded-2xl bg-emerald-500/10 border border-emerald-500/30 space-y-4">
                      <div className="flex items-center gap-2 text-emerald-300 font-bold">
                        <CheckCircle2 className="w-5 h-5" />
                        Otimização Concluída — Antes vs. Depois
                      </div>
                      <div className="grid grid-cols-2 sm:grid-cols-5 gap-3">
                        <div className="p-3 rounded-xl bg-slate-950/70 border border-slate-800">
                          <p className="text-[11px] text-slate-400">RAM Disponível</p>
                          <p className="text-sm font-bold text-white mt-1">
                            {result.before.ramAvailableMB} →{' '}
                            <span className="text-emerald-400">{result.after.ramAvailableMB} MB</span>
                          </p>
                        </div>
                        <div className="p-3 rounded-xl bg-slate-950/70 border border-slate-800">
                          <p className="text-[11px] text-slate-400">Bloatwares Removidos</p>
                          <p className="text-lg font-bold text-emerald-400 mt-0.5">
                            {result.removedCount}
                          </p>
                        </div>
                        <div className="p-3 rounded-xl bg-slate-950/70 border border-slate-800">
                          <p className="text-[11px] text-slate-400">2º Plano Restrito</p>
                          <p className="text-lg font-bold text-cyan-400 mt-0.5">
                            {result.bgRestrictedCount}
                          </p>
                        </div>
                        <div className="p-3 rounded-xl bg-slate-950/70 border border-slate-800">
                          <p className="text-[11px] text-slate-400">Apps Compilados</p>
                          <p className="text-lg font-bold text-violet-400 mt-0.5">
                            {result.compiledCount}
                          </p>
                        </div>
                        <div className="p-3 rounded-xl bg-slate-950/70 border border-slate-800">
                          <p className="text-[11px] text-slate-400">Cache Liberado</p>
                          <p className="text-lg font-bold text-amber-400 mt-0.5">
                            {result.cacheFreedMB >= 1024
                              ? `${(result.cacheFreedMB / 1024).toFixed(1)} GB`
                              : `${result.cacheFreedMB} MB`}
                          </p>
                        </div>
                      </div>
                    </div>
                  )}

                  {/* Terminal / Log em Tempo Real */}
                  {logs.length > 0 && (
                    <div className="rounded-2xl bg-slate-950 border border-slate-800 overflow-hidden">
                      <div className="px-4 py-2.5 border-b border-slate-800 flex items-center justify-between text-xs text-slate-400">
                        <span className="flex items-center gap-2 font-mono">
                          <Terminal className="w-3.5 h-3.5 text-emerald-400" />
                          Console WebADB ({logs.length} eventos)
                        </span>
                      </div>
                      <div className="p-3 max-h-56 overflow-y-auto font-mono text-[11px] space-y-1">
                        {logs.map((l, idx) => (
                          <div key={idx} className="flex gap-2">
                            <span className="text-slate-600 shrink-0">[{l.time}]</span>
                            <span
                              className={
                                l.level === 'success'
                                  ? 'text-emerald-400'
                                  : l.level === 'warn'
                                  ? 'text-amber-300'
                                  : l.level === 'error'
                                  ? 'text-rose-400'
                                  : 'text-slate-300'
                              }
                            >
                              {l.message}
                            </span>
                          </div>
                        ))}
                      </div>
                    </div>
                  )}
                </div>

                {/* Coluna Lateral: Dicas específicas da marca */}
                <div className="space-y-4">
                  <div className="p-5 rounded-2xl bg-slate-900/80 border border-slate-800 space-y-3">
                    <h3 className="font-bold text-sm text-white flex items-center gap-2">
                      <ShieldCheck className="w-4 h-4 text-cyan-400" />
                      Ajustes Recomendados ({diag.brandLabel})
                    </h3>
                    <div className="space-y-3">
                      {brandTips.map((tip) => (
                        <div
                          key={tip.title}
                          className="p-3 rounded-xl bg-slate-950/60 border border-slate-800/80 space-y-1"
                        >
                          <p className="text-xs font-semibold text-emerald-300">{tip.title}</p>
                          <p className="text-[11px] text-slate-400 leading-relaxed">{tip.detail}</p>
                        </div>
                      ))}
                    </div>
                  </div>
                </div>
              </div>
            )}

            {/* ABA 2: LIMPEZA DE ESPAÇO */}
            {activeTab === 'storage' && (
              <div className="p-5 rounded-2xl bg-slate-900/80 border border-slate-800 space-y-4">
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                  <div>
                    <h2 className="font-bold text-white">Maiores Consumidores de Armazenamento</h2>
                    <p className="text-xs text-slate-400 mt-0.5">
                      Inclui jogos/apps em suspensão profunda ou desativados que ainda ocupam GB no
                      aparelho.
                    </p>
                  </div>
                  <div className="flex gap-2">
                    <button
                      onClick={handleLoadStorage}
                      disabled={loadingStorage || busy}
                      className="px-3.5 py-2 rounded-xl bg-slate-800 hover:bg-slate-700 text-xs font-medium text-slate-200 transition cursor-pointer"
                    >
                      {loadingStorage ? 'Analisando...' : 'Reanalisar'}
                    </button>
                    <button
                      onClick={handleUninstallSelected}
                      disabled={selectedUninstall.size === 0 || busy}
                      className="px-4 py-2 rounded-xl bg-rose-500 hover:bg-rose-400 text-slate-950 text-xs font-bold flex items-center gap-1.5 transition cursor-pointer disabled:opacity-40"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                      Desinstalar ({selectedUninstall.size})
                    </button>
                  </div>
                </div>

                {loadingStorage ? (
                  <p className="text-sm text-slate-400 py-8 text-center">
                    Lendo estatísticas de disco via WebADB...
                  </p>
                ) : storageApps.length === 0 ? (
                  <p className="text-sm text-slate-400 py-8 text-center">
                    Nenhum app de usuário acima de 50 MB encontrado.
                  </p>
                ) : (
                  <div className="divide-y divide-slate-800/80 border border-slate-800 rounded-xl overflow-hidden">
                    {storageApps.map((item) => {
                      const checked = selectedUninstall.has(item.pkg);
                      return (
                        <label
                          key={item.pkg}
                          className={`flex items-center justify-between gap-3 px-4 py-3 text-xs transition ${
                            item.isProtected
                              ? 'opacity-50 cursor-not-allowed bg-slate-950/40'
                              : 'hover:bg-slate-800/40 cursor-pointer'
                          }`}
                        >
                          <div className="flex items-center gap-3 min-w-0">
                            <input
                              type="checkbox"
                              disabled={item.isProtected || busy}
                              checked={checked}
                              onChange={() => {
                                setSelectedUninstall((prev) => {
                                  const next = new Set(prev);
                                  if (next.has(item.pkg)) next.delete(item.pkg);
                                  else next.add(item.pkg);
                                  return next;
                                });
                              }}
                              className="accent-rose-500 w-4 h-4 shrink-0"
                            />
                            <div className="min-w-0">
                              <div className="flex items-center gap-2 flex-wrap">
                                <span className="font-mono text-slate-100 truncate">
                                  {item.pkg}
                                </span>
                                {item.isDisabled && (
                                  <span className="px-1.5 py-0.5 rounded bg-amber-500/20 text-amber-300 text-[10px] font-semibold">
                                    Desativado / Suspenso
                                  </span>
                                )}
                                {item.isProtected && (
                                  <span className="px-1.5 py-0.5 rounded bg-emerald-500/15 text-emerald-300 text-[10px] font-semibold">
                                    Protegido
                                  </span>
                                )}
                              </div>
                              <p className="text-[11px] text-slate-500">
                                App: {item.appMB} MB • Dados/Cache: {item.dataMB} MB
                              </p>
                            </div>
                          </div>
                          <span className="font-bold text-slate-100 shrink-0 font-mono">
                            {item.totalMB >= 1000
                              ? `${(item.totalMB / 1000).toFixed(2)} GB`
                              : `${item.totalMB} MB`}
                          </span>
                        </label>
                      );
                    })}
                  </div>
                )}
              </div>
            )}

            {/* ABA 3: BACKUP & RESTAURAR */}
            {activeTab === 'backup' && (
              <div className="p-5 rounded-2xl bg-slate-900/80 border border-slate-800 space-y-4">
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                  <div>
                    <h2 className="font-bold text-white">Backups de Segurança & Restauração</h2>
                    <p className="text-xs text-slate-400 mt-0.5">
                      Restaure qualquer app do sistema removido e volte animações/desfoques para o
                      padrão com 1 clique.
                    </p>
                  </div>
                  <button
                    onClick={handleManualBackup}
                    disabled={busy}
                    className="px-4 py-2 rounded-xl bg-emerald-500/15 hover:bg-emerald-500/25 border border-emerald-500/30 text-emerald-300 text-xs font-semibold flex items-center gap-1.5 transition cursor-pointer"
                  >
                    <Download className="w-4 h-4" />
                    Criar & Baixar Backup Agora
                  </button>
                </div>

                {backups.length === 0 ? (
                  <p className="text-sm text-slate-400 py-8 text-center">
                    Nenhum backup salvo ainda neste navegador. Ele é criado automaticamente ao
                    clicar em Otimizar.
                  </p>
                ) : (
                  <div className="space-y-3">
                    {backups.map((b) => (
                      <div
                        key={b.id}
                        className="p-4 rounded-xl bg-slate-950/70 border border-slate-800 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
                      >
                        <div>
                          <p className="text-sm font-semibold text-white">
                            {b.model}{' '}
                            <span className="text-xs font-normal text-slate-400">
                              ({b.brandLabel})
                            </span>
                          </p>
                          <p className="text-xs text-slate-400 mt-0.5">
                            {new Date(b.createdAt).toLocaleString('pt-BR')} •{' '}
                            <strong className="text-slate-200">{b.packages.length}</strong> pacotes
                            salvos
                          </p>
                        </div>
                        <div className="flex items-center gap-2">
                          <button
                            onClick={() =>
                              downloadTextFile(
                                `backup_${b.model.replace(/\s+/g, '_')}.txt`,
                                b.packages.join('\n')
                              )
                            }
                            className="px-3 py-2 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-200 text-xs font-medium flex items-center gap-1.5 cursor-pointer"
                          >
                            <Download className="w-3.5 h-3.5" />
                            .txt
                          </button>
                          <button
                            onClick={() => handleRestore(b)}
                            disabled={busy}
                            className="px-3.5 py-2 rounded-lg bg-amber-500/20 hover:bg-amber-500/30 border border-amber-500/40 text-amber-200 text-xs font-semibold flex items-center gap-1.5 cursor-pointer disabled:opacity-50"
                          >
                            <RotateCcw className="w-3.5 h-3.5" />
                            Restaurar Tudo
                          </button>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}
          </div>
        )}
      </main>

      <footer className="border-t border-slate-900 py-4 text-center text-xs text-slate-500">
        DroidBoost Web • Execução 100% local via WebUSB/WebADB • Nenhum dado sai do seu computador
      </footer>
    </div>
  );
}
