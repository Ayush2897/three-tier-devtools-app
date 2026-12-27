import { describe, expect, it, vi } from 'vitest';
import { api } from '../lib/api';

const reply = (body, status = 200) => ({ ok: status < 400, status, json: async () => body });

describe('api()', () => {
  it('sends a JSON POST and returns the parsed body', async () => {
    const fetchMock = vi.fn().mockResolvedValue(reply({ output: 'aGk=' }));
    vi.stubGlobal('fetch', fetchMock);

    const data = await api('/api/base64', 'POST', { input: 'hi' });

    expect(data).toEqual({ output: 'aGk=' });
    expect(fetchMock).toHaveBeenCalledWith('/api/base64', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ input: 'hi' }),
    });
  });

  it('sends no body or headers for a plain GET', async () => {
    const fetchMock = vi.fn().mockResolvedValue(reply({ status: 'ok' }));
    vi.stubGlobal('fetch', fetchMock);

    await api('/api/health');

    expect(fetchMock).toHaveBeenCalledWith('/api/health', { method: 'GET', headers: undefined, body: undefined });
  });

  it('returns null for 204 No Content', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: true, status: 204 }));
    expect(await api('/api/history', 'DELETE')).toBeNull();
  });

  it('throws the backend error message', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(reply({ error: 'Invalid JSON: boom' }, 400)));
    await expect(api('/api/json', 'POST', { input: '{' })).rejects.toThrow('Invalid JSON: boom');
  });

  it('falls back to a generic message when the error body is not JSON', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({
      ok: false,
      status: 502,
      json: async () => { throw new Error('not json'); },
    }));
    await expect(api('/api/json', 'POST', { input: '{' })).rejects.toThrow('Request failed (502)');
  });
});
