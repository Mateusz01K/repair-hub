import type {
  Customer, Dashboard, Device, DiagnosticReport, HistoryEntry, Issue, LoginResponse, OrderDetail,
  OrderListItem, Page, Part, PartUsage, TeamMember, Technician, WorkLogEntry, WorkOrderStatus,
} from '../types';

/** Error with the RFC 7807 "detail" the API sends, plus field errors for 400 responses. */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
    readonly fieldErrors: Record<string, string> = {},
  ) {
    super(message);
    this.name = 'ApiError';
  }
}

type Query = Record<string, string | number | boolean | undefined | null>;

export function buildQuery(query: Query = {}): string {
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(query)) {
    if (value !== undefined && value !== null && value !== '') params.set(key, String(value));
  }
  const text = params.toString();
  return text ? `?${text}` : '';
}

export interface ApiOptions {
  baseUrl?: string;
  getToken: () => string | null;
  onUnauthorized?: () => void;
  fetchImpl?: typeof fetch;
}

export class ApiClient {
  private readonly baseUrl: string;
  private readonly fetchImpl: typeof fetch;

  constructor(private readonly options: ApiOptions) {
    this.baseUrl = options.baseUrl ?? '';
    this.fetchImpl = options.fetchImpl ?? ((input, init) => fetch(input, init));
  }

  async request<T>(method: string, path: string, body?: unknown, accept = 'application/json'): Promise<T> {
    const headers: Record<string, string> = { Accept: accept };
    const token = this.options.getToken();
    if (token) headers.Authorization = `Bearer ${token}`;
    if (body !== undefined) headers['Content-Type'] = 'application/json';

    const response = await this.fetchImpl(this.baseUrl + path, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    });

    if (response.status === 401 && token) this.options.onUnauthorized?.();
    if (!response.ok) throw await toError(response);
    if (response.status === 204) return undefined as T;
    const type = response.headers.get('Content-Type') ?? '';
    return (type.includes('json') ? response.json() : response.text()) as Promise<T>;
  }

  // ---- auth
  login = (email: string, password: string) =>
    this.request<LoginResponse>('POST', '/api/auth/login', { email, password });
  me = () => this.request<Technician>('GET', '/api/auth/me');

  // ---- dashboard
  dashboard = () => this.request<Dashboard>('GET', '/api/dashboard');

  // ---- orders
  orders = (query: Query) => this.request<Page<OrderListItem>>('GET', `/api/orders${buildQuery(query)}`);
  order = (id: number) => this.request<OrderDetail>('GET', `/api/orders/${id}`);
  createOrder = (body: unknown) => this.request<OrderDetail>('POST', '/api/orders', body);
  updateOrder = (id: number, body: unknown) => this.request<OrderDetail>('PATCH', `/api/orders/${id}`, body);
  changeStatus = (id: number, to: WorkOrderStatus, comment?: string) =>
    this.request<OrderDetail>('POST', `/api/orders/${id}/status`, { to, comment });
  history = (id: number) => this.request<HistoryEntry[]>('GET', `/api/orders/${id}/history`);
  assign = (id: number, technicianId: number, roleInOrder: string) =>
    this.request<TeamMember>('POST', `/api/orders/${id}/assignments`, { technicianId, roleInOrder });
  unassign = (id: number, technicianId: number) =>
    this.request<void>('DELETE', `/api/orders/${id}/assignments/${technicianId}`);
  workLog = (id: number) => this.request<WorkLogEntry[]>('GET', `/api/orders/${id}/work-log`);
  addWorkLog = (id: number, minutesSpent: number, description: string) =>
    this.request<WorkLogEntry>('POST', `/api/orders/${id}/work-log`, { minutesSpent, description });
  issues = (id: number) => this.request<Issue[]>('GET', `/api/orders/${id}/issues`);
  reportIssue = (id: number, description: string, proposedSolution: string) =>
    this.request<Issue>('POST', `/api/orders/${id}/issues`, { description, proposedSolution });
  resolveIssue = (id: number, issueId: number, resolutionNote: string) =>
    this.request<Issue>('PATCH', `/api/orders/${id}/issues/${issueId}/resolve`, { resolutionNote });
  partUsages = (id: number) => this.request<PartUsage[]>('GET', `/api/orders/${id}/parts`);
  useParts = (id: number, partId: number, quantity: number) =>
    this.request<PartUsage>('POST', `/api/orders/${id}/parts`, { partId, quantity });
  diagnostics = (id: number) => this.request<DiagnosticReport[]>('GET', `/api/orders/${id}/diagnostics`);
  reportHtml = (id: number) => this.request<string>('GET', `/api/orders/${id}/report`, undefined, 'text/html');

  // ---- master data
  customers = (query: Query = {}) => this.request<Page<Customer>>('GET', `/api/customers${buildQuery(query)}`);
  createCustomer = (body: unknown) => this.request<Customer>('POST', '/api/customers', body);
  devices = (customerId?: number) =>
    this.request<Page<Device>>('GET', `/api/devices${buildQuery({ customerId, size: 200 })}`);
  createDevice = (body: unknown) => this.request<Device>('POST', '/api/devices', body);
  technicians = () => this.request<Technician[]>('GET', '/api/technicians');
  parts = (lowStock = false) => this.request<Part[]>('GET', `/api/parts${buildQuery({ lowStock: lowStock || undefined })}`);
  createPart = (body: unknown) => this.request<Part>('POST', '/api/parts', body);
  updatePart = (id: number, body: unknown) => this.request<Part>('PUT', `/api/parts/${id}`, body);
}

async function toError(response: Response): Promise<ApiError> {
  let detail = `${response.status} ${response.statusText}`.trim();
  let fieldErrors: Record<string, string> = {};
  try {
    const body = await response.json();
    detail = body.detail ?? body.message ?? body.error ?? detail;
    fieldErrors = body.errors ?? {};
  } catch {
    // body was not JSON, keep the status text
  }
  return new ApiError(response.status, detail, fieldErrors);
}
