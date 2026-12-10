export interface Book {
  id: number;
  bookCode: string;
  bookName: string;
  targetSystem: string;
  targetSystemDesc: string;
  status: string;
}

export interface BookOption {
  code: string;
  desc: string;
}

export interface BookMetadata {
  targetSystems: BookOption[];
  books: BookOptionItem[];
}

export interface BookOptionItem {
  id: number;
  bookCode: string;
  bookName: string;
}

export interface Account {
  id: number;
  accountCode: string;
  accountName: string;
  parentCode: string | null;
  assistRequired: string | null;
}

export interface AccountRoute {
  id: number;
  routeDimCode: string;
  dimValueCode: string;
  accountCode: string;
}

export interface BookQuery {
  bookCode?: string;
  bookName?: string;
  targetSystem?: string;
  status?: string;
  page: number;
  size: number;
}

export interface AccountQuery {
  bookId: number;
  accountCode?: string;
  accountName?: string;
  page: number;
  size: number;
}

export interface RouteQuery {
  bookId: number;
  routeDimCode?: string;
  dimValueCode?: string;
  accountCode?: string;
  page: number;
  size: number;
}

export interface SaveBookInput {
  bookCode: string;
  bookName: string;
  targetSystem: string;
  status?: string;
}

export interface SaveAccountInput {
  accountCode: string;
  accountName: string;
  parentCode?: string | null;
  assistRequired?: string | null;
}

export interface SaveRouteInput {
  routeDimCode: string;
  dimValueCode: string;
  accountCode: string;
}

export interface TemplateListItem {
  id: number;
  templateCode: string;
  templateName: string;
  version: number;
  bizModelCode: string;
  bizModelDesc: string;
  eventTypeCode: string;
  eventTypeDesc: string;
  acctBookId: number | null;
  voucherWord: string;
  priority: number;
  summaryTemplate: string | null;
  status: string;
}

export interface TemplateRule {
  ruleCode: string;
  lineNo: number;
  side: string;
  subjectSourceType: string;
  accountCode: string | null;
  routeDimCode: string | null;
  amountSourceType: string;
  amountItemCode: string | null;
  ratio: number | null;
  fixedAmount: number | null;
  assistMapping: string | null;
  summaryTemplate: string | null;
  skipIfZero: boolean;
}

export interface TemplateDetail extends TemplateListItem {
  matchConditions: string | null;
  rules: TemplateRule[];
}

export interface TemplateQuery {
  templateCode?: string;
  templateName?: string;
  bizModelCode?: string;
  eventTypeCode?: string;
  acctBookId?: number;
  status?: string;
  page: number;
  size: number;
}

export interface SaveTemplateRuleInput {
  ruleCode: string;
  lineNo: number;
  side: string;
  subjectSourceType: string;
  accountCode?: string;
  routeDimCode?: string;
  amountSourceType: string;
  amountItemCode?: string;
  ratio?: number;
  fixedAmount?: number;
  assistMapping?: string;
  summaryTemplate?: string;
  skipIfZero?: boolean;
}

export interface SaveTemplateInput {
  templateCode: string;
  templateName: string;
  bizModelCode: string;
  eventTypeCode: string;
  acctBookId?: number;
  voucherWord: string;
  matchConditions?: string;
  priority?: number;
  summaryTemplate?: string;
  rules: SaveTemplateRuleInput[];
}

export interface TrialInput {
  bookId: number;
  bizDate: string;
  amounts: Record<string, number>;
  dimensions: { code: string; valueCode: string; valueName?: string }[];
}

export interface TrialEntry {
  lineNo: number;
  side: string;
  accountCode: string;
  accountName: string;
  amount: number;
  ruleCode: string;
  summary: string | null;
}

export interface TrialResult {
  status: string;
  totalDebit: number | null;
  totalCredit: number | null;
  entries: TrialEntry[];
  reason: string | null;
}
