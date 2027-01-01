/**
 * Bhagavad Gita verse of the day, read from the open readgita.com dataset (github.com/anki38/gita-verses-dataset).
 * Pinned to one commit so an upstream change cannot break the app. All 700 verses are walked in order, so none
 * repeats for 700 days. Licence: the Sanskrit and Annie Besant's 1922 translation are public domain; the plain-English
 * meanings are CC BY 4.0 and need the credit below.
 */
const COMMIT = '4f5ad595f1fd88279f0d393b8cb631432e567722';
const URL = `https://raw.githubusercontent.com/anki38/gita-verses-dataset/${COMMIT}/data/verses.json`;

export const GITA_CREDIT =
  'Bhagavad Gita verse data from readgita.com (https://readgita.com). Plain-English meanings: CC BY 4.0. Sanskrit and the 1922 Annie Besant translation: public domain.';

export interface Verse {
  chapter: number;
  verse: number;
  speaker: string;
  sanskrit: string;
  translation: string;
  meaning: string;
  summary: string;
  url: string;
}

let cache: Verse[] | null = null;
let inflight: Promise<Verse[] | null> | null = null;

async function load(): Promise<Verse[] | null> {
  try {
    const ctl = new AbortController();
    const timer = setTimeout(() => ctl.abort(), 20_000);
    const res = await fetch(URL, { signal: ctl.signal });
    clearTimeout(timer);
    if (!res.ok) return null;
    const raw = (await res.json()) as any[];
    if (!Array.isArray(raw) || raw.length < 600) return null;
    const verses: Verse[] = [];
    for (const r of raw) {
      const sanskrit = Array.isArray(r?.sanskrit) ? r.sanskrit.join('\n') : '';
      if (typeof r?.chapter !== 'number' || typeof r?.verse !== 'number' || !sanskrit) continue;
      verses.push({
        chapter: r.chapter,
        verse: r.verse,
        speaker: String(r.speaker ?? ''),
        sanskrit,
        translation: String(r.translation_besant_1922 ?? ''),
        meaning: String(r.meaning_english ?? ''),
        summary: String(r.summary_english ?? ''),
        url: String(r.url ?? ''),
      });
    }
    verses.sort((a, b) => a.chapter - b.chapter || a.verse - b.verse);
    return verses.length >= 600 ? verses : null;
  } catch {
    return null;
  }
}

/** The verse for an epoch day, or null when the dataset cannot be reached (the caller then says so). */
export async function verseForDay(day: number): Promise<{ verse: Verse; index: number; total: number } | null> {
  if (!cache) {
    inflight ??= load().finally(() => { inflight = null; });
    cache = await inflight;
  }
  if (!cache) return null;
  const index = ((day % cache.length) + cache.length) % cache.length;
  const verse = cache[index];
  return verse ? { verse, index, total: cache.length } : null;
}
