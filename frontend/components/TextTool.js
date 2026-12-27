'use client';
import { useState } from 'react';
import { api } from '../lib/api';

// Generic "input box -> output box" tool used by JSON, Base64, URL and Hash.
export default function TextTool({ title, path, placeholder, rows = 6, run, options, actions }) {
  const [input, setInput] = useState('');
  const [output, setOutput] = useState('');
  const [extra, setExtra] = useState(options?.initial || {});

  const call = (body) => run(async () => {
    const data = await api(path, 'POST', { input, ...body, ...extra });
    setOutput(data.output);
  });

  return (
    <div className="card">
      <h2>{title}</h2>
      <textarea rows={rows} value={input} placeholder={placeholder} onChange={(e) => setInput(e.target.value)} />
      <div className="row">
        {options?.render?.(extra, setExtra)}
        {actions.map((a) => (
          <button key={a.label} className={a.secondary ? 'secondary' : ''} onClick={() => call(a.body)}>
            {a.label}
          </button>
        ))}
      </div>
      <textarea rows={rows} value={output} readOnly />
    </div>
  );
}
