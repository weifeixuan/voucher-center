export interface VoucherListItem {
  id: number;
  voucherNo: string;
  bookCode: string;
  voucherWord: string;
  postingDate: string;
  totalDebit: number;
  totalCredit: number;
  entryCount: number;
  status: string;
  summary: string | null;
  reversal: boolean;
  pushStatus: string | null;
  extVoucherNo: string | null;
  errorMsg: string | null;
  createTime: string;
}

export interface VoucherDetail extends VoucherListItem {
  eventId: number;
  templateId: number;
  sourceType: string;
  maker: string | null;
  entries: {
    lineNo: number;
    summary: string | null;
    accountCode: string;
    accountName: string;
    side: string;
    amount: number;
    ruleCode: string | null;
    assists: { type: string; code: string; name: string }[];
  }[];
  pushAttemptCount: number | null;
  pushErrorMsg: string | null;
  pushTime: string | null;
  updateTime: string;
}

export interface VoucherQuery {
  bookCode?: string;
  voucherNo?: string;
  status?: string;
  postingDateFrom?: string;
  postingDateTo?: string;
  page: number;
  size: number;
}
