'use client';
import { useState } from 'react';
import { api } from '../lib/api';

export function JwtTool({ run }) {
  const [token, setToken] = useState('');
  const [out, setOut] = useState('');
  return (
    <div className="card">
      <h2>JWT Decoder <small>(does not verify signatures)</small></h2>
      <textarea rows={5} value={token} placeholder="eyJhbGciOi..." onChange={(e) => setToken(e.target.value)} />
      <div className="row">
        <button onClick={() => run(async () => setOut(JSON.stringify(await api('/api/jwt', 'POST', { token }), null, 2)))}>
          Decode
        </button>
      </div>
      <textarea rows={12} value={out} readOnly />
    </div>
  );
}

export function UuidTool({ run }) {
  const [count, setCount] = useState(5);
  const [out, setOut] = useState('');
  return (
    <div className="card">
      <h2>UUID Generator</h2>
      <div className="row">
        <input type="number" min="1" max="50" value={count} onChange={(e) => setCount(Number(e.target.value))} />
        <button onClick={() => run(async () => setOut((await api('/api/uuid', 'POST', { count })).output))}>Generate</button>
      </div>
      <textarea rows={8} value={out} readOnly />
    </div>
  );
}

export function TimestampTool({ run }) {
  const [value, setValue] = useState('');
  const [out, setOut] = useState('');
  return (
    <div className="card">
      <h2>Timestamp Converter</h2>
      <div className="row">
        <input value={value} onChange={(e) => setValue(e.target.value)} placeholder="Unix seconds/ms or a date (blank = now)" />
        <button onClick={() => run(async () => setOut(JSON.stringify(await api('/api/timestamp', 'POST', { value }), null, 2)))}>
          Convert
        </button>
      </div>
      <textarea rows={6} value={out} readOnly />
    </div>
  );
}
