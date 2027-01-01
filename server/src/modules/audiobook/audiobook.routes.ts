import { Router } from 'express';
import { requireAuth } from '../../middleware/auth';

export const audiobookRouter = Router();
audiobookRouter.use(requireAuth as any);

export type Theme = 'business' | 'struggle' | 'success' | 'persistence' | 'wisdom';

export const THEME_LABEL: Record<Theme, string> = {
  business: 'Business',
  struggle: 'Struggle',
  success: 'Success',
  persistence: 'Courage and persistence',
  wisdom: 'Indian wisdom',
};

/**
 * LibriVox recordings (public domain, read by human volunteers). Only collections where EACH recording is one
 * complete, standalone story (one person's life, one tale) are used, so a day's listen has a start and an end.
 * Changing this list changes the stories without a new app release.
 */
export const BOOKS: { id: number; theme: Theme }[] = [
  // business: one person's working life per recording
  { id: 5397, theme: 'business' }, // Captains of Industry
  { id: 16458, theme: 'business' }, // How They Succeeded
  // struggle: poor, blind, lame or enslaved people who rose
  { id: 19711, theme: 'struggle' }, // Stories of Grit
  { id: 6442, theme: 'struggle' }, // Lives of Poor Boys Who Became Famous
  { id: 6483, theme: 'struggle' }, // Will and the Way Stories
  // success: how things were made
  { id: 9981, theme: 'success' }, // Great Inventors and Their Inventions
  // courage and persistence
  { id: 2680, theme: 'persistence' }, // Hero Tales from American History
  // Indian wisdom: short fables and tales with a moral
  { id: 18645, theme: 'wisdom' }, // Panchatantra
  { id: 7784, theme: 'wisdom' }, // Jataka Tales
];

/** Forewords, prefaces and notes are not stories. */
const NOT_A_STORY = /^\s*(\d+\s*[-.:]?\s*)?(preface|introduction|introductory note|publisher|translator|foreword|note\b)/i;

/** A question to carry while listening. Phrased as a question so it never claims something the recording does not say. */
export const HOOKS: Record<Theme, string> = {
  business: 'While you listen, ask: what did this person notice or do that others skipped?',
  struggle: 'While you listen, ask: where does this person almost give up, and what keeps them going?',
  success: 'While you listen, ask: how many failed tries came before this worked?',
  persistence: 'While you listen, ask: what did this person choose to do when it would have been easier to stop?',
  wisdom: 'While you listen, ask: what is the lesson here, and where have I seen it at work in my own life?',
};

/**
 * Life stories read in order, one chapter a day, after the standalone stories run out. A chapter of these is not a
 * story on its own, so they are only served as an unbroken run (chapter 1, then 2, then 3) and never mixed in.
 */
export const SERIALS: { id: number; theme: Theme; short: string }[] = [
  { id: 13738, theme: 'struggle', short: 'Frederick Douglass, My Bondage and My Freedom' },
  { id: 884, theme: 'struggle', short: 'Helen Keller, The Story of My Life' },
  { id: 2632, theme: 'struggle', short: 'Booker T. Washington, Up from Slavery' },
  { id: 16933, theme: 'persistence', short: 'The Story of Edison' },
  { id: 15579, theme: 'business', short: 'Benjamin Franklin' },
  { id: 17118, theme: 'persistence', short: 'Daniel Boone, Backwoodsman' },
];

export const SERIAL_HOOK = 'A life story told a chapter a day, so listen to it in order. Ask: what does the author face in this part, and how do they respond?';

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
  /** Set only for serial memoirs: which part of how many. */
  part?: number;
  of?: number;
  series?: string;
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
export function parseBook(raw: any, theme: Theme, maxSeconds: number = MAX_SECONDS): LoadedBook | null {
  if (!raw || String(raw.language ?? 'English').toLowerCase() !== 'english') return null;
  const a = Array.isArray(raw.authors) ? raw.authors[0] : null;
  const author = a ? `${a.first_name ?? ''} ${a.last_name ?? ''}`.trim() : '';
  const sections: LoadedBook['sections'] = [];
  for (const s of Array.isArray(raw.sections) ? raw.sections : []) {
    const seconds = parseInt(String(s.playtime ?? '0'), 10) || 0;
    if (seconds < MIN_SECONDS || seconds > maxSeconds) continue;
    if (NOT_A_STORY.test(String(s.title ?? ''))) continue;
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
  const themes: Theme[] = ['business', 'struggle', 'success', 'persistence', 'wisdom'];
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

async function fetchBook(id: number, theme: Theme, maxSeconds: number = MAX_SECONDS): Promise<LoadedBook | null> {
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
      const book = parseBook(j?.books?.[0], theme, maxSeconds);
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

/** All serial chapters in reading order (book after book, chapter after chapter). Empty if none could be loaded. */
export async function loadSerial(): Promise<PoolEntry[]> {
  const out: PoolEntry[] = [];
  for (const sb of SERIALS) {
    const b = await fetchBook(sb.id, sb.theme, 4 * 3600);
    if (!b || !b.sections.length) continue;
    const n = b.sections.length;
    b.sections.forEach((sec, i) => {
      const descriptive = !/^\s*chapter\b/i.test(sec.sectionTitle) && !/^\s*part\b/i.test(sec.sectionTitle);
      out.push({
        bookId: b.id, theme: b.theme, bookTitle: b.title, author: b.author, pageUrl: b.pageUrl, ...sec,
        sectionTitle: `${sb.short} · Part ${i + 1} of ${n}` + (descriptive ? ` · ${sec.sectionTitle}` : ''),
        part: i + 1, of: n, series: sb.short,
      });
    });
  }
  return out;
}

/** Standalone stories first, then the serial run, then round again. */
export function pickDay(pool: PoolEntry[], serial: PoolEntry[], day: number): { entry: PoolEntry; total: number; index: number } | null {
  const total = pool.length + serial.length;
  if (!total) return null;
  const p = ((day % total) + total) % total;
  return { entry: p < pool.length ? pool[p]! : serial[p - pool.length]!, total, index: p };
}

/** Day number in India time, so "today" changes at midnight IST (same as growth.routes.ts). */
function epochDayIst(): number {
  return Math.floor((Date.now() + 5.5 * 3600_000) / 86_400_000);
}

audiobookRouter.get('/growth/story', async (_req, res) => {
  const day = epochDayIst();
  const [pool, serial] = await Promise.all([loadPool(), loadSerial()]);
  const pick = pickDay(pool, serial, day);
  if (!pick) {
    res.status(503).json({ error: 'Stories are unavailable right now. Try again shortly.' });
    return;
  }
  const e = pick.entry;
  res.json({
    day,
    index: pick.index,
    poolSize: pick.total,
    bookId: e.bookId,
    title: e.bookTitle,
    author: e.author,
    theme: e.theme,
    themeLabel: e.part ? 'A life, a chapter a day' : THEME_LABEL[e.theme],
    hook: e.part ? SERIAL_HOOK : HOOKS[e.theme],
    sectionNumber: e.sectionNumber,
    sectionTitle: e.sectionTitle,
    minutes: Math.max(1, Math.round(e.seconds / 60)),
    audioUrl: e.audioUrl,
    reader: e.reader,
    pageUrl: e.pageUrl,
    part: e.part ?? null,
    of: e.of ?? null,
  });
});
