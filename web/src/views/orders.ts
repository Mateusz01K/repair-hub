import { badge, emptyState, h } from '../lib/dom';
import { formatDate } from '../lib/format';
import { hashWithQuery, readHashQuery } from '../lib/hashQuery';
import { humanize, priorityTone, STATUS_ORDER, statusTone } from '../lib/status';
import { api } from '../session';

const KINDS = ['REPAIR', 'DIAGNOSTICS', 'CUSTOM_BUILD', 'SOFTWARE'];

export async function ordersView(): Promise<HTMLElement> {
  const query = readHashQuery();
  const filters = {
    status: query.get('status') ?? '',
    kind: query.get('kind') ?? '',
    technicianId: query.get('technicianId') ?? '',
    q: query.get('q') ?? '',
    page: Number(query.get('page') ?? 0),
  };
  const [page, technicians] = await Promise.all([
    api.orders({ ...filters, size: 15 }),
    api.technicians(),
  ]);

  const go = (changes: Partial<typeof filters>) => {
    location.hash = hashWithQuery('/orders', { ...filters, page: 0, ...changes });
  };

  const select = (name: keyof typeof filters, label: string, options: [string, string][]) =>
    h('label', {}, label, h('select', {
      name, onchange: (e: Event) => go({ [name]: (e.target as HTMLSelectElement).value }),
    }, h('option', { value: '' }, 'All'), options.map(([value, text]) =>
      h('option', { value, selected: value === String(filters[name]) }, text))));

  const search = h('form', { class: 'filters' },
    h('label', { class: 'grow' }, 'Search', h('input', { name: 'q', value: filters.q, placeholder: 'Number, title or customer' })),
    select('status', 'Status', STATUS_ORDER.map((s) => [s, humanize(s)])),
    select('kind', 'Kind', KINDS.map((k) => [k, humanize(k)])),
    select('technicianId', 'Technician', technicians.map((t) => [String(t.id), t.fullName])),
    h('button', { class: 'btn', type: 'submit' }, 'Search'));
  search.addEventListener('submit', (e) => {
    e.preventDefault();
    go({ q: (search.elements.namedItem('q') as HTMLInputElement).value.trim() });
  });

  const rows = page.content.map((o) => h('tr', { class: 'clickable', onclick: () => { location.hash = `#/orders/${o.id}`; } },
    h('td', {}, h('a', { href: `#/orders/${o.id}` }, o.number)),
    h('td', {}, h('div', {}, o.title), h('small', { class: 'muted' }, o.deviceLabel ?? humanize(o.kind))),
    h('td', { class: 'hide-sm' }, o.customerName),
    h('td', {}, badge(humanize(o.status), statusTone(o.status))),
    h('td', { class: 'hide-sm' }, badge(humanize(o.priority), priorityTone(o.priority))),
    h('td', { class: o.overdue ? 'overdue' : '' }, formatDate(o.dueDate), o.overdue ? ' ⚠' : '')));

  const table = page.content.length
    ? h('div', { class: 'table-wrap' }, h('table', {},
      h('thead', {}, h('tr', {}, ['Number', 'Order', 'Customer', 'Status', 'Priority', 'Due'].map((t, i) =>
        h('th', { class: i === 2 || i === 4 ? 'hide-sm' : '' }, t)))),
      h('tbody', {}, rows)))
    : emptyState('No orders match these filters.');

  const pager = page.totalPages > 1 ? h('div', { class: 'pager' },
    h('button', { class: 'btn', disabled: page.page === 0, onclick: () => go({ ...filters, page: page.page - 1 }) }, '← Previous'),
    h('span', {}, `Page ${page.page + 1} of ${page.totalPages} · ${page.totalElements} orders`),
    h('button', { class: 'btn', disabled: page.page + 1 >= page.totalPages, onclick: () => go({ ...filters, page: page.page + 1 }) }, 'Next →'))
    : h('p', { class: 'muted small' }, `${page.totalElements} orders`);

  return h('div', {},
    h('div', { class: 'page-head' }, h('h1', {}, 'Work orders'),
      h('a', { class: 'btn btn-primary', href: '#/orders/new' }, '+ New order')),
    h('section', { class: 'card' }, search, table, pager));
}
