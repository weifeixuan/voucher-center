/** 把金额格式化成带千分位的字符串，保留两位小数，例如 1234567.89 → 1,234,567.89 */
export function formatAmount(amount: number | null | undefined): string {
  if (amount === null || amount === undefined || Number.isNaN(amount)) {
    return '-';
  }
  return amount.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

/** 把后端时间格式化成 YYYY-MM-DD HH:mm */
export function formatDateTime(value: string | null | undefined): string {
  if (value === null || value === undefined || value === '') {
    return '-';
  }
  return value.replace('T', ' ').slice(0, 16);
}
