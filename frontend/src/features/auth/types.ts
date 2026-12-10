export interface LoginResult {
  accessToken: string;
  userType: 'PLATFORM' | 'TENANT';
  realName: string;
  mustChangePassword: boolean;
  permissions: string[];
  tenantId: number | null;
}
