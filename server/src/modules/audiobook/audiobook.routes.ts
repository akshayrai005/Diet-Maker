import { Router } from 'express';
import { requireAuth } from '../../middleware/auth';

export const audiobookRouter = Router();
audiobookRouter.use(requireAuth as any);

export type Theme = 'business' | 'struggle' | 'success' | 'persistence';

export const THEME_LABEL: Record<Theme, string> = {
  business: 'Business',
  struggle: 'Struggle',
  success: 'Success',
  persistence: 'Failure and persistence',
};

/**
 * LibriVox recordings (public domain, read by human volunteers) grouped by theme.
 * Changing this list changes the stories without a new app release.
 */
export const BOOKS: { id: number; theme: Theme }[] = [
  // business
  { id: 4431, theme: 'business' }, // Henry Ford, My Life and Work
  { id: 3700, theme: 'business' }, // Acres of Diamonds
  { id: 3582, theme: 'business' }, // The Science of Getting Rich
  { id: 5397, theme: 'business' }, // Captains of Industry
  { id: 2902, theme: 'business' }, // The Path of Prosperity
  { id: 4277, theme: 'business' }, // Living on Half a Dime a Day
  { id: 1143, theme: 'business' }, // Autobiography of Benjamin Franklin
  // struggle
  { id: 2632, theme: 'struggle' }, // Up from Slavery
  { id: 1123, theme: 'struggle' }, // Frederick Douglass
  { id: 17118, theme: 'struggle' }, // Daniel Boone, Backwoodsman
  { id: 8715, theme: 'struggle' }, // The Man Who Dared a King
  // success
  { id: 1968, theme: 'success' }, // As a Man Thinketh
  { id: 1102, theme: 'success' }, // How to Live on Twenty-Four Hours a Day
  { id: 6399, theme: 'success' }, // The Science of Being Great
  { id: 4416, theme: 'success' }, // Zorra Boys, or How to Succeed
  { id: 3516, theme: 'success' }, // Mental Efficiency
  { id: 2949, theme: 'success' }, // Mastery of Destiny
  { id: 2664, theme: 'success' }, // The Majesty of Calmness
  { id: 1730, theme: 'success' }, // The Power of Concentration
  // failure and persistence
  { id: 19711, theme: 'persistence' }, // Stories of Grit
  { id: 6483, theme: 'persistence' }, // Will and the Way Stories
  { id: 16933, theme: 'persistence' }, // Story of Edison
  { id: 2680, theme: 'persistence' }, // Hero Tales from American History
  { id: 2114, theme: 'persistence' }, // Four Great Americans
  { id: 707, theme: 'persistence' }, // Edison, His Life and Inventions
  { id: 15579, theme: 'persistence' }, // Benjamin Franklin (McKown)
  { id: 1095, theme: 'persistence' }, // Meditations of Marcus Aurelius
];

const MIN_SECONDS = 120; // skip forewords and credits
const MAX_SECONDS = 45 * 60; // a daily story, not a whole afternoon

export interface PoolEntry {
  bookId: number;
  theme: Theme;
  bookTitle: string;
  author: string;
  sectionNumber: number;
  sectionTitle: string;
  seconds: number;
  audioUrl: string;
  reader: string;
  pageUrl: string;
}

interface LoadedBook {
  id: number;
  theme: Theme;
  title: string;
  author: string;
  pageUrl: string;
  sections: Omit<PoolEntry, 'bookId' | 'theme' | 'bookTitle' | 'author' | 'pageUrl'>[];
}

/** Turns one LibriVox API book object into our shape. Returns null if it is not usable English audio. */
export function parseBook(raw: any, theme: Theme): LoadedBook | null {
  if (!raw || String(raw.language ?? 'English').toLowerCase() !== 'english') return null;
  const a = Array.isArray(raw.authors) ? raw.authors[0] : null;
  const author = a ? `${a.first_name ?? ''} ${a.last_name ?? ''}`.trim() : '';
  const sections: LoadedBook['sections'] = [];
  for (const s of Array.isArray(raw.sections) ? raw.sections : []) {
    const seconds = parseInt(String(s.playtime ?? '0'), 10) || 0;
    if (seconds < MIN_SECONDS || seconds > MAX_SECONDS) continue;
    let url = String(s.listen_url ?? '').trim().replace(/^http:\/\//, 'https://');
    if (!url) continue;
    if (!/\.mp3$/i.test(url)) url += '.mp3';
    const r = Array.isArray(s.readers) && s.readers[0] ? String(s.readers[0].display_name ?? '') : '';
    sections.push({
      sectionNumber: parseInt(String(s.section_number ?? '0'), 10) || sections.length + 1,
      sectionTitle: String(s.title ?? '').trim() || `Part ${sections.length + 1}`,
      seconds,
      audioUrl: url,
      reader: r,
    });
  }
  if (!sections.length) return null;
  return {
    id: parseInt(String(raw.id), 10),
    theme,
    title: String(raw.title ?? '').trim(),
    author,
    pageUrl: String(raw.url_librivox ?? `https://librivox.org/search?primary_key=${raw.id}&search_category=id`),
    sections,
  };
}

/**
 * Builds the ordered pool. Books are walked round-robin inside each theme (so the same book never
 * comes twice in a row), then the four themes are interleaved. Order depends only on BOOKS and each
 * book's section list, so day N always maps to the same entry.
 */
export function buildPool(books: LoadedBook[]): PoolEntry[] {
  const themes: Theme[] = ['business', 'struggle', 'success', 'persistence'];
  const perTheme = themes.map((t) => {
    const bs = books.filter((b) => b.theme === t);
    const out: PoolEntry[] = [];
    const max = Math.max(0, ...bs.map((b) => b.sections.length));
    for (let i = 0; i < max; i++) {
      for (const b of bs) {
        const s = b.sections[i];
        if (s) out.push({ bookId: b.id, theme: b.theme, bookTitle: b.title, author: b.author, pageUrl: b.pageUrl, ...s });
      }
    }
    return out;
  });
  const pool: PoolEntry[] = [];
  const max = Math.max(0, ...perTheme.map((l) => l.length));
  for (let i = 0; i < max; i++) for (const l of perTheme) if (l[i]) pool.push(l[i]!);
  return pool;
}

export function pickForDay(pool: PoolEntry[], day: number): PoolEntry | null {
  if (!pool.length) return null;
  return pool[((day % pool.length) + pool.length) % pool.length]!;
}

// ---------------------------------------------------------------- fetching with a 24 h cache
const TTL_MS = 24 * 3600_000;
const bookCache = new Map<number, { at: number; book: LoadedBook }>();
const inflight = new Map<number, Promise<LoadedBook | null>>();

async function fetchBook(id: number, theme: Theme): Promise<LoadedBook | null> {
  const hit = bookCache.get(id);
  if (hit && Date.now() - hit.at < TTL_MS) return hit.book;
  const running = inflight.get(id);
  if (running) return running;
  const p = (async () => {
    try {
      const ctl = new AbortController();
      const timer = setTimeout(() => ctl.abort(), 20_000);
      const r = await fetch(`https://librivox.org/api/feed/audiobooks/?id=${id}&format=json&extended=1`, { signal: ctl.signal });
      clearTimeout(timer);
      if (!r.ok) throw new Error(`HTTP ${r.status}`);
      const j: any = await r.json();
      const book = parseBook(j?.books?.[0], theme);
      if (!book) throw new Error('no usable sections');
      bookCache.set(id, { at: Date.now(), book });
      return book;
    } catch {
      // A book that fails keeps its last good copy (stale is fine); otherwise it is skipped for now.
      return hit?.book ?? null;
    } finally {
      inflight.delete(id);
    }
  })();
  inflight.set(id, p);
  return p;
}

export async function loadPool(): Promise<PoolEntry[]> {
  const loaded = await Promise.all(BOOKS.map((b) => fetchBook(b.id, b.theme)));
  return buildPool(loaded.filter((b): b is LoadedBook => !!b));
}

/** Day number in India time, so "today" changes at midnight IST (same as growth.routes.ts). */
function epochDayIst(): number {
  return Math.floor((Date.now() + 5.5 * 3600_000) / 86_400_000);
}

audiobookRouter.get('/growth/story', async (_req, res) => {
  const day = epochDayIst();
  const pool = await loadPool();
  const e = pickForDay(pool, day);
  if (!e) {
    res.status(503).json({ error: 'Stories are unavailable right now. Try again shortly.' });
    return;
  }
  res.json({
    day,
    index: day % pool.length,
    poolSize: pool.length,
    bookId: e.bookId,
    title: e.bookTitle,
    author: e.author,
    theme: e.theme,
    themeLabel: THEME_LABEL[e.theme],
    sectionNumber: e.sectionNumber,
    sectionTitle: e.sectionTitle,
    minutes: Math.max(1, Math.round(e.seconds / 60)),
    audioUrl: e.audioUrl,
    reader: e.reader,
    pageUrl: e.pageUrl,
  });
});
