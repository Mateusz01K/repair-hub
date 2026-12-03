const dateTime = new Intl.DateTimeFormat('en-GB', { dateStyle: 'medium', timeStyle: 'short' });
const date = new Intl.DateTimeFormat('en-GB', { dateStyle: 'medium' });
const money = new Intl.NumberFormat('pl-PL', { style: 'currency', currency: 'PLN' });

export const formatDateTime = (value?: string) => (value ? dateTime.format(new Date(value)) : '—');
export const formatDate = (value?: string) => (value ? date.format(new Date(value)) : '—');
export const formatMoney = (value?: number | null) => (value === undefined || value === null ? '—' : money.format(value));

export function formatMinutes(minutes: number): string {
  const h = Math.floor(minutes / 60);
  const m = minutes % 60;
  if (h === 0) return `${m} min`;
  return m === 0 ? `${h} h` : `${h} h ${m} min`;
}
