import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it } from 'vitest';
import AppLayout from '@/shared/layout/AppLayout';
import { AuthProvider } from '@/shared/auth/AuthProvider';

describe('AppLayout', () => {
  beforeEach(() => {
    sessionStorage.setItem(
      'voucher-center.auth',
      JSON.stringify({
        token: 'token-1',
        userType: 'TENANT',
        realName: '租户管理员',
        mustChangePassword: false,
        permissions: ['event:view'],
        tenantId: 1,
      }),
    );
  });

  it('只显示有权限的菜单', () => {
    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/events']}>
          <Routes>
            <Route path="/" element={<AppLayout />}>
              <Route path="events" element={<div>事件页面</div>} />
            </Route>
          </Routes>
        </MemoryRouter>
      </AuthProvider>,
    );

    expect(screen.getByText('事件查询')).toBeInTheDocument();
    expect(screen.queryByText('账套管理')).not.toBeInTheDocument();
  });
});
