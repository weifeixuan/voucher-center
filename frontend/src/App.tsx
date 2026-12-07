import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import AppLayout from '@/components/AppLayout';
import RequireAuth from '@/components/RequireAuth';
import LoginPage from '@/pages/Login';
import PlaceholderPage from '@/components/PlaceholderPage';

// 页面清单见《业务凭证中台_架构与方案设计》第 8 节
export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route
          path="/"
          element={
            <RequireAuth>
              <AppLayout />
            </RequireAuth>
          }
        >
          <Route index element={<Navigate to="/vouchers" replace />} />
          <Route path="tenants" element={<PlaceholderPage title="租户管理" />} />
          <Route path="users" element={<PlaceholderPage title="用户管理" />} />
          <Route path="roles" element={<PlaceholderPage title="角色管理" />} />
          <Route path="books" element={<PlaceholderPage title="账套管理" />} />
          <Route path="accounts" element={<PlaceholderPage title="科目清单" />} />
          <Route path="routes" element={<PlaceholderPage title="科目路由" />} />
          <Route path="templates" element={<PlaceholderPage title="模板管理" />} />
          <Route path="events" element={<PlaceholderPage title="事件查询" />} />
          <Route path="vouchers" element={<PlaceholderPage title="凭证查询" />} />
          <Route path="push-tasks" element={<PlaceholderPage title="推送监控" />} />
        </Route>
      </Routes>
    </BrowserRouter>
  );
}
