import type { ApiResponse } from './types';
import { clearStorage, getToken } from '@/shared/auth/auth';

/** 后端接口地址前缀 */
const BASE_URL = '/api/v1';

/** 请求接口时发生的业务错误，code 是后端的结果码 */
export class ApiError extends Error {
  readonly code: string;

  constructor(code: string, message: string) {
    super(message);
    this.code = code;
  }
}

/** 请求选项，body 会自动转成 JSON */
interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE';
  body?: unknown;
  query?: Record<string, string | number | undefined>;
  signal?: AbortSignal;
}

/**
 * 调用后端接口。前端代码里永远只写相对路径，开发期由 Vite 代理到本地后端。
 * 结果码不是 OK 时抛出 ApiError，由调用方处理。
 */
export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const url = new URL(BASE_URL + path, window.location.origin);
  for (const [key, value] of Object.entries(options.query ?? {})) {
    if (value !== undefined) {
      url.searchParams.set(key, String(value));
    }
  }
  const token = getToken();
  const response = await fetch(url, {
    method: options.method ?? 'GET',
    headers: {
      ...(options.body === undefined ? {} : { 'Content-Type': 'application/json' }),
      ...(token === null ? {} : { Authorization: `Bearer ${token}` }),
    },
    body: options.body === undefined ? undefined : JSON.stringify(options.body),
    signal: options.signal,
  });

  const payload = (await response.json().catch(() => null)) as ApiResponse<T> | null;
  if (response.status === 401) {
    clearStorage();
    if (window.location.pathname !== '/login') {
      window.location.assign('/login');
    }
  }
  if (!response.ok || payload === null || payload.code !== 'OK') {
    throw new ApiError(payload?.code ?? 'SYSTEM_ERROR', payload?.message ?? '无法连接服务器');
  }
  return payload.data;
}
