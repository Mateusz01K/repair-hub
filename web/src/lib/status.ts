import type { DiagnosticResult, Priority, WorkOrderStatus } from '../types';

export const STATUS_ORDER: WorkOrderStatus[] = [
  'NEW', 'DIAGNOSING', 'WAITING_FOR_APPROVAL', 'IN_PROGRESS', 'WAITING_FOR_PARTS',
  'TESTING', 'READY_FOR_PICKUP', 'CLOSED', 'CANCELLED',
];

/** "WAITING_FOR_PARTS" -> "Waiting for parts" */
export function humanize(value: string): string {
  const text = value.toLowerCase().replace(/_/g, ' ');
  return text.charAt(0).toUpperCase() + text.slice(1);
}

export type Tone = 'neutral' | 'info' | 'warn' | 'success' | 'danger' | 'muted';

export function statusTone(status: WorkOrderStatus): Tone {
  switch (status) {
    case 'NEW':
      return 'neutral';
    case 'DIAGNOSING':
    case 'IN_PROGRESS':
    case 'TESTING':
      return 'info';
    case 'WAITING_FOR_APPROVAL':
    case 'WAITING_FOR_PARTS':
      return 'warn';
    case 'READY_FOR_PICKUP':
      return 'success';
    case 'CLOSED':
      return 'muted';
    case 'CANCELLED':
      return 'danger';
  }
}

export function resultTone(result: DiagnosticResult): Tone {
  return result === 'PASS' ? 'success' : result === 'WARN' ? 'warn' : 'danger';
}

export function priorityTone(priority: Priority): Tone {
  return priority === 'URGENT' ? 'danger' : priority === 'HIGH' ? 'warn' : 'neutral';
}

/** Label for the button that moves an order to the given status. */
export function transitionLabel(from: WorkOrderStatus, to: WorkOrderStatus): string {
  if (to === 'CANCELLED') return 'Cancel order';
  if (from === 'TESTING' && to === 'IN_PROGRESS') return 'Test failed — back to work';
  if (from === 'WAITING_FOR_PARTS' && to === 'IN_PROGRESS') return 'Parts arrived';
  const labels: Partial<Record<WorkOrderStatus, string>> = {
    DIAGNOSING: 'Start diagnosis',
    WAITING_FOR_APPROVAL: 'Send quote to customer',
    IN_PROGRESS: 'Customer approved — start work',
    WAITING_FOR_PARTS: 'Wait for parts',
    TESTING: 'Start testing',
    READY_FOR_PICKUP: 'Ready for pickup',
    CLOSED: 'Close order',
  };
  return labels[to] ?? humanize(to);
}

/** Cancelling is destructive, so it is shown last and styled as danger. */
export function sortTransitions(list: WorkOrderStatus[]): WorkOrderStatus[] {
  return [...list].sort((a, b) => {
    if (a === 'CANCELLED') return 1;
    if (b === 'CANCELLED') return -1;
    return STATUS_ORDER.indexOf(b) - STATUS_ORDER.indexOf(a);
  });
}
