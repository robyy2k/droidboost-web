export interface HistoryEntry {
  id: string;
  at: string; // ISO
  profile: string;
  model: string;
  removed: number;
  restricted: number;
  cacheFreedMB: number;
  spaceGainMB: number;
}

const KEY = 'droidboost_history_v1';

export function loadHistory(): HistoryEntry[] {
  try {
    const raw = localStorage.getItem(KEY);
    const parsed = raw ? JSON.parse(raw) : [];
    return Array.isArray(parsed) ? parsed : [];
  } catch { return []; }
}

export function addHistory(entry: Omit<HistoryEntry, 'id' | 'at'>): HistoryEntry[] {
  const rec: HistoryEntry = { ...entry, id: `${Date.now()}`, at: new Date().toISOString() };
  const updated = [rec, ...loadHistory()].slice(0, 50);
  try { localStorage.setItem(KEY, JSON.stringify(updated)); } catch { /* ignore */ }
  return updated;
}

export function clearHistory(): HistoryEntry[] {
  try { localStorage.removeItem(KEY); } catch { /* ignore */ }
  return [];
}
