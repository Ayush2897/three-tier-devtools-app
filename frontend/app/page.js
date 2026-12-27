'use client';
import { useCallback, useEffect, useState } from 'react';
import { api } from '../lib/api';
import TextTool from '../components/TextTool';
import SubnetTool from '../components/SubnetTool';
import HistoryTool from '../components/HistoryTool';
import { JwtTool, UuidTool, TimestampTool } from '../components/MiscTools';

const checkbox = (key, label) => (extra, setExtra) => (
  <label>
    <input type="checkbox" checked={!!extra[key]} onChange={(e) => setExtra({ ...extra, [key]: e.target.checked })} />
    {label}
  </label>
);

export default function Home() {
  const [tab, setTab] = useState('json');
  const [error, setError] = useState('');
  const [online, setOnline] = useState(null);

  // Wrapper used by every tool: clears and shows errors in one place
  const run = useCallback(async (fn) => {
    setError('');
    try { await fn(); } catch (e) { setError(e.message); }
  }, []);

  useEffect(() => {
    api('/api/health').then(() => setOnline(true)).catch(() => setOnline(false));
  }, []);

  const tabs = {
    json: ['JSON', () => (
      <TextTool key="json" title="JSON Formatter / Validator" path="/api/json" rows={10} run={run}
        placeholder='{"hello":"world"}'
        options={{
          initial: { indent: 2, sortKeys: false },
          render: (extra, setExtra) => (
            <>
              <label>Indent
                <select value={extra.indent} onChange={(e) => setExtra({ ...extra, indent: Number(e.target.value) })}>
                  <option>2</option><option>4</option><option>8</option>
                </select>
              </label>
              {checkbox('sortKeys', 'Sort keys')(extra, setExtra)}
            </>
          ),
        }}
        actions={[{ label: 'Format', body: { minify: false } }, { label: 'Minify', body: { minify: true }, secondary: true }]} />
    )],
    base64: ['Base64', () => (
      <TextTool key="b64" title="Base64 Encode / Decode" path="/api/base64" run={run} placeholder="Text or Base64"
        options={{ initial: { urlSafe: false }, render: checkbox('urlSafe', 'URL-safe') }}
        actions={[{ label: 'Encode', body: { mode: 'encode' } }, { label: 'Decode', body: { mode: 'decode' }, secondary: true }]} />
    )],
    subnet: ['IP Subnet', () => <SubnetTool run={run} />],
    url: ['URL', () => (
      <TextTool key="url" title="URL Encode / Decode" path="/api/url" rows={5} run={run}
        actions={[{ label: 'Encode', body: { mode: 'encode' } }, { label: 'Decode', body: { mode: 'decode' }, secondary: true }]} />
    )],
    hash: ['Hash', () => (
      <TextTool key="hash" title="Hash Generator" path="/api/hash" rows={4} run={run}
        options={{
          initial: { algorithm: 'sha256' },
          render: (extra, setExtra) => (
            <select value={extra.algorithm} onChange={(e) => setExtra({ ...extra, algorithm: e.target.value })}>
              <option>md5</option><option>sha1</option><option>sha256</option><option>sha512</option>
            </select>
          ),
        }}
        actions={[{ label: 'Generate', body: {} }]} />
    )],
    jwt: ['JWT', () => <JwtTool run={run} />],
    uuid: ['UUID', () => <UuidTool run={run} />],
    time: ['Timestamp', () => <TimestampTool run={run} />],
    history: ['History', () => <HistoryTool run={run} />],
  };

  return (
    <>
      <header>
        <h1>🛠 DevTools Toolbox</h1>
        <span className={`badge ${online === null ? '' : online ? 'ok' : 'bad'}`}>
          {online === null ? 'checking…' : online ? 'API online' : 'API offline'}
        </span>
      </header>
      <nav>
        {Object.entries(tabs).map(([id, [label]]) => (
          <button key={id} className={tab === id ? 'active' : ''} onClick={() => { setTab(id); setError(''); }}>
            {label}
          </button>
        ))}
      </nav>
      <main>
        {tabs[tab][1]()}
        <p className="error" role="alert">{error}</p>
      </main>
    </>
  );
}
