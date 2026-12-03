import { ApiClient } from './lib/api';
import type { Technician } from './types';

const TOKEN_KEY = 'repairhub.token';
const USER_KEY = 'repairhub.user';

export const session = {
  get token(): string | null {
    return localStorage.getItem(TOKEN_KEY);
  },
  get user(): Technician | null {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? (JSON.parse(raw) as Technician) : null;
  },
  get isAdmin(): boolean {
    return this.user?.role === 'ADMIN';
  },
  save(token: string, user: Technician) {
    localStorage.setItem(TOKEN_KEY, token);
    localStorage.setItem(USER_KEY, JSON.stringify(user));
  },
  clear() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
  },
};

export const api = new ApiClient({
  getToken: () => session.token,
  onUnauthorized: () => {
    session.clear();
    location.hash = '#/login';
  },
});
