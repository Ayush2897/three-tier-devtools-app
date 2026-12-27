'use client';
import { useState } from 'react';
import { api } from '../lib/api';

const rowsOf = (r) => [
  ['Network', r.network], ['Broadcast', r.broadcast], ['Netmask', r.netmask], ['Wildcard', r.wildcard],
  ['Binary mask', r.binaryMask], ['First host', r.firstHost], ['Last host', r.lastHost],
  ['Total addresses', r.totalAddresses.toLocaleString()], ['Usable hosts', r.usableHosts.toLocaleString()],
  ['Class', r.ipClass], ['Private (RFC 1918)', r.privateAddress ? 'Yes' : 'No'],
];

export default function SubnetTool({ run }) {
  const [cidr, setCidr] = useState('192.168.1.10/24');
  const [newPrefix, setNewPrefix] = useState('');
  const [result, setResult] = useState(null);

  const calculate = () => run(async () => {
    const body = { cidr };
    if (newPrefix) body.newPrefix = Number(newPrefix);
    setResult(await api('/api/subnet', 'POST', body));
  });

  return (
    <div className="card">
      <h2>IPv4 Subnet Calculator</h2>
      <div className="row">
        <input value={cidr} onChange={(e) => setCidr(e.target.value)} placeholder="192.168.1.10/24" />
        <input type="number" min="1" max="32" value={newPrefix} onChange={(e) => setNewPrefix(e.target.value)}
          placeholder="Split into /n (optional)" />
        <button onClick={calculate}>Calculate</button>
      </div>
      {result && (
        <>
          <table>
            <tbody>
              {rowsOf(result).map(([k, v]) => (
                <tr key={k}><th>{k}</th><td className="mono">{v}</td></tr>
              ))}
            </tbody>
          </table>
          {result.subnets && (
            <>
              <h3>Subnets</h3>
              <table>
                <thead><tr><th>CIDR</th><th>First host</th><th>Last host</th><th>Broadcast</th><th>Hosts</th></tr></thead>
                <tbody>
                  {result.subnets.map((s) => (
                    <tr key={s.cidr} className="mono">
                      <td>{s.cidr}</td><td>{s.firstHost}</td><td>{s.lastHost}</td><td>{s.broadcast}</td><td>{s.usableHosts}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </>
          )}
        </>
      )}
    </div>
  );
}
