import { useState } from 'react';
import {
  Battery, CalendarClock, CheckCircle2, ChevronDown, Download, Eye, FolderOpen,
  Gamepad2, History, ShieldCheck, Smartphone, Sparkles, Usb, Zap,
} from 'lucide-react';
import type { Strings } from '../i18n';

export const APK_URL =
  'https://github.com/robyy2k/droidboost-web/releases/latest/download/droidboost.apk';

function PhoneMock({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <div className="mx-auto w-[220px] shrink-0 rounded-[2rem] border border-slate-700 bg-slate-950 p-2 shadow-2xl shadow-emerald-500/10">
      <div className="rounded-[1.6rem] bg-slate-900 overflow-hidden">
        <div className="flex items-center justify-between px-4 pt-3 text-[10px] text-slate-400">
          <span>09:41</span>
          <span className="w-14 h-3.5 rounded-full bg-slate-950" />
          <span>5G ▰</span>
        </div>
        <div className="px-4 py-3 space-y-3">
          <div className="flex items-center gap-2">
            <span className="w-6 h-6 rounded-lg bg-gradient-to-br from-emerald-400 to-cyan-500 flex items-center justify-center">
              <Zap className="w-3.5 h-3.5 text-slate-950 fill-slate-950" />
            </span>
            <div>
              <p className="text-xs font-bold text-white leading-none">DroidBoost</p>
              <p className="text-[10px] text-slate-400">{title}</p>
            </div>
          </div>
          {children}
        </div>
      </div>
    </div>
  );
}

function Bar({ pct, color }: { pct: number; color: string }) {
  return (
    <div className="h-1.5 rounded-full bg-slate-800 overflow-hidden">
      <div className={`h-full ${color}`} style={{ width: `${pct}%` }} />
    </div>
  );
}

export default function Landing({ t, onOptimize }: { t: Strings; onOptimize: () => void }) {
  const [openFaq, setOpenFaq] = useState<number | null>(0);
  const features = [
    { icon: Eye, title: t.f1t, desc: t.f1d },
    { icon: ShieldCheck, title: t.f2t, desc: t.f2d },
    { icon: Gamepad2, title: t.f3t, desc: t.f3d },
    { icon: FolderOpen, title: t.f4t, desc: t.f4d },
    { icon: Battery, title: t.f5t, desc: t.f5d },
    { icon: History, title: t.f6t, desc: t.f6d },
  ];
  const faqs = [
    [t.faq1q, t.faq1a], [t.faq2q, t.faq2a], [t.faq3q, t.faq3a], [t.faq4q, t.faq4a], [t.faq5q, t.faq5a],
  ];
  const ba = [
    { label: t.baRam, before: '740 MB', after: '1.290 MB', bPct: 35, aPct: 68 },
    { label: t.baBloat, before: '23', after: '0', bPct: 85, aPct: 4 },
    { label: t.baAnim, before: '1.0x', after: '0.5x', bPct: 60, aPct: 30 },
    { label: t.baCache, before: '~1,8 GB', after: '~0 GB', bPct: 75, aPct: 3 },
  ];

  return (
    <div className="space-y-16 py-4">
      {/* HERO */}
      <section className="text-center space-y-5 max-w-3xl mx-auto">
        <div className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full bg-emerald-500/10 border border-emerald-500/25 text-emerald-300 text-xs font-medium">
          <ShieldCheck className="w-4 h-4" /> {t.heroBadge}
        </div>
        <h1 className="text-4xl sm:text-6xl font-extrabold tracking-tight text-white leading-tight">
          {t.heroTitle1}{' '}
          <span className="bg-gradient-to-r from-emerald-400 to-cyan-400 bg-clip-text text-transparent">
            {t.heroTitle2}
          </span>
        </h1>
        <p className="text-slate-400 text-base sm:text-lg max-w-2xl mx-auto">{t.heroSub}</p>
        <div className="flex flex-col sm:flex-row items-center justify-center gap-3 pt-2">
          <button
            onClick={onOptimize}
            className="w-full sm:w-auto px-8 py-4 rounded-2xl bg-gradient-to-r from-emerald-500 to-cyan-500 hover:from-emerald-400 hover:to-cyan-400 text-slate-950 font-bold text-base shadow-xl shadow-emerald-500/20 flex items-center justify-center gap-2.5 transition cursor-pointer"
          >
            <Usb className="w-5 h-5" /> {t.heroCtaWeb}
          </button>
          <a
            href={APK_URL}
            className="w-full sm:w-auto px-8 py-4 rounded-2xl bg-slate-900 hover:bg-slate-800 border border-emerald-500/40 text-emerald-300 font-bold text-base flex items-center justify-center gap-2.5 transition"
          >
            <Download className="w-5 h-5" /> {t.heroCtaApk}
          </a>
        </div>
        <p className="text-xs text-slate-500">{t.heroNote}</p>
      </section>

      {/* MOCKUPS DO APK */}
      <section className="flex gap-5 overflow-x-auto pb-2 justify-start lg:justify-center px-1">
        <PhoneMock title={t.mockHome}>
          <div className="grid grid-cols-2 gap-2">
            <div className="rounded-xl bg-emerald-500/15 border border-emerald-500/40 p-2.5 text-center text-xs font-bold text-emerald-300">{t.mockSafe}</div>
            <div className="rounded-xl bg-slate-950 border border-slate-800 p-2.5 text-center text-xs font-bold text-slate-300">{t.mockTurbo}</div>
          </div>
          <div className="space-y-1.5 text-[10px] text-slate-400">
            <p className="flex justify-between"><span>{t.mockRamFree}</span><span className="text-emerald-300 font-bold">1.290 MB</span></p>
            <Bar pct={68} color="bg-emerald-400" />
            <p className="flex justify-between"><span>{t.mockStorage}</span><span className="text-cyan-300 font-bold">38 GB</span></p>
            <Bar pct={45} color="bg-cyan-400" />
          </div>
          <div className="rounded-xl bg-gradient-to-r from-emerald-500 to-cyan-500 py-2.5 text-center text-xs font-extrabold text-slate-950">
            {t.mockOptimizeBtn}
          </div>
        </PhoneMock>
        <PhoneMock title={t.mockData}>
          {[
            [t.mockRamFree, '1.290 / 3.532 MB', 68, 'bg-emerald-400'],
            [t.mockStorage, '71 / 109 GB', 65, 'bg-cyan-400'],
            [t.mockBattery, '68% • 33,5°C', 68, 'bg-amber-400'],
          ].map(([label, value, pct, color]) => (
            <div key={label as string} className="rounded-xl bg-slate-950/70 border border-slate-800 p-2.5 space-y-1.5">
              <p className="flex justify-between text-[10px] text-slate-400">
                <span>{label}</span><span className="text-slate-100 font-semibold">{value}</span>
              </p>
              <Bar pct={pct as number} color={color as string} />
            </div>
          ))}
          <p className="text-[10px] text-slate-500 flex items-center gap-1">
            <Smartphone className="w-3 h-3" /> Samsung Galaxy A17 • Android 16
          </p>
        </PhoneMock>
        <PhoneMock title={t.mockClean}>
          {[
            ['Pokémon TCG Pocket', '4,4 GB'], ['TikTok', '2,4 GB'], ['Spotify', '4,0 GB'], ['Free Fire', '1,7 GB'],
          ].map(([name, size]) => (
            <div key={name} className="flex items-center justify-between rounded-xl bg-slate-950/70 border border-slate-800 px-2.5 py-2 text-[10px]">
              <span className="text-slate-200 font-medium truncate">{name}</span>
              <span className="font-mono font-bold text-slate-100">{size}</span>
            </div>
          ))}
          <div className="rounded-xl bg-rose-500/15 border border-rose-500/40 py-2 text-center text-[11px] font-bold text-rose-300">
            {t.uninstall} (2)
          </div>
        </PhoneMock>
      </section>

      {/* ANTES x DEPOIS */}
      <section className="max-w-3xl mx-auto space-y-4">
        <h2 className="text-2xl font-bold text-white text-center flex items-center justify-center gap-2">
          <Sparkles className="w-5 h-5 text-emerald-400" /> {t.beforeAfterTitle}
        </h2>
        <div className="rounded-2xl bg-slate-900/80 border border-slate-800 p-5 space-y-4">
          <div className="grid grid-cols-[1fr_auto_auto] gap-x-4 text-xs font-semibold text-slate-400">
            <span /><span className="w-24 text-center">{t.before}</span><span className="w-24 text-center text-emerald-300">{t.after}</span>
          </div>
          {ba.map((row) => (
            <div key={row.label} className="grid grid-cols-[1fr_auto_auto] gap-x-4 items-center">
              <span className="text-sm text-slate-200">{row.label}</span>
              <span className="w-24 space-y-1">
                <span className="block text-center text-xs font-mono text-rose-300">{row.before}</span>
                <Bar pct={row.bPct} color="bg-rose-500/70" />
              </span>
              <span className="w-24 space-y-1">
                <span className="block text-center text-xs font-mono font-bold text-emerald-300">{row.after}</span>
                <Bar pct={row.aPct} color="bg-emerald-400" />
              </span>
            </div>
          ))}
          <p className="text-[11px] text-slate-500">{t.baNote}</p>
        </div>
      </section>

      {/* FUNÇÕES */}
      <section className="space-y-5">
        <h2 className="text-2xl font-bold text-white text-center">{t.featuresTitle}</h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {features.map((f) => (
            <div key={f.title} className="p-5 rounded-2xl bg-slate-900/70 border border-slate-800/80 space-y-2">
              <f.icon className="w-6 h-6 text-emerald-400" />
              <h3 className="font-semibold text-slate-100">{f.title}</h3>
              <p className="text-sm text-slate-400 leading-relaxed">{f.desc}</p>
            </div>
          ))}
        </div>
      </section>

      {/* APK + AGENDAMENTO */}
      <section className="rounded-3xl bg-gradient-to-br from-emerald-500/15 via-slate-900 to-cyan-500/10 border border-emerald-500/30 p-6 sm:p-8 space-y-5">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div>
            <h2 className="text-2xl font-bold text-white">{t.apkTitle}</h2>
            <p className="text-sm text-slate-400 mt-1 max-w-xl">{t.apkSub}</p>
          </div>
          <a
            href={APK_URL}
            className="shrink-0 px-7 py-4 rounded-2xl bg-gradient-to-r from-emerald-500 to-cyan-500 hover:from-emerald-400 hover:to-cyan-400 text-slate-950 font-extrabold shadow-xl shadow-emerald-500/20 flex items-center justify-center gap-2.5 transition"
          >
            <Download className="w-5 h-5" /> {t.downloadApk}
          </a>
        </div>
        <ol className="grid grid-cols-1 sm:grid-cols-3 gap-3 text-sm">
          {[t.apkStep1, t.apkStep2, t.apkStep3].map((step, i) => (
            <li key={step} className="flex gap-3 p-4 rounded-2xl bg-slate-950/60 border border-slate-800">
              <span className="w-7 h-7 shrink-0 rounded-lg bg-emerald-500/15 border border-emerald-500/30 text-emerald-300 font-bold flex items-center justify-center">{i + 1}</span>
              <span className="text-slate-300">{step}</span>
            </li>
          ))}
        </ol>
        <p className="flex items-start gap-2 text-xs text-cyan-200 bg-cyan-500/10 border border-cyan-500/25 rounded-xl px-4 py-3">
          <CalendarClock className="w-4 h-4 shrink-0 mt-0.5" /> {t.scheduleNote}
        </p>
      </section>

      {/* FAQ */}
      <section className="max-w-3xl mx-auto space-y-4">
        <h2 className="text-2xl font-bold text-white text-center">{t.faqTitle}</h2>
        <div className="space-y-2.5">
          {faqs.map(([q, a], i) => (
            <div key={q} className="rounded-2xl bg-slate-900/80 border border-slate-800 overflow-hidden">
              <button
                onClick={() => setOpenFaq(openFaq === i ? null : i)}
                className="w-full flex items-center justify-between gap-3 px-5 py-4 text-left text-sm font-semibold text-slate-100 cursor-pointer"
              >
                {q}
                <ChevronDown className={`w-4 h-4 shrink-0 text-emerald-400 transition ${openFaq === i ? 'rotate-180' : ''}`} />
              </button>
              {openFaq === i && <p className="px-5 pb-4 text-sm text-slate-400 leading-relaxed">{a}</p>}
            </div>
          ))}
        </div>
        <p className="flex items-center justify-center gap-2 text-xs text-slate-500 pt-2">
          <CheckCircle2 className="w-4 h-4 text-emerald-400" /> {t.heroBadge}
        </p>
      </section>
    </div>
  );
}
