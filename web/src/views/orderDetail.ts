import { badge, emptyState, formValues, h, toast } from '../lib/dom';
import { ApiError } from '../lib/api';
import { formatDate, formatDateTime, formatMinutes, formatMoney } from '../lib/format';
import { renderMarkdown } from '../lib/markdown';
import { humanize, priorityTone, resultTone, sortTransitions, statusTone, transitionLabel } from '../lib/status';
import { api } from '../session';
import type { OrderDetail, WorkOrderStatus } from '../types';

type Tab = 'work-log' | 'team' | 'issues' | 'parts' | 'diagnostics' | 'history';
const TABS: [Tab, string][] = [
  ['work-log', 'Work log'], ['team', 'Team'], ['issues', 'Issues'],
  ['parts', 'Parts'], ['diagnostics', 'Diagnostics'], ['history', 'History'],
];
let currentTab: Tab = 'work-log';

const refresh = () => window.dispatchEvent(new Event('repairhub:refresh'));

async function run(action: () => Promise<unknown>, success: string): Promise<boolean> {
  try {
    await action();
    toast(success);
    refresh();
    return true;
  } catch (e) {
    toast(e instanceof ApiError ? e.message : 'Request failed', 'error');
    return false;
  }
}

export async function orderDetailView([idText]: string[]): Promise<HTMLElement> {
  const id = Number(idText);
  const order = await api.order(id);
  const open = order.status !== 'CLOSED' && order.status !== 'CANCELLED';

  const panel = h('div', { class: 'tab-panel' });
  const tabs = h('div', { class: 'tabs', role: 'tablist' });
  const showTab = async (tab: Tab) => {
    currentTab = tab;
    tabs.querySelectorAll('button').forEach((b) => b.classList.toggle('active', b.dataset.tab === tab));
    panel.replaceChildren(h('div', { class: 'loading' }, 'Loading…'));
    panel.replaceChildren(await renderTab(tab, order, open));
  };
  TABS.forEach(([tab, label]) => {
    const button = h('button', { role: 'tab', onclick: () => showTab(tab) }, label);
    button.dataset.tab = tab;
    tabs.append(button);
  });
  await showTab(currentTab);

  return h('div', {},
    header(order, open),
    h('div', { class: 'grid-3' },
      h('section', { class: 'card' }, h('h3', {}, 'Customer'),
        h('p', {}, h('strong', {}, order.customer.fullName)),
        order.customer.companyName ? h('p', { class: 'muted' }, order.customer.companyName) : null,
        h('p', { class: 'muted small' }, order.customer.email ?? '', h('br'), order.customer.phone ?? '')),
      h('section', { class: 'card' }, h('h3', {}, 'Device'),
        order.device
          ? [h('p', {}, h('strong', {}, order.device.label)),
            h('p', { class: 'muted small' }, humanize(order.device.type), ' · SN ', order.device.serialNumber ?? '—')]
          : h('p', { class: 'muted' }, 'No device — ', humanize(order.kind).toLowerCase())),
      costsCard(order, open)),
    h('section', { class: 'card' }, h('h3', {}, 'Problem'), h('p', { class: 'pre' }, order.problemDescription)),
    h('section', { class: 'card' }, tabs, panel));
}

function header(order: OrderDetail, open: boolean): HTMLElement {
  const transitions = sortTransitions(order.allowedTransitions).map((to: WorkOrderStatus) =>
    h('button', {
      class: `btn ${to === 'CANCELLED' ? 'btn-danger-ghost' : 'btn-primary'}`,
      onclick: () => {
        const comment = to === 'CANCELLED' ? prompt('Why is the order cancelled?') : undefined;
        if (to === 'CANCELLED' && comment === null) return;
        run(() => api.changeStatus(order.id, to, comment ?? undefined), `Status: ${humanize(to)}`);
      },
    }, transitionLabel(order.status, to)));

  const print = h('button', {
    class: 'btn', onclick: async () => {
      const html = await api.reportHtml(order.id);
      const url = URL.createObjectURL(new Blob([html], { type: 'text/html' }));
      window.open(url, '_blank');
    },
  }, '🖨 Print report');

  return h('div', { class: 'order-head' },
    h('div', {},
      h('a', { href: '#/orders', class: 'muted small' }, '← All orders'),
      h('h1', {}, h('span', { class: 'mono' }, order.number), ' ', order.title),
      h('div', { class: 'chips' },
        badge(humanize(order.status), statusTone(order.status)),
        badge(humanize(order.priority), priorityTone(order.priority)),
        badge(humanize(order.kind), 'neutral'),
        h('span', { class: order.overdue ? 'overdue small' : 'muted small' },
          `Due ${formatDate(order.dueDate)}${order.overdue ? ' — overdue' : ''}`))),
    h('div', { class: 'actions wrap' }, open ? transitions : null, print));
}

function costsCard(order: OrderDetail, open: boolean): HTMLElement {
  const form = h('form', { class: 'inline-form' },
    h('input', { name: 'finalCost', type: 'number', min: 0, step: '0.01', placeholder: 'Final cost', value: order.finalCost ?? '' }),
    h('button', { class: 'btn', type: 'submit' }, 'Save'));
  form.addEventListener('submit', (e) => {
    e.preventDefault();
    const { finalCost } = formValues(form);
    if (finalCost) run(() => api.updateOrder(order.id, { finalCost: Number(finalCost) }), 'Final cost saved');
  });
  return h('section', { class: 'card' }, h('h3', {}, 'Work & costs'),
    h('dl', { class: 'facts' },
      h('dt', {}, 'Labour'), h('dd', {}, formatMinutes(order.totalMinutes)),
      h('dt', {}, 'Parts'), h('dd', {}, formatMoney(order.partsCost)),
      h('dt', {}, 'Estimate'), h('dd', {}, formatMoney(order.estimatedCost)),
      h('dt', {}, 'Final'), h('dd', {}, h('strong', {}, formatMoney(order.finalCost))),
      h('dt', {}, 'Open issues'), h('dd', {}, order.openIssues)),
    open ? form : null);
}

async function renderTab(tab: Tab, order: OrderDetail, open: boolean): Promise<HTMLElement> {
  switch (tab) {
    case 'work-log': return workLogTab(order, open);
    case 'team': return teamTab(order, open);
    case 'issues': return issuesTab(order, open);
    case 'parts': return partsTab(order, open);
    case 'diagnostics': return diagnosticsTab(order);
    case 'history': return historyTab(order);
  }
}

async function workLogTab(order: OrderDetail, open: boolean): Promise<HTMLElement> {
  const entries = await api.workLog(order.id);
  const form = h('form', { class: 'stack' },
    h('label', {}, 'What did you do? (markdown: **bold**, `code`, - lists)',
      h('textarea', { name: 'description', rows: 3, required: true })),
    h('div', { class: 'inline-form' },
      h('input', { name: 'minutesSpent', type: 'number', min: 1, max: 1440, required: true, placeholder: 'Minutes' }),
      h('button', { class: 'btn btn-primary', type: 'submit' }, 'Add entry')));
  form.addEventListener('submit', (e) => {
    e.preventDefault();
    const v = formValues(form);
    run(() => api.addWorkLog(order.id, Number(v.minutesSpent), v.description), 'Work logged');
  });
  const list = entries.length
    ? h('ol', { class: 'timeline' }, entries.map((entry) => {
      const body = h('div', { class: 'markdown' });
      body.innerHTML = renderMarkdown(entry.description); // escaped by renderMarkdown
      return h('li', {},
        h('div', { class: 'timeline-head' }, h('strong', {}, entry.technicianName),
          h('span', { class: 'muted small' }, `${formatDateTime(entry.createdAt)} · ${formatMinutes(entry.minutesSpent)}`)),
        body);
    }))
    : emptyState('No work logged yet.');
  return h('div', {}, list, open ? form : null);
}

async function teamTab(order: OrderDetail, open: boolean): Promise<HTMLElement> {
  const technicians = (await api.technicians()).filter((t) => t.active && !order.team.some((m) => m.technicianId === t.id));
  const form = h('form', { class: 'inline-form' },
    h('select', { name: 'technicianId', required: true }, h('option', { value: '' }, 'Add technician…'),
      technicians.map((t) => h('option', { value: t.id }, `${t.fullName} (${humanize(t.specialization)})`))),
    h('input', { name: 'roleInOrder', required: true, placeholder: 'Role, e.g. Microsoldering' }),
    h('button', { class: 'btn btn-primary', type: 'submit' }, 'Add'));
  form.addEventListener('submit', (e) => {
    e.preventDefault();
    const v = formValues(form);
    run(() => api.assign(order.id, Number(v.technicianId), v.roleInOrder), 'Technician added');
  });
  const list = order.team.length
    ? h('ul', { class: 'list' }, order.team.map((m) => h('li', {},
      h('span', {}, h('strong', {}, m.fullName), ' — ', m.roleInOrder,
        h('small', { class: 'muted' }, ` · ${humanize(m.specialization)}`)),
      open ? h('button', {
        class: 'btn btn-ghost small', onclick: () => run(() => api.unassign(order.id, m.technicianId), 'Removed from team'),
      }, 'Remove') : null)))
    : emptyState('Nobody is assigned yet.');
  return h('div', {}, list, open ? form : null);
}

async function issuesTab(order: OrderDetail, open: boolean): Promise<HTMLElement> {
  const issues = await api.issues(order.id);
  const form = h('form', { class: 'stack' },
    h('label', {}, 'Problem found', h('textarea', { name: 'description', rows: 2, required: true })),
    h('label', {}, 'Proposed solution', h('textarea', { name: 'proposedSolution', rows: 2 })),
    h('div', {}, h('button', { class: 'btn btn-primary', type: 'submit' }, 'Report issue')));
  form.addEventListener('submit', (e) => {
    e.preventDefault();
    const v = formValues(form);
    run(() => api.reportIssue(order.id, v.description, v.proposedSolution), 'Issue reported');
  });
  const list = issues.length
    ? h('ul', { class: 'cards' }, issues.map((i) => h('li', { class: `issue issue-${i.status.toLowerCase()}` },
      h('div', { class: 'timeline-head' }, badge(humanize(i.status), i.status === 'OPEN' ? 'warn' : 'success'),
        h('span', { class: 'muted small' }, `${i.reportedByName} · ${formatDateTime(i.createdAt)}`)),
      h('p', { class: 'pre' }, i.description),
      i.proposedSolution ? h('p', { class: 'pre proposal' }, h('strong', {}, 'Proposed: '), i.proposedSolution) : null,
      i.resolutionNote ? h('p', { class: 'pre muted' }, h('strong', {}, 'Resolution: '), i.resolutionNote) : null,
      i.status === 'OPEN' && open ? h('button', {
        class: 'btn small', onclick: () => {
          const note = prompt('How was it resolved?');
          if (note) run(() => api.resolveIssue(order.id, i.id, note), 'Issue resolved');
        },
      }, 'Mark resolved') : null)))
    : emptyState('No issues reported.');
  return h('div', {}, list, open ? form : null);
}

async function partsTab(order: OrderDetail, open: boolean): Promise<HTMLElement> {
  const [usages, parts] = await Promise.all([api.partUsages(order.id), api.parts()]);
  const form = h('form', { class: 'inline-form' },
    h('select', { name: 'partId', required: true }, h('option', { value: '' }, 'Choose part…'),
      parts.map((p) => h('option', { value: p.id, disabled: p.stockQuantity === 0 },
        `${p.sku} — ${p.name} (${p.stockQuantity} in stock)`))),
    h('input', { name: 'quantity', type: 'number', min: 1, value: 1, required: true }),
    h('button', { class: 'btn btn-primary', type: 'submit' }, 'Use part'));
  form.addEventListener('submit', (e) => {
    e.preventDefault();
    const v = formValues(form);
    run(() => api.useParts(order.id, Number(v.partId), Number(v.quantity)), 'Part taken from stock');
  });
  const table = usages.length
    ? h('div', { class: 'table-wrap' }, h('table', {},
      h('thead', {}, h('tr', {}, h('th', {}, 'SKU'), h('th', {}, 'Part'), h('th', { class: 'num' }, 'Qty'), h('th', { class: 'num' }, 'Total'))),
      h('tbody', {}, usages.map((u) => h('tr', {}, h('td', { class: 'mono' }, u.sku), h('td', {}, u.name),
        h('td', { class: 'num' }, u.quantity), h('td', { class: 'num' }, formatMoney(u.totalPrice)))))))
    : emptyState('No parts used.');
  return h('div', {}, table, open ? form : null);
}

async function diagnosticsTab(order: OrderDetail): Promise<HTMLElement> {
  const reports = await api.diagnostics(order.id);
  if (!reports.length) {
    return h('div', {}, emptyState('No diagnostics yet.'),
      h('p', { class: 'muted small' }, 'Run the PC agent: ',
        h('code', {}, `python -m repairhub_agent --order ${order.number}`),
        ' or the bench: ', h('code', {}, `bench-sim --order ${order.number} | python agent/bench_bridge.py`)));
  }
  return h('ul', { class: 'cards' }, reports.map((r) => h('li', {},
    h('div', { class: 'timeline-head' },
      h('span', {}, badge(r.overallResult, resultTone(r.overallResult)), ' ', h('strong', {}, r.source === 'PC_AGENT' ? 'PC agent' : 'Test bench')),
      h('span', { class: 'muted small' }, formatDateTime(r.createdAt))),
    h('p', { class: 'pre' }, r.summary),
    checksTable(r.payload),
    h('details', {}, h('summary', {}, 'Raw data'), h('pre', { class: 'json' }, JSON.stringify(r.payload, null, 2))))));
}

/** Shows payload.checks (sent by the PC agent and the bench) as a table when present. */
function checksTable(payload: Record<string, unknown>): HTMLElement | null {
  const checks = payload.checks;
  if (!Array.isArray(checks) || !checks.length) return null;
  return h('table', { class: 'checks' }, h('tbody', {}, checks.map((c: { name?: string; result?: string; message?: string }) =>
    h('tr', {},
      h('td', {}, c.result ? badge(c.result, resultTone(c.result as 'PASS')) : ''),
      h('td', {}, c.name ?? ''),
      h('td', { class: 'muted' }, c.message ?? '')))));
}

async function historyTab(order: OrderDetail): Promise<HTMLElement> {
  const history = await api.history(order.id);
  return h('ol', { class: 'timeline' }, history.map((e) => h('li', {},
    h('div', { class: 'timeline-head' },
      h('span', {}, e.fromStatus ? [badge(humanize(e.fromStatus), statusTone(e.fromStatus)), ' → '] : 'Created as ',
        badge(humanize(e.toStatus), statusTone(e.toStatus))),
      h('span', { class: 'muted small' }, `${formatDateTime(e.changedAt)}${e.changedBy ? ` · ${e.changedBy}` : ''}`)),
    e.comment ? h('p', { class: 'muted' }, e.comment) : null)));
}
