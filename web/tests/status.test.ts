import { describe, expect, it } from 'vitest';
import { humanize, sortTransitions, statusTone, transitionLabel } from '../src/lib/status';

describe('status helpers', () => {
  it('humanizes enum values', () => {
    expect(humanize('WAITING_FOR_PARTS')).toBe('Waiting for parts');
    expect(humanize('NEW')).toBe('New');
  });

  it('gives every status a tone', () => {
    expect(statusTone('READY_FOR_PICKUP')).toBe('success');
    expect(statusTone('CANCELLED')).toBe('danger');
    expect(statusTone('WAITING_FOR_APPROVAL')).toBe('warn');
  });

  it('labels transitions by context', () => {
    expect(transitionLabel('TESTING', 'IN_PROGRESS')).toBe('Test failed — back to work');
    expect(transitionLabel('WAITING_FOR_PARTS', 'IN_PROGRESS')).toBe('Parts arrived');
    expect(transitionLabel('NEW', 'DIAGNOSING')).toBe('Start diagnosis');
    expect(transitionLabel('NEW', 'CANCELLED')).toBe('Cancel order');
  });

  it('puts cancelling last and the furthest step first', () => {
    expect(sortTransitions(['CANCELLED', 'WAITING_FOR_PARTS', 'TESTING'])).toEqual(['TESTING', 'WAITING_FOR_PARTS', 'CANCELLED']);
  });
});
