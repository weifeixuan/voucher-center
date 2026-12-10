import { Navigate, Route, Routes } from 'react-router-dom';
import AppLayout from '@/shared/layout/AppLayout';
import RequireAuth from '@/shared/components/RequireAuth';
import RequirePermission from '@/shared/components/RequirePermission';
import LoginPage from '@/features/auth/pages/LoginPage';
import ChangePasswordPage from '@/features/auth/pages/ChangePasswordPage';
import EventListPage from '@/features/event/pages/EventListPage';
import EventDetailPage from '@/features/event/pages/EventDetailPage';
import VoucherListPage from '@/features/voucher/pages/VoucherListPage';
import VoucherDetailPage from '@/features/voucher/pages/VoucherDetailPage';
import PushTaskListPage from '@/features/push/pages/PushTaskListPage';
import ConfigPlaceholderPage from '@/features/config/pages/ConfigPlaceholderPage';
import TenantsPage from '@/features/system/pages/TenantsPage';
import UsersPage from '@/features/system/pages/UsersPage';
import RolesPage from '@/features/system/pages/RolesPage';
import BooksPage from '@/features/config/pages/BooksPage';
import AccountsPage from '@/features/config/pages/AccountsPage';
import RoutesPage from '@/features/config/pages/RoutesPage';
import { useAuth } from '@/shared/auth/auth';

function HomeRedirect() {
  const { auth } = useAuth();
  return <Navigate to={auth?.userType === 'PLATFORM' ? '/tenants' : '/events'} replace />;
}

export function AppRoutes() {
  return (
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
              <ConfigPlaceholderPage title="模板管理" />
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
  );
}
