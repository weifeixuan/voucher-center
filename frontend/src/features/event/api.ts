import { request } from '@/shared/api/client';
import type { PageResult } from '@/shared/api/types';
import type {
  EventDetail,
  EventListItem,
  EventMetadata,
  EventQuery,
} from '@/features/event/types';

export function listEvents(query: EventQuery): Promise<PageResult<EventListItem>> {
  return request<PageResult<EventListItem>>('/events', { query: { ...query } });
}

export function getEvent(id: number): Promise<EventDetail> {
  return request<EventDetail>(`/events/by-id/${id}`);
}

export function getEventMetadata(): Promise<EventMetadata> {
  return request<EventMetadata>('/event-options');
}
