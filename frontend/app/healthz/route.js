export const dynamic = 'force-dynamic';

// Liveness/readiness endpoint for the frontend container
export function GET() {
  return new Response('ok');
}
