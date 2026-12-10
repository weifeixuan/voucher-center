import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it } from 'vitest';
import RequireAuth from '@/shared/components/RequireAuth';
import { AuthProvider } from '@/shared/auth/AuthProvider';

describe('RequireAuth', () => {
  beforeEach(() => {
    sessionStorage.clear();
  });

  it('未登录访问受保护页面时跳转登录页', () => {
    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/vouchers']}>
          <Routes>
            <Route
              path="/vouchers"
              element={
                <RequireAuth>
                  <div>凭证页面</div>
                </RequireAuth>
              }
            />
            <Route path="/login" element={<div>登录页面</div>} />
          </Routes>
        </MemoryRouter>
      </AuthProvider>,
    );

    expect(screen.getByText('登录页面')).toBeInTheDocument();
  });
});
