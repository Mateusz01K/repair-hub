import { h, formValues } from '../lib/dom';
import { ApiError } from '../lib/api';
import { api, session } from '../session';

export async function loginView(): Promise<HTMLElement> {
  const error = h('p', { class: 'form-error', role: 'alert' });
  const form = h('form', { class: 'card login-card' },
    h('div', { class: 'brand big' }, h('span', { class: 'logo' }, 'R'), 'RepairHub'),
    h('p', { class: 'muted' }, 'Service desk for the IT & electronics workshop'),
    h('label', {}, 'Email', h('input', { name: 'email', type: 'email', required: true, autocomplete: 'username', value: 'admin@repairhub.local' })),
    h('label', {}, 'Password', h('input', { name: 'password', type: 'password', required: true, autocomplete: 'current-password' })),
    error,
    h('button', { class: 'btn btn-primary', type: 'submit' }, 'Log in'),
    h('p', { class: 'hint' }, 'Demo: admin@repairhub.local / admin123 · piotr@repairhub.local / tech123'));

  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    const { email, password } = formValues(form);
    error.textContent = '';
    try {
      const result = await api.login(email, password);
      session.save(result.token, result.technician);
      location.hash = '#/dashboard';
    } catch (e) {
      error.textContent = e instanceof ApiError ? e.message : 'Cannot reach the server';
    }
  });
  return h('div', { class: 'login-page' }, form);
}
