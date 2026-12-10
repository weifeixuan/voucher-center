export interface EventListItem {
  id: number;
  sourceSystem: string;
  sourceEventNo: string;
  bizModel: string;
  bizModelDesc: string;
  eventType: string;
  eventTypeDesc: string;
  bookCode: string;
  bizDate: string;
  status: string;
  matchedTemplateId: number | null;
  voucherNo: string | null;
  errorMsg: string | null;
  createTime: string;
}

export interface EventDetail extends EventListItem {
  docType: string | null;
  docNo: string | null;
  amounts: { item: string; amount: number }[];
  dimensions: { code: string; valueCode: string; valueName: string }[];
  rawPayload: string;
  updateTime: string;
}

export interface EventQuery {
  sourceSystem?: string;
  status?: string;
  bookCode?: string;
  sourceEventNo?: string;
  bizModel?: string;
  eventType?: string;
  dateFrom?: string;
  dateTo?: string;
  page: number;
  size: number;
}

export interface EventOption {
  code: string;
  desc: string;
}

export interface EventMetadata {
  bizModels: EventOption[];
  eventTypes: EventOption[];
}
