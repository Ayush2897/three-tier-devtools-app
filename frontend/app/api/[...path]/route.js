// Proxies /api/* to the Spring Boot backend.
// BACKEND_URL is read at *runtime*, so the same image works in any environment.
export const dynamic = 'force-dynamic';

async function proxy(request, context) {
  const backend = process.env.BACKEND_URL || 'http://localhost:5000';
  const { search } = new URL(request.url);
  const { path } = await context.params; // a Promise in Next 15+, plain object in 14
  const target = `${backend}/api/${path.join('/')}${search}`;
  const hasBody = !['GET', 'HEAD'].includes(request.method);

  try {
    const res = await fetch(target, {
      method: request.method,
      headers: { 'content-type': request.headers.get('content-type') || 'application/json' },
      body: hasBody ? await request.text() : undefined,
      cache: 'no-store',
    });
    return new Response(res.status === 204 ? null : await res.text(), {
      status: res.status,
      headers: { 'content-type': res.headers.get('content-type') || 'application/json' },
    });
  } catch {
    return Response.json({ error: 'Backend is unreachable' }, { status: 502 });
  }
}

export { proxy as GET, proxy as POST, proxy as DELETE };
