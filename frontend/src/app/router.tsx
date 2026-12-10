import { Spin } from 'antd';
import { lazy, Suspense } from 'react';
import { Navigate, Route, Routes } from 'react-router-dom';
import AppLayout from '@/shared/layout/AppLayout';
import RequireAuth from '@/shared/components/RequireAuth';
import RequirePermission from '@/shared/components/RequirePermission';
import { useAuth } from '@/shared/auth/auth';

const LoginPage = lazy(() => import('@/features/auth/pages/LoginPage'));
const ChangePasswordPage = lazy(() => import('@/features/auth/pages/ChangePasswordPage'));
const EventListPage = lazy(() => import('@/features/event/pages/EventListPage'));
const EventDetailPage = lazy(() => import('@/features/event/pages/EventDetailPage'));
const VoucherListPage = lazy(() => import('@/features/voucher/pages/VoucherListPage'));
const VoucherDetailPage = lazy(() => import('@/features/voucher/pages/VoucherDetailPage'));
const PushTaskListPage = lazy(() => import('@/features/push/pages/PushTaskListPage'));
const TenantsPage = lazy(() => import('@/features/system/pages/TenantsPage'));
const UsersPage = lazy(() => import('@/features/system/pages/UsersPage'));
const RolesPage = lazy(() => import('@/features/system/pages/RolesPage'));
const BooksPage = lazy(() => import('@/features/config/pages/BooksPage'));
const AccountsPage = lazy(() => import('@/features/config/pages/AccountsPage'));
const RoutesPage = lazy(() => import('@/features/config/pages/RoutesPage'));
const TemplatesPage = lazy(() => import('@/features/config/pages/TemplatesPage'));

function HomeRedirect() {
  const { auth } = useAuth();
  return <Navigate to={auth?.userType === 'PLATFORM' ? '/tenants' : '/events'} replace />;
}

export function AppRoutes() {
  return (
    <Suspense
      fallback={
        <div style={{ padding: 48, textAlign: 'center' }}>
          <Spin />
        </div>
      }
    >
      <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route
        path="/change-password"
        element={
          <RequireAuth>
            <ChangePasswordPage />
          </RequireAuth>
        }
      />
      <Route
        path="/"
        element={
          <RequireAuth>
            <AppLayout />
          </RequireAuth>
        }
      >
        <Route index element={<HomeRedirect />} />
        <Route
          path="tenants"
          element={
            <RequirePermission permission="platform:tenant:manage">
              <TenantsPage />
            </RequirePermission>
          }
        />
        <Route
          path="users"
          element={
            <RequirePermission permission="system:user:view">
              <UsersPage />
            </RequirePermission>
          }
        />
        <Route
          path="roles"
          element={
            <RequirePermission permission="system:role:view">
              <RolesPage />
            </RequirePermission>
          }
        />
        <Route
          path="books"
          element={
            <RequirePermission permission="book:view">
              <BooksPage />
            </RequirePermission>
          }
        />
        <Route
          path="accounts"
          element={
            <RequirePermission permission="account:view">
              <AccountsPage />
            </RequirePermission>
          }
        />
        <Route
          path="routes"
          element={
            <RequirePermission permission="route:view">
              <RoutesPage />
            </RequirePermission>
          }
        />
        <Route
          path="templates"
          element={
            <RequirePermission permission="template:view">
              <TemplatesPage />
            </RequirePermission>
          }
        />
        <Route
          path="events"
          element={
            <RequirePermission permission="event:view">
              <EventListPage />
            </RequirePermission>
          }
        />
        <Route
          path="events/:id"
          element={
            <RequirePermission permission="event:view">
              <EventDetailPage />
            </RequirePermission>
          }
        />
        <Route
          path="vouchers"
          element={
            <RequirePermission permission="voucher:view">
              <VoucherListPage />
            </RequirePermission>
          }
        />
        <Route
          path="vouchers/:id"
          element={
            <RequirePermission permission="voucher:view">
              <VoucherDetailPage />
            </RequirePermission>
          }
        />
        <Route
          path="push-tasks"
          element={
            <RequirePermission permission="push:view">
              <PushTaskListPage />
            </RequirePermission>
          }
        />
      </Route>
      </Routes>
    </Suspense>
  );
}
