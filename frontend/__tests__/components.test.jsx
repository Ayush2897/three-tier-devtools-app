import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import SubnetTool from '../components/SubnetTool';
import HistoryTool from '../components/HistoryTool';
import { JwtTool, UuidTool } from '../components/MiscTools';

const reply = (body, status = 200) => ({ ok: status < 400, status, json: async () => body });
// Defined once so the same function identity is passed on every render
const run = (fn) => fn();

const subnetResult = {
  cidr: '10.0.0.0/24', network: '10.0.0.0', broadcast: '10.0.0.255', netmask: '255.255.255.0',
  wildcard: '0.0.0.255', binaryMask: '11111111.11111111.11111111.00000000', firstHost: '10.0.0.1',
  lastHost: '10.0.0.254', totalAddresses: 256, usableHosts: 254, ipClass: 'A', privateAddress: true,
  subnets: [
    { cidr: '10.0.0.0/25', firstHost: '10.0.0.1', lastHost: '10.0.0.126', broadcast: '10.0.0.127', usableHosts: 126 },
    { cidr: '10.0.0.128/25', firstHost: '10.0.0.129', lastHost: '10.0.0.254', broadcast: '10.0.0.255', usableHosts: 126 },
  ],
};

describe('SubnetTool', () => {
  it('sends the CIDR and optional split prefix as a number, then shows the results', async () => {
    const fetchMock = vi.fn().mockResolvedValue(reply(subnetResult));
    vi.stubGlobal('fetch', fetchMock);
    render(<SubnetTool run={run} />);

    fireEvent.change(screen.getByPlaceholderText('192.168.1.10/24'), { target: { value: '10.0.0.0/24' } });
    fireEvent.change(screen.getByPlaceholderText('Split into /n (optional)'), { target: { value: '25' } });
    fireEvent.click(screen.getByRole('button', { name: 'Calculate' }));

    expect(await screen.findByText('255.255.255.0')).toBeInTheDocument();
    expect(JSON.parse(fetchMock.mock.calls[0][1].body)).toEqual({ cidr: '10.0.0.0/24', newPrefix: 25 });
    expect(screen.getByText('Yes')).toBeInTheDocument(); // private address
    expect(screen.getByText('10.0.0.0/25')).toBeInTheDocument();
    expect(screen.getByText('10.0.0.128/25')).toBeInTheDocument();
  });

  it('omits newPrefix when the split field is empty', async () => {
    const fetchMock = vi.fn().mockResolvedValue(reply({ ...subnetResult, subnets: undefined }));
    vi.stubGlobal('fetch', fetchMock);
    render(<SubnetTool run={run} />);

    fireEvent.click(screen.getByRole('button', { name: 'Calculate' }));

    await screen.findByText('255.255.255.0');
    expect(JSON.parse(fetchMock.mock.calls[0][1].body)).toEqual({ cidr: '192.168.1.10/24' });
    expect(screen.queryByText('Subnets')).not.toBeInTheDocument();
  });
});

describe('HistoryTool', () => {
  const rows = [
    { id: 2, tool: 'json', input: '{"a":1}', output: '{ }', createdAt: '2026-12-27T10:00:00Z' },
    { id: 1, tool: 'base64', input: 'hi', output: 'aGk=', createdAt: '2026-12-27T09:00:00Z' },
  ];

  it('loads and lists history on mount', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(reply(rows)));
    render(<HistoryTool run={run} />);

    expect(await screen.findByText('aGk=')).toBeInTheDocument();
    expect(screen.getByText('base64')).toBeInTheDocument();
  });

  it('shows an empty state and clears history with DELETE', async () => {
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(reply(rows))
      .mockResolvedValueOnce({ ok: true, status: 204 });
    vi.stubGlobal('fetch', fetchMock);
    render(<HistoryTool run={run} />);
    await screen.findByText('aGk=');

    fireEvent.click(screen.getByRole('button', { name: 'Clear' }));

    expect(await screen.findByText('No history yet.')).toBeInTheDocument();
    expect(fetchMock.mock.calls[1][0]).toBe('/api/history');
    expect(fetchMock.mock.calls[1][1].method).toBe('DELETE');
  });
});

describe('MiscTools', () => {
  it('UuidTool requests the chosen count and shows the generated ids', async () => {
    const fetchMock = vi.fn().mockResolvedValue(reply({ output: 'id-1\nid-2' }));
    vi.stubGlobal('fetch', fetchMock);
    render(<UuidTool run={run} />);

    fireEvent.change(screen.getByRole('spinbutton'), { target: { value: '2' } });
    fireEvent.click(screen.getByRole('button', { name: 'Generate' }));

    await waitFor(() => expect(screen.getByRole('textbox')).toHaveValue('id-1\nid-2'));
    expect(JSON.parse(fetchMock.mock.calls[0][1].body)).toEqual({ count: 2 });
  });

  it('JwtTool pretty-prints the decoded token', async () => {
    const fetchMock = vi.fn().mockResolvedValue(reply({ header: { alg: 'HS256' }, payload: { sub: '1' } }));
    vi.stubGlobal('fetch', fetchMock);
    render(<JwtTool run={run} />);

    fireEvent.change(screen.getAllByRole('textbox')[0], { target: { value: 'a.b.c' } });
    fireEvent.click(screen.getByRole('button', { name: 'Decode' }));

    await waitFor(() => expect(screen.getAllByRole('textbox')[1].value).toContain('"alg": "HS256"'));
    expect(JSON.parse(fetchMock.mock.calls[0][1].body)).toEqual({ token: 'a.b.c' });
  });
});
