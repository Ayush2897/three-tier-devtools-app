import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import Home from '../app/page';

const reply = (body, status = 200) => ({ ok: status < 400, status, json: async () => body });

// Routes mocked fetch calls by URL so tests stay readable
function mockApi(handlers) {
  const fetchMock = vi.fn(async (url, init = {}) => {
    const handler = handlers[`${init.method || 'GET'} ${url}`];
    if (!handler) throw new Error(`Unexpected request: ${init.method || 'GET'} ${url}`);
    return handler(init);
  });
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

describe('Home page', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  it('shows "API online" when the health check succeeds', async () => {
    mockApi({ 'GET /api/health': () => reply({ status: 'ok' }) });
    render(<Home />);
    expect(await screen.findByText('API online')).toBeInTheDocument();
  });

  it('shows "API offline" when the health check fails', async () => {
    mockApi({ 'GET /api/health': () => { throw new Error('network'); } });
    render(<Home />);
    expect(await screen.findByText('API offline')).toBeInTheDocument();
  });

  it('lists every tool tab and starts on the JSON formatter', async () => {
    mockApi({ 'GET /api/health': () => reply({ status: 'ok' }) });
    render(<Home />);
    await screen.findByText('API online');

    for (const name of ['JSON', 'Base64', 'IP Subnet', 'URL', 'Hash', 'JWT', 'UUID', 'Timestamp', 'History']) {
      expect(screen.getByRole('button', { name })).toBeInTheDocument();
    }
    expect(screen.getByRole('heading', { name: 'JSON Formatter / Validator' })).toBeInTheDocument();
  });

  it('formats JSON with the selected options', async () => {
    const fetchMock = mockApi({
      'GET /api/health': () => reply({ status: 'ok' }),
      'POST /api/json': () => reply({ output: '{\n  "a": 1\n}' }),
    });
    render(<Home />);
    await screen.findByText('API online');

    fireEvent.change(screen.getByPlaceholderText('{"hello":"world"}'), { target: { value: '{"a":1}' } });
    fireEvent.click(screen.getByRole('checkbox', { name: 'Sort keys' }));
    fireEvent.click(screen.getByRole('button', { name: 'Format' }));

    await waitFor(() => expect(screen.getAllByRole('textbox')[1]).toHaveValue('{\n  "a": 1\n}'));
    const call = fetchMock.mock.calls.find(([url]) => url === '/api/json');
    expect(JSON.parse(call[1].body)).toEqual({ input: '{"a":1}', indent: 2, sortKeys: true, minify: false });
  });

  it('switches to Base64 and encodes text', async () => {
    const fetchMock = mockApi({
      'GET /api/health': () => reply({ status: 'ok' }),
      'POST /api/base64': () => reply({ output: 'aGk=' }),
    });
    render(<Home />);
    await screen.findByText('API online');

    fireEvent.click(screen.getByRole('button', { name: 'Base64' }));
    expect(screen.getByRole('heading', { name: 'Base64 Encode / Decode' })).toBeInTheDocument();

    fireEvent.change(screen.getByPlaceholderText('Text or Base64'), { target: { value: 'hi' } });
    fireEvent.click(screen.getByRole('button', { name: 'Encode' }));

    await waitFor(() => expect(screen.getAllByRole('textbox')[1]).toHaveValue('aGk='));
    const call = fetchMock.mock.calls.find(([url]) => url === '/api/base64');
    expect(JSON.parse(call[1].body)).toEqual({ input: 'hi', urlSafe: false, mode: 'encode' });
  });

  it('shows the backend error message and clears it when changing tab', async () => {
    mockApi({
      'GET /api/health': () => reply({ status: 'ok' }),
      'POST /api/json': () => reply({ error: 'Invalid JSON: Unexpected character' }, 400),
    });
    render(<Home />);
    await screen.findByText('API online');

    fireEvent.change(screen.getByPlaceholderText('{"hello":"world"}'), { target: { value: '{bad' } });
    fireEvent.click(screen.getByRole('button', { name: 'Format' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid JSON: Unexpected character');

    fireEvent.click(screen.getByRole('button', { name: 'URL' }));
    expect(screen.getByRole('alert')).toBeEmptyDOMElement();
  });
});
