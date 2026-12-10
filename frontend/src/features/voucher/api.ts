import { request } from '@/shared/api/client';
import type { PageResult } from '@/shared/api/types';
import type {
  VoucherDetail,
  VoucherListItem,
  VoucherQuery,
} from '@/features/voucher/types';

export function listVouchers(query: VoucherQuery): Promise<PageResult<VoucherListItem>> {
  return request<PageResult<VoucherListItem>>('/vouchers', { query: { ...query } });
}

export function getVoucher(id: number): Promise<VoucherDetail> {
  return request<VoucherDetail>(`/vouchers/${id}`);
}
