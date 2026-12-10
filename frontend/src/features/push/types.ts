export interface PushTask {
  id: number;
  voucherId: number;
  voucherNo: string;
  bookCode: string;
  status: string;
  attemptCount: number;
  nextRetryTime: string | null;
  extVoucherNo: string | null;
  extVoucherId: string | null;
  errorCode: string | null;
  errorMsg: string | null;
  lastAttemptTime: string | null;
  pushTime: string | null;
}

export interface PushTaskQuery {
  status?: string;
  bookCode?: string;
  voucherNo?: string;
  page: number;
  size: number;
}
