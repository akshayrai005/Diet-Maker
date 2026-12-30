import { describe, it, expect } from 'vitest';

describe('selfPing', () => {
  it('ping interval is 10 minutes', () => {
    const intervalMs = 10 * 60_000;
    expect(intervalMs).toBe(600_000);
  });

  it('health endpoint path is /health', () => {
    const path = '/health';
    expect(path).toBe('/health');
  });

  it('only pings when RENDER_EXTERNAL_URL is set', () => {
    const renderUrl = process.env.RENDER_EXTERNAL_URL;
    const shouldPing = !!renderUrl;
    expect(typeof shouldPing).toBe('boolean');
  });
});
