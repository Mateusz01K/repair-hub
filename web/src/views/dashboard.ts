import { badge, emptyState, h } from '../lib/dom';
import { formatDate } from '../lib/format';
import { humanize, STATUS_ORDER, statusTone } from '../lib/status';
import { api } from '../session';

export async function dashboardView(): Promise<HTMLElement> {
  const data = await api.dashboard();
  const maxHours = Math.max(1, ...data.hoursThisMonth.map((t) => t.hours));

  const tiles = h('div', { class: 'tiles' },
    tile('Open orders', data.openOrders, ''),
    tile('Overdue', data.overdueOrders.length, data.overdueOrders.length ? 'danger' : ''),
    tile('Open issues', data.openIssues, data.openIssues ? 'warn' : ''),
    tile('Low-stock parts', data.lowStockParts.length, data.lowStockParts.length ? 'warn' : ''));

  const statuses = h('div', { class: 'status-strip' },
    STATUS_ORDER.map((status) => h('a', { class: 'status-cell', href: `#/orders?status=${status}` },
      h('strong', {}, data.ordersByStatus[status] ?? 0),
      badge(humanize(status), statusTone(status)))));

  const overdue = data.overdueOrders.length
    ? h('ul', { class: 'list' }, data.overdueOrders.map((o) => h('li', {},
      h('a', { href: `#/orders/${o.id}` }, h('strong', {}, o.number), ' ', o.title),
      h('span', { class: 'muted' }, `${o.customerName} · due ${formatDate(o.dueDate)}`))))
    : emptyState('Nothing overdue.');

  const lowStock = data.lowStockParts.length
    ? h('ul', { class: 'list' }, data.lowStockParts.map((p) => h('li', {},
      h('span', {}, h('strong', {}, p.sku), ' ', p.name),
      h('span', { class: 'muted' }, `${p.stockQuantity} in stock, min ${p.minimumQuantity}`))))
    : emptyState('Stock is fine.');

  const hours = h('div', { class: 'bars' }, data.hoursThisMonth.map((t) => h('div', { class: 'bar-row' },
    h('span', { class: 'bar-label' }, t.fullName, h('small', {}, humanize(t.specialization))),
    h('span', { class: 'bar-track' }, h('span', { class: 'bar-fill', style: `width:${(t.hours / maxHours) * 100}%` })),
    h('span', { class: 'bar-value' }, `${t.hours} h`))));

  return h('div', {},
    h('div', { class: 'page-head' }, h('h1', {}, 'Dashboard'),
      h('a', { class: 'btn btn-primary', href: '#/orders/new' }, '+ New order')),
    tiles,
    h('section', { class: 'card' }, h('h2', {}, 'Orders by status'), statuses),
    h('div', { class: 'grid-2' },
      h('section', { class: 'card' }, h('h2', {}, 'Overdue orders'), overdue),
      h('section', { class: 'card' }, h('h2', {}, 'Low stock'), lowStock)),
    h('section', { class: 'card' }, h('h2', {}, 'Logged hours this month'), hours));
}

function tile(label: string, value: number, tone: string): HTMLElement {
  return h('div', { class: `tile ${tone ? `tile-${tone}` : ''}` }, h('span', {}, label), h('strong', {}, value));
}
