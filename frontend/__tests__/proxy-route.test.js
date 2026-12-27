// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { DELETE, GET, POST } from '../app/api/[...path]/route';

const json = (body, status = 200) =>
  new Response(JSON.stringify(body), { status, headers: { 'content-type': 'application/json' } });

describe('/api proxy route', () => {
  beforeEach(() => {
    process.env.BACKEND_URL = 'http://backend:5000';
  });

  it('forwards GET requests with the query string to BACKEND_URL (read at runtime)', async () => {
    const fetchMock = vi.fn().mockResolvedValue(json({ status: 'ok' }));
    vi.stubGlobal('fetch', fetchMock);

    const res = await GET(new Request('http://localhost:3000/api/health?x=1'), {
      params: Promise.resolve({ path: ['health'] }), // Next 15+/16 style
    });

    expect(fetchMock.mock.calls[0][0]).toBe('http://backend:5000/api/health?x=1');
    expect(res.status).toBe(200);
    expect(await res.json()).toEqual({ status: 'ok' });
  });

  it('forwards POST body and content type, and also accepts plain-object params (Next 14 style)', async () => {
    const fetchMock = vi.fn().mockResolvedValue(json({ output: 'aGk=' }));
    vi.stubGlobal('fetch', fetchMock);

    const res = await POST(
      new Request('http://localhost:3000/api/base64', {
        method: 'POST',
        headers: { 'content-type': 'application/json' },
        body: '{"input":"hi"}',
      }),
      { params: { path: ['base64'] } },
    );

    const [url, init] = fetchMock.mock.calls[0];
    expect(url).toBe('http://backend:5000/api/base64');
    expect(init.method).toBe('POST');
    expect(init.body).toBe('{"input":"hi"}');
    expect(init.headers['content-type']).toBe('application/json');
    expect(await res.json()).toEqual({ output: 'aGk=' });
  });

  it('passes backend error statuses through unchanged', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(json({ error: 'bad' }, 400)));

    const res = await POST(
      new Request('http://localhost:3000/api/json', { method: 'POST', body: '{}' }),
      { params: Promise.resolve({ path: ['json'] }) },
    );

    expect(res.status).toBe(400);
    expect(await res.json()).toEqual({ error: 'bad' });
  });

  it('returns an empty body for 204 responses', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(null, { status: 204 })));

    const res = await DELETE(
      new Request('http://localhost:3000/api/history', { method: 'DELETE' }),
      { params: Promise.resolve({ path: ['history'] }) },
    );

    expect(res.status).toBe(204);
    expect(await res.text()).toBe('');
  });

  it('answers 502 when the backend is unreachable', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new Error('ECONNREFUSED')));

    const res = await GET(new Request('http://localhost:3000/api/health'), {
      params: Promise.resolve({ path: ['health'] }),
    });

    expect(res.status).toBe(502);
    expect(await res.json()).toEqual({ error: 'Backend is unreachable' });
  });
});
