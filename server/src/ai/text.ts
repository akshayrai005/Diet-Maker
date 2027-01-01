import { env } from '../lib/env';

const GROQ_URL = 'https://api.groq.com/openai/v1/chat/completions';
const MODEL = 'openai/gpt-oss-120b';

/**
 * One-shot text generation on the provider the server is already configured with (Groq today).
 * Returns null on any problem (no key, timeout, bad status, empty body) so the caller can fall back. Never throws.
 */
export async function aiText(system: string, user: string, opts: { timeoutMs?: number; temperature?: number; maxTokens?: number } = {}): Promise<string | null> {
  if (env.AI_PROVIDER !== 'groq' || !env.GROQ_API_KEY) return null;
  const timeoutMs = opts.timeoutMs ?? 8_000;

  const call = async (extra: Record<string, unknown>): Promise<string | null> => {
    const ctl = new AbortController();
    const timer = setTimeout(() => ctl.abort(), timeoutMs);
    try {
      const res = await fetch(GROQ_URL, {
        method: 'POST',
        headers: { Authorization: `Bearer ${env.GROQ_API_KEY}`, 'Content-Type': 'application/json' },
        body: JSON.stringify({
          model: MODEL,
          messages: [{ role: 'system', content: system }, { role: 'user', content: user }],
          temperature: opts.temperature ?? 0.8,
          max_tokens: opts.maxTokens ?? 700,
          ...extra,
        }),
        signal: ctl.signal,
      });
      if (!res.ok) return null;
      const json = (await res.json()) as { choices?: { message?: { content?: string } }[] };
      const text = json.choices?.[0]?.message?.content;
      return typeof text === 'string' && text.trim() ? text.trim() : null;
    } catch {
      return null;
    } finally {
      clearTimeout(timer);
    }
  };

  // This model reasons before it answers; "low" keeps that short. If the provider rejects the setting, retry without it.
  return (await call({ reasoning_effort: 'low' })) ?? (await call({}));
}
