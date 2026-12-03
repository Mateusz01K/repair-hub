import './styles.css';
import { h, loading, toast } from './lib/dom';
import { ApiError } from './lib/api';
import { session } from './session';
import { loginView } from './views/login';
import { dashboardView } from './views/dashboard';
import { ordersView } from './views/orders';
import { orderDetailView } from './views/orderDetail';
import { newOrderView } from './views/newOrder';
import { customersView } from './views/customers';
import { partsView } from './views/parts';

type View = (params: string[]) => Promise<HTMLElement>;

const routes: [RegExp, View, string][] = [
  [/^\/dashboard$/, dashboardView, 'dashboard'],
  [/^\/orders$/, ordersView, 'orders'],
  [/^\/orders\/new$/, newOrderView, 'orders'],
  [/^\/orders\/(\d+)$/, orderDetailView, 'orders'],
  [/^\/customers$/, customersView, 'customers'],
  [/^\/parts$/, partsView, 'parts'],
];

const app = document.getElementById('app')!;

function nav(active: string): HTMLElement {
  const link = (key: string, href: string, text: string) =>
    h('a', { href, class: key === active ? 'active' : '' }, text);
  const user = session.user;
  return h('header', { class: 'topbar' },
    h('a', { class: 'brand', href: '#/dashboard' }, h('span', { class: 'logo' }, 'R'), 'RepairHub'),
    h('nav', {},
      link('dashboard', '#/dashboard', 'Dashboard'),
      link('orders', '#/orders', 'Orders'),
      link('customers', '#/customers', 'Customers'),
      link('parts', '#/parts', 'Parts')),
    h('div', { class: 'user' },
      h('span', {}, user?.fullName ?? ''),
      user?.role === 'ADMIN' ? h('span', { class: 'badge badge-info' }, 'admin') : null,
      h('button', {
        class: 'btn btn-ghost', onclick: () => {
          session.clear();
          location.hash = '#/login';
        },
      }, 'Log out')));
}

async function render(): Promise<void> {
  const path = location.hash.replace(/^#/, '').split('?')[0] || '/dashboard';
  if (path === '/login' || !session.token) {
    if (path !== '/login') {
      location.hash = '#/login';
      return;
    }
    app.replaceChildren(await loginView());
    return;
  }
  const match = routes.find(([pattern]) => pattern.test(path));
  if (!match) {
    location.hash = '#/dashboard';
    return;
  }
  const [pattern, view, key] = match;
  const main = h('main', { class: 'content' }, loading());
  app.replaceChildren(nav(key), main);
  try {
    main.replaceChildren(await view(pattern.exec(path)!.slice(1)));
  } catch (error) {
    const message = error instanceof ApiError ? error.message : 'Something went wrong';
    main.replaceChildren(h('div', { class: 'card error' }, message));
    toast(message, 'error');
  }
}

window.addEventListener('hashchange', render);
window.addEventListener('repairhub:refresh', render);
render();
