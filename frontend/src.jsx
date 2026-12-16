import React, { useEffect, useRef, useState } from 'react';
import { createRoot } from 'react-dom/client';
import './style.css';

const API = 'http://localhost:8080/api/ducks';
const PAGE_SIZE = 20;
const EMPTY_FORM = { color: 'Red', size: 'Medium', price: '1.00', quantity: 1 };

function App() {
  const [rows, setRows] = useState([]);
  const [page, setPage] = useState(0);
  const [pageInfo, setPageInfo] = useState({ totalPages: 0, totalElements: 0, first: true, last: true });
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [error, setError] = useState('');
  const pendingIdempotencyKey = useRef(null);
  const pendingRequestSignature = useRef(null);

  async function load(targetPage = page) {
    const response = await fetch(`${API}?page=${targetPage}&size=${PAGE_SIZE}`);
    if (!response.ok) throw new Error('Unable to load warehouse inventory');
    const result = await response.json();
    setRows(result.content);
    setPageInfo(result);
    setPage(targetPage);
  }

  useEffect(() => { load(0).catch((e) => setError(e.message)); }, []);
  function change(field, value) { setForm((current) => ({ ...current, [field]: value })); }
  function reset() { setEditing(null); setForm(EMPTY_FORM); pendingIdempotencyKey.current = null; pendingRequestSignature.current = null; }

  async function save(event) {
    event.preventDefault();
    setError('');
    const body = editing
      ? { price: Number(form.price), quantity: Number(form.quantity) }
      : { ...form, price: Number(form.price), quantity: Number(form.quantity) };
    const headers = { 'Content-Type': 'application/json' };
    if (!editing) {
      const requestSignature = JSON.stringify(body);
      if (pendingRequestSignature.current !== requestSignature) {
        pendingIdempotencyKey.current = crypto.randomUUID();
        pendingRequestSignature.current = requestSignature;
      }
      headers['Idempotency-Key'] = pendingIdempotencyKey.current;
    }
    try {
      const response = await fetch(editing ? `${API}/${editing}` : API, {
        method: editing ? 'PUT' : 'POST', headers, body: JSON.stringify(body)
      });
      if (!response.ok) {
        const problem = await response.json();
        throw new Error(problem.detail || problem.title || 'Request failed');
      }
      reset();
      await load(0);
    } catch (e) { setError(e.message); }
  }

  function edit(duck) {
    setEditing(duck.id);
    setForm({ color: duck.color, size: duck.size, price: duck.price, quantity: duck.quantity });
  }

  async function remove(id) {
    if (!confirm('Delete this duck? This is a logical delete.')) return;
    setError('');
    try {
      const response = await fetch(`${API}/${id}`, { method: 'DELETE' });
      if (!response.ok) throw new Error('Delete failed');
      await load(pageInfo.totalElements > 1 && rows.length === 1 && page > 0 ? page - 1 : page);
    } catch (e) { setError(e.message); }
  }

  return <main>
    <h1>Duck Warehouse</h1>
    {error && <p role="alert" className="error">{error}</p>}
    <form onSubmit={save}>
      <h2>{editing ? 'Edit duck' : 'Add duck'}</h2>
      <label>Color<select disabled={!!editing} value={form.color} onChange={(e) => change('color', e.target.value)}>
        {['Red', 'Green', 'Yellow', 'Black'].map((value) => <option key={value}>{value}</option>)}
      </select></label>
      <label>Size<select disabled={!!editing} value={form.size} onChange={(e) => change('size', e.target.value)}>
        {['XLarge', 'Large', 'Medium', 'Small', 'XSmall'].map((value) => <option key={value}>{value}</option>)}
      </select></label>
      <label>Price USD<input type="number" min="0.01" step="0.01" required value={form.price}
        onChange={(e) => change('price', e.target.value)} /></label>
      <label>Quantity<input type="number" min="1" step="1" required value={form.quantity}
        onChange={(e) => change('quantity', e.target.value)} /></label>
      <button>{editing ? 'Save' : 'Add duck'}</button>
      {editing && <button type="button" onClick={reset}>Cancel</button>}
    </form>
    <table><thead><tr>{['ID', 'Color', 'Size', 'Price', 'Quantity', 'Actions'].map((heading) => <th key={heading}>{heading}</th>)}</tr></thead>
      <tbody>{rows.map((duck) => <tr key={duck.id}>
        <td>{duck.id}</td><td>{duck.color}</td><td>{duck.size}</td>
        <td>${Number(duck.price).toFixed(2)}</td><td>{duck.quantity}</td>
        <td><button onClick={() => edit(duck)}>Edit</button><button onClick={() => remove(duck.id)}>Delete</button></td>
      </tr>)}</tbody>
    </table>
    <footer>
      <span>{pageInfo.totalElements} ducks</span>
      <button disabled={pageInfo.first} onClick={() => load(page - 1)}>Previous</button>
      <span>Page {page + 1} of {Math.max(pageInfo.totalPages, 1)}</span>
      <button disabled={pageInfo.last} onClick={() => load(page + 1)}>Next</button>
    </footer>
  </main>;
}

createRoot(document.getElementById('root')).render(<App />);
