import { badge, formValues, h, toast } from '../lib/dom';
import { ApiError } from '../lib/api';
import { formatMoney } from '../lib/format';
import { api, session } from '../session';
import type { Part } from '../types';

export async function partsView(): Promise<HTMLElement> {
  const parts = await api.parts();
  const refresh = () => window.dispatchEvent(new Event('repairhub:refresh'));
  const admin = session.isAdmin;

  const restock = (part: Part) => {
    const amount = Number(prompt(`How many ${part.name} arrived?`, '5'));
    if (!amount || amount < 1) return;
    api.updatePart(part.id, { ...part, stockQuantity: part.stockQuantity + amount })
      .then(() => { toast('Stock updated'); refresh(); })
      .catch((e) => toast(e instanceof ApiError ? e.message : 'Failed', 'error'));
  };

  const table = h('div', { class: 'table-wrap' }, h('table', {},
    h('thead', {}, h('tr', {}, h('th', {}, 'SKU'), h('th', {}, 'Name'), h('th', { class: 'hide-sm' }, 'Category'),
      h('th', { class: 'num' }, 'Stock'), h('th', { class: 'num hide-sm' }, 'Min'), h('th', { class: 'num' }, 'Price'),
      admin ? h('th', {}, '') : null)),
    h('tbody', {}, parts.map((p) => h('tr', { class: p.lowStock ? 'low-stock' : '' },
      h('td', { class: 'mono' }, p.sku),
      h('td', {}, p.name, p.lowStock ? [' ', badge('low stock', 'warn')] : null),
      h('td', { class: 'hide-sm' }, p.category),
      h('td', { class: 'num' }, p.stockQuantity),
      h('td', { class: 'num hide-sm' }, p.minimumQuantity),
      h('td', { class: 'num' }, formatMoney(p.unitPrice)),
      admin ? h('td', {}, h('button', { class: 'btn btn-ghost small', onclick: () => restock(p) }, '+ Restock')) : null)))));

  let form: HTMLElement | null = null;
  if (admin) {
    const f = h('form', { class: 'form-grid' },
      h('label', {}, 'SKU', h('input', { name: 'sku', required: true })),
      h('label', {}, 'Name', h('input', { name: 'name', required: true })),
      h('label', {}, 'Category', h('input', { name: 'category', required: true })),
      h('label', {}, 'Unit price (PLN)', h('input', { name: 'unitPrice', type: 'number', min: 0, step: '0.01', required: true })),
      h('label', {}, 'Stock', h('input', { name: 'stockQuantity', type: 'number', min: 0, value: 0 })),
      h('label', {}, 'Minimum', h('input', { name: 'minimumQuantity', type: 'number', min: 0, value: 1 })),
      h('div', { class: 'span-2 actions' }, h('button', { class: 'btn btn-primary', type: 'submit' }, 'Add part')));
    f.addEventListener('submit', async (e) => {
      e.preventDefault();
      const v = formValues(f);
      try {
        await api.createPart({ ...v, unitPrice: Number(v.unitPrice), stockQuantity: Number(v.stockQuantity), minimumQuantity: Number(v.minimumQuantity) });
        toast('Part added');
        refresh();
      } catch (err) {
        toast(err instanceof ApiError ? err.message : 'Could not add the part', 'error');
      }
    });
    form = h('section', { class: 'card' }, h('h2', {}, 'New part'), f);
  }

  return h('div', {},
    h('div', { class: 'page-head' }, h('h1', {}, 'Parts stock'),
      h('span', { class: 'muted' }, `${parts.filter((p) => p.lowStock).length} below minimum`)),
    h('section', { class: 'card' }, table),
    form ?? h('p', { class: 'muted small' }, 'Only admins can add parts or change stock.'));
}
