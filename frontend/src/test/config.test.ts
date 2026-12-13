import { describe, expect, it, vi } from 'vitest';

describe('configuration', () => {
  it('falls back when a variable is unset or empty', async () => {
    const { setting } = await import('../shared/config');

    expect([setting(undefined, 'x'), setting('', 'x'), setting('y', 'x')]).toEqual(['x', 'x', 'y']);
  });

  it('takes every value from the environment', async () => {
    vi.resetModules();
    vi.stubEnv('VITE_API_URL', '/v2');
    vi.stubEnv('VITE_LOCALE', 'en-US');
    vi.stubEnv('VITE_CURRENCY', 'COP');
    vi.stubEnv('VITE_MAX_ITEM_QUANTITY', '5');
    vi.stubEnv('VITE_MAX_RESTOCK_QUANTITY', '9');

    const config = await import('../shared/config');

    expect(config.API_URL).toMatch(/\/v2$/);
    expect([config.LOCALE, config.CURRENCY, config.MAX_QUANTITY, config.MAX_RESTOCK]).toEqual([
      'en-US',
      'COP',
      5,
      9,
    ]);
    vi.unstubAllEnvs();
  });
});
