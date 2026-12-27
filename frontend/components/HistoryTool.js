'use client';
import { useCallback, useEffect, useState } from 'react';
import { api } from '../lib/api';

const clip = (s) => (s.length > 80 ? s.slice(0, 80) + '…' : s);

export default function HistoryTool({ run }) {
  const [rows, setRows] = useState(null);
  const load = useCallback(() => run(async () => setRows(await api('/api/history'))), [run]);

  useEffect(() => { load(); }, [load]);

  return (
    <div className="card">
      <h2>Recent Activity <small>(stored in PostgreSQL)</small></h2>
      <div className="row">
        <button className="secondary" onClick={load}>Refresh</button>
        <button className="danger" onClick={() => run(async () => { await api('/api/history', 'DELETE'); setRows([]); })}>
          Clear
        </button>
      </div>
      {rows && rows.length === 0 && <p>No history yet.</p>}
      {rows && rows.length > 0 && (
        <table>
          <thead><tr><th>Time</th><th>Tool</th><th>Input</th><th>Output</th></tr></thead>
          <tbody>
            {rows.map((r) => (
              <tr key={r.id}>
                <td>{new Date(r.createdAt).toLocaleString()}</td>
                <td>{r.tool}</td>
                <td className="mono">{clip(r.input)}</td>
                <td className="mono">{clip(r.output)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  );
}
