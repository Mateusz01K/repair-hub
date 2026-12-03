import { emptyState, formValues, h, toast } from '../lib/dom';
import { ApiError } from '../lib/api';
import { humanize } from '../lib/status';
import { api } from '../session';
import type { DeviceType } from '../types';

const DEVICE_TYPES: DeviceType[] = ['LAPTOP', 'DESKTOP', 'PHONE', 'CONSOLE', 'PERIPHERAL', 'CUSTOM_ELECTRONICS', 'OTHER'];

export async function customersView(): Promise<HTMLElement> {
  const [customers, devices] = await Promise.all([api.customers({ size: 200 }), api.devices()]);
  const refresh = () => window.dispatchEvent(new Event('repairhub:refresh'));

  const customerForm = h('form', { class: 'form-grid' },
    h('label', {}, 'Full name', h('input', { name: 'fullName', required: true })),
    h('label', {}, 'Company', h('input', { name: 'companyName' })),
    h('label', {}, 'Email', h('input', { name: 'email', type: 'email' })),
    h('label', {}, 'Phone', h('input', { name: 'phone' })),
    h('div', { class: 'span-2 actions' }, h('button', { class: 'btn btn-primary', type: 'submit' }, 'Add customer')));
  customerForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const v = formValues(customerForm);
    try {
      await api.createCustomer({ fullName: v.fullName, companyName: v.companyName || null, email: v.email || null, phone: v.phone || null });
      toast('Customer added');
      refresh();
    } catch (err) {
      toast(err instanceof ApiError ? err.message : 'Could not add the customer', 'error');
    }
  });

  const deviceForm = h('form', { class: 'form-grid' },
    h('label', {}, 'Owner', h('select', { name: 'customerId', required: true }, h('option', { value: '' }, 'Choose…'),
      customers.content.map((c) => h('option', { value: c.id }, c.fullName)))),
    h('label', {}, 'Type', h('select', { name: 'type' }, DEVICE_TYPES.map((t) => h('option', { value: t }, humanize(t))))),
    h('label', {}, 'Brand', h('input', { name: 'brand' })),
    h('label', {}, 'Model', h('input', { name: 'model' })),
    h('label', { class: 'span-2' }, 'Serial number', h('input', { name: 'serialNumber' })),
    h('div', { class: 'span-2 actions' }, h('button', { class: 'btn btn-primary', type: 'submit' }, 'Add device')));
  deviceForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const v = formValues(deviceForm);
    try {
      await api.createDevice({ ...v, customerId: Number(v.customerId) });
      toast('Device added');
      refresh();
    } catch (err) {
      toast(err instanceof ApiError ? err.message : 'Could not add the device', 'error');
    }
  });

  const byCustomer = new Map<number, string[]>();
  devices.content.forEach((d) => byCustomer.set(d.customerId, [...(byCustomer.get(d.customerId) ?? []), d.label]));

  const table = customers.content.length
    ? h('div', { class: 'table-wrap' }, h('table', {},
      h('thead', {}, h('tr', {}, h('th', {}, 'Customer'), h('th', { class: 'hide-sm' }, 'Contact'), h('th', {}, 'Devices'))),
      h('tbody', {}, customers.content.map((c) => h('tr', {},
        h('td', {}, h('strong', {}, c.fullName), c.companyName ? h('div', { class: 'muted small' }, c.companyName) : null),
        h('td', { class: 'hide-sm' }, c.email ?? '', h('br'), h('span', { class: 'muted' }, c.phone ?? '')),
        h('td', {}, (byCustomer.get(c.id) ?? []).join(', ') || h('span', { class: 'muted' }, '—')))))))
    : emptyState('No customers yet.');

  return h('div', {},
    h('div', { class: 'page-head' }, h('h1', {}, 'Customers & devices')),
    h('section', { class: 'card' }, table),
    h('div', { class: 'grid-2' },
      h('section', { class: 'card' }, h('h2', {}, 'New customer'), customerForm),
      h('section', { class: 'card' }, h('h2', {}, 'New device'), deviceForm)));
}
