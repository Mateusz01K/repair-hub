import { formValues, h, toast } from '../lib/dom';
import { ApiError } from '../lib/api';
import { humanize } from '../lib/status';
import { api } from '../session';

export async function newOrderView(): Promise<HTMLElement> {
  const customers = (await api.customers({ size: 200 })).content;
  const deviceSelect = h('select', { name: 'deviceId' }, h('option', { value: '' }, 'No device (custom build / software)'));
  const error = h('p', { class: 'form-error', role: 'alert' });

  const loadDevices = async (customerId: string) => {
    deviceSelect.replaceChildren(h('option', { value: '' }, 'No device (custom build / software)'));
    if (!customerId) return;
    const devices = (await api.devices(Number(customerId))).content;
    devices.forEach((d) => deviceSelect.append(h('option', { value: d.id }, `${d.label} (${humanize(d.type)})`)));
    if (devices.length) deviceSelect.value = String(devices[0].id);
  };

  const form = h('form', { class: 'card form-grid' },
    h('label', {}, 'Customer', h('select', {
      name: 'customerId', required: true, onchange: (e: Event) => loadDevices((e.target as HTMLSelectElement).value),
    }, h('option', { value: '' }, 'Choose…'), customers.map((c) => h('option', { value: c.id }, c.fullName)))),
    h('label', {}, 'Device', deviceSelect),
    h('label', {}, 'Kind', h('select', { name: 'kind' },
      ['REPAIR', 'DIAGNOSTICS', 'CUSTOM_BUILD', 'SOFTWARE'].map((k) => h('option', { value: k }, humanize(k))))),
    h('label', {}, 'Priority', h('select', { name: 'priority' },
      ['LOW', 'NORMAL', 'HIGH', 'URGENT'].map((p) => h('option', { value: p, selected: p === 'NORMAL' }, humanize(p))))),
    h('label', { class: 'span-2' }, 'Title', h('input', { name: 'title', required: true, maxlength: 160 })),
    h('label', { class: 'span-2' }, 'Problem described by the customer',
      h('textarea', { name: 'problemDescription', required: true, rows: 4 })),
    h('label', {}, 'Estimated cost (PLN)', h('input', { name: 'estimatedCost', type: 'number', min: 0, step: '0.01' })),
    h('label', {}, 'Due date', h('input', { name: 'dueDate', type: 'date' })),
    h('div', { class: 'span-2' }, error),
    h('div', { class: 'span-2 actions' },
      h('a', { class: 'btn btn-ghost', href: '#/orders' }, 'Cancel'),
      h('button', { class: 'btn btn-primary', type: 'submit' }, 'Create order')));

  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    const v = formValues(form);
    try {
      const order = await api.createOrder({
        customerId: Number(v.customerId),
        deviceId: v.deviceId ? Number(v.deviceId) : null,
        kind: v.kind,
        priority: v.priority,
        title: v.title,
        problemDescription: v.problemDescription,
        estimatedCost: v.estimatedCost ? Number(v.estimatedCost) : null,
        dueDate: v.dueDate || null,
      });
      toast(`Order ${order.number} created`);
      location.hash = `#/orders/${order.id}`;
    } catch (e) {
      error.textContent = e instanceof ApiError ? e.message : 'Could not create the order';
    }
  });

  return h('div', {}, h('div', { class: 'page-head' }, h('h1', {}, 'New work order')), form);
}
