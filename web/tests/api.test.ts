import { describe, expect, it, vi } from 'vitest';
import { ApiClient, ApiError, buildQuery } from '../src/lib/api';

function jsonResponse(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });
}

describe('buildQuery', () => {
  it('skips empty values', () => {
    expect(buildQuery({ status: 'NEW', kind: '', q: undefined, page: 0 })).toBe('?status=NEW&page=0');
    expect(buildQuery({})).toBe('');
  });
});

describe('ApiClient', () => {
  it('sends the bearer token and JSON body', async () => {
    const fetchImpl = vi.fn().mockResolvedValue(jsonResponse(200, { id: 1 }));
    const client = new ApiClient({ getToken: () => 'abc', fetchImpl });

    await client.changeStatus(7, 'TESTING', 'ok');

    const [url, init] = fetchImpl.mock.calls[0];
    expect(url).toBe('/api/orders/7/status');
    expect(init.method).toBe('POST');
    expect(init.headers.Authorization).toBe('Bearer abc');
    expect(JSON.parse(init.body)).toEqual({ to: 'TESTING', comment: 'ok' });
  });

  it('turns problem details into ApiError', async () => {
    const fetchImpl = vi.fn().mockResolvedValue(jsonResponse(409, { title: 'Conflict', detail: 'Cannot move order' }));
    const client = new ApiClient({ getToken: () => 'abc', fetchImpl });

    const error = await client.order(1).catch((e) => e);
    expect(error).toBeInstanceOf(ApiError);
    expect(error.status).toBe(409);
    expect(error.message).toBe('Cannot move order');
  });

  it('keeps field errors from validation responses', async () => {
    const fetchImpl = vi.fn().mockResolvedValue(jsonResponse(400, { detail: 'Some fields are invalid', errors: { title: 'must not be blank' } }));
    const client = new ApiClient({ getToken: () => 't', fetchImpl });
    const error = (await client.createOrder({}).catch((e) => e)) as ApiError;
    expect(error.fieldErrors.title).toBe('must not be blank');
  });

  it('calls onUnauthorized when a token is rejected', async () => {
    const onUnauthorized = vi.fn();
    const fetchImpl = vi.fn().mockResolvedValue(jsonResponse(401, {}));
    const client = new ApiClient({ getToken: () => 'expired', onUnauthorized, fetchImpl });
    await client.dashboard().catch(() => undefined);
    expect(onUnauthorized).toHaveBeenCalledOnce();
  });

  it('returns undefined for 204 responses', async () => {
    const fetchImpl = vi.fn().mockResolvedValue(new Response(null, { status: 204 }));
    const client = new ApiClient({ getToken: () => 't', fetchImpl });
    await expect(client.unassign(1, 2)).resolves.toBeUndefined();
  });
});
