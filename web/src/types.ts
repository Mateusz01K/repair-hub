// DTOs returned by the RepairHub API (see api/src/main/java/com/repairhub/**/…Dtos.java)

export type WorkOrderStatus =
  | 'NEW' | 'DIAGNOSING' | 'WAITING_FOR_APPROVAL' | 'IN_PROGRESS' | 'WAITING_FOR_PARTS'
  | 'TESTING' | 'READY_FOR_PICKUP' | 'CLOSED' | 'CANCELLED';
export type WorkOrderKind = 'REPAIR' | 'DIAGNOSTICS' | 'CUSTOM_BUILD' | 'SOFTWARE';
export type Priority = 'LOW' | 'NORMAL' | 'HIGH' | 'URGENT';
export type DeviceType = 'LAPTOP' | 'DESKTOP' | 'PHONE' | 'CONSOLE' | 'PERIPHERAL' | 'CUSTOM_ELECTRONICS' | 'OTHER';
export type Specialization = 'SOFTWARE' | 'ELECTRONICS' | 'HARDWARE_SERVICE';
export type Role = 'ADMIN' | 'TECHNICIAN';
export type DiagnosticResult = 'PASS' | 'WARN' | 'FAIL';
export type DiagnosticSource = 'PC_AGENT' | 'TEST_BENCH';

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface Technician {
  id: number;
  fullName: string;
  email: string;
  specialization: Specialization;
  role: Role;
  active: boolean;
}

export interface LoginResponse {
  token: string;
  expiresAt: string;
  technician: Technician;
}

export interface Customer {
  id: number;
  fullName: string;
  email?: string;
  phone?: string;
  companyName?: string;
  createdAt: string;
}

export interface Device {
  id: number;
  customerId: number;
  customerName: string;
  type: DeviceType;
  brand?: string;
  model?: string;
  serialNumber?: string;
  notes?: string;
  label: string;
}

export interface OrderListItem {
  id: number;
  number: string;
  title: string;
  kind: WorkOrderKind;
  status: WorkOrderStatus;
  priority: Priority;
  customerId: number;
  customerName: string;
  deviceLabel?: string;
  dueDate?: string;
  overdue: boolean;
  createdAt: string;
}

export interface TeamMember {
  technicianId: number;
  fullName: string;
  specialization: Specialization;
  roleInOrder: string;
  assignedAt: string;
}

export interface OrderDetail {
  id: number;
  number: string;
  kind: WorkOrderKind;
  title: string;
  problemDescription: string;
  status: WorkOrderStatus;
  priority: Priority;
  estimatedCost?: number;
  finalCost?: number;
  dueDate?: string;
  overdue: boolean;
  createdAt: string;
  closedAt?: string;
  customer: { id: number; fullName: string; email?: string; phone?: string; companyName?: string };
  device?: { id: number; type: DeviceType; brand?: string; model?: string; serialNumber?: string; label: string };
  team: TeamMember[];
  allowedTransitions: WorkOrderStatus[];
  totalMinutes: number;
  partsCost: number;
  openIssues: number;
}

export interface WorkLogEntry {
  id: number;
  technicianId: number;
  technicianName: string;
  specialization: Specialization;
  minutesSpent: number;
  description: string;
  createdAt: string;
}

export interface Issue {
  id: number;
  reportedById: number;
  reportedByName: string;
  description: string;
  proposedSolution?: string;
  status: 'OPEN' | 'RESOLVED';
  resolutionNote?: string;
  createdAt: string;
  resolvedAt?: string;
}

export interface Part {
  id: number;
  sku: string;
  name: string;
  category: string;
  stockQuantity: number;
  minimumQuantity: number;
  unitPrice: number;
  lowStock: boolean;
}

export interface PartUsage {
  id: number;
  partId: number;
  sku: string;
  name: string;
  quantity: number;
  unitPrice: number;
  totalPrice: number;
  usedAt: string;
}

export interface DiagnosticReport {
  id: number;
  orderId: number;
  orderNumber: string;
  source: DiagnosticSource;
  overallResult: DiagnosticResult;
  summary: string;
  payload: Record<string, unknown>;
  createdAt: string;
}

export interface HistoryEntry {
  id: number;
  fromStatus?: WorkOrderStatus;
  toStatus: WorkOrderStatus;
  changedBy?: string;
  comment?: string;
  changedAt: string;
}

export interface Dashboard {
  ordersByStatus: Partial<Record<WorkOrderStatus, number>>;
  openOrders: number;
  openIssues: number;
  overdueOrders: { id: number; number: string; title: string; customerName: string; status: WorkOrderStatus; dueDate: string }[];
  lowStockParts: { id: number; sku: string; name: string; stockQuantity: number; minimumQuantity: number }[];
  hoursThisMonth: { technicianId: number; fullName: string; specialization: Specialization; hours: number }[];
}
