import { request } from '@/shared/api/client';
import type { PageResult } from '@/shared/api/types';
import type {
  Account,
  AccountQuery,
  AccountRoute,
  Book,
  BookMetadata,
  BookQuery,
  RouteQuery,
  SaveAccountInput,
  SaveBookInput,
  SaveRouteInput,
  SaveTemplateInput,
  TemplateDetail,
  TemplateListItem,
  TemplateQuery,
  TrialInput,
  TrialResult,
} from '@/features/config/types';

export function listBooks(query: BookQuery): Promise<PageResult<Book>> {
  return request<PageResult<Book>>('/books', { query: { ...query } });
}

export function getBookMetadata(): Promise<BookMetadata> {
  return request<BookMetadata>('/books/options');
}

export function createBook(input: SaveBookInput): Promise<{ bookId: number }> {
  return request<{ bookId: number }>('/books', { method: 'POST', body: input });
}

export function updateBook(id: number, input: SaveBookInput): Promise<void> {
  return request<void>(`/books/${id}`, { method: 'PUT', body: input });
}

export function listAccounts(query: AccountQuery): Promise<PageResult<Account>> {
  const { bookId, ...rest } = query;
  return request<PageResult<Account>>(`/books/${bookId}/accounts`, {
    query: { ...rest },
  });
}

export function createAccount(bookId: number, input: SaveAccountInput): Promise<void> {
  return request<void>(`/books/${bookId}/accounts`, { method: 'POST', body: input });
}

export function updateAccount(
  bookId: number,
  accountId: number,
  input: SaveAccountInput,
): Promise<void> {
  return request<void>(`/books/${bookId}/accounts/${accountId}`, {
    method: 'PUT',
    body: input,
  });
}

export function deleteAccount(bookId: number, accountId: number): Promise<void> {
  return request<void>(`/books/${bookId}/accounts/${accountId}`, { method: 'DELETE' });
}

export function importAccounts(
  bookId: number,
  accounts: SaveAccountInput[],
): Promise<void> {
  return request<void>(`/books/${bookId}/accounts/import`, {
    method: 'POST',
    body: { accounts },
  });
}

export function listRoutes(query: RouteQuery): Promise<PageResult<AccountRoute>> {
  const { bookId, ...rest } = query;
  return request<PageResult<AccountRoute>>(`/books/${bookId}/routes`, {
    query: { ...rest },
  });
}

export function createRoute(bookId: number, input: SaveRouteInput): Promise<void> {
  return request<void>(`/books/${bookId}/routes`, { method: 'POST', body: input });
}

export function updateRoute(
  bookId: number,
  routeId: number,
  input: SaveRouteInput,
): Promise<void> {
  return request<void>(`/books/${bookId}/routes/${routeId}`, {
    method: 'PUT',
    body: input,
  });
}

export function deleteRoute(bookId: number, routeId: number): Promise<void> {
  return request<void>(`/books/${bookId}/routes/${routeId}`, { method: 'DELETE' });
}

export function listTemplates(query: TemplateQuery): Promise<PageResult<TemplateListItem>> {
  return request<PageResult<TemplateListItem>>('/templates', { query: { ...query } });
}

export function getTemplate(id: number): Promise<TemplateDetail> {
  return request<TemplateDetail>(`/templates/${id}`);
}

export function createTemplate(input: SaveTemplateInput): Promise<{ templateId: number }> {
  return request<{ templateId: number }>('/templates', { method: 'POST', body: input });
}

export function updateTemplate(id: number, input: SaveTemplateInput): Promise<void> {
  return request<void>(`/templates/${id}`, { method: 'PUT', body: input });
}

export function publishTemplate(id: number): Promise<void> {
  return request<void>(`/templates/${id}/publish`, { method: 'POST' });
}

export function disableTemplate(id: number): Promise<void> {
  return request<void>(`/templates/${id}/disable`, { method: 'POST' });
}

export function newTemplateVersion(id: number): Promise<{ templateId: number }> {
  return request<{ templateId: number }>(`/templates/${id}/new-version`, { method: 'POST' });
}

export function trialTemplate(id: number, input: TrialInput): Promise<TrialResult> {
  return request<TrialResult>(`/templates/${id}/trial`, { method: 'POST', body: input });
}
