import { Button, Layout, Menu, Skeleton, Space, Typography } from 'antd';
import { Suspense } from 'react';
import { Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '@/shared/auth/auth';

const { Header, Sider, Content } = Layout;

/** 菜单项。key 是页面路径，permission 是查看该页面需要的权限点 */
interface MenuItem {
  key: string;
  label: string;
  permission: string;
}

const MENU_GROUPS: { label: string; items: MenuItem[] }[] = [
  {
    label: '系统管理',
    items: [
      { key: '/tenants', label: '租户管理', permission: 'platform:tenant:manage' },
      { key: '/users', label: '用户管理', permission: 'system:user:view' },
      { key: '/roles', label: '角色管理', permission: 'system:role:view' },
    ],
  },
  {
    label: '基础配置',
    items: [
      { key: '/books', label: '账套管理', permission: 'book:view' },
      { key: '/accounts', label: '科目清单', permission: 'account:view' },
      { key: '/routes', label: '科目路由', permission: 'route:view' },
      { key: '/templates', label: '模板管理', permission: 'template:view' },
    ],
  },
  {
    label: '运行监控',
    items: [
      { key: '/events', label: '事件查询', permission: 'event:view' },
      { key: '/vouchers', label: '凭证查询', permission: 'voucher:view' },
      { key: '/push-tasks', label: '推送监控', permission: 'push:view' },
    ],
  },
];

/** 登录后的主布局：左侧菜单按权限显示，右侧是页面内容 */
export default function AppLayout() {
  const navigate = useNavigate();
  const location = useLocation();
  const { auth, signOut, hasPermission } = useAuth();

  const menuItems = MENU_GROUPS.map((group) => ({
    key: group.label,
    type: 'group' as const,
    label: group.label,
    children: group.items
      .filter((item) => hasPermission(item.permission))
      .map((item) => ({ key: item.key, label: item.label })),
  })).filter((group) => group.children.length > 0);

  const handleSignOut = () => {
    signOut();
    navigate('/login');
  };

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Sider width={220} theme="dark">
        <div style={{ color: '#fff', padding: '16px 24px', fontSize: 16, fontWeight: 600 }}>
          业务凭证中台
        </div>
        <Menu
          theme="dark"
          mode="inline"
          selectedKeys={[location.pathname]}
          items={menuItems}
          onClick={({ key }) => navigate(key)}
        />
      </Sider>
      <Layout>
        <Header
          style={{
            background: '#fff',
            padding: '0 24px',
            display: 'flex',
            justifyContent: 'flex-end',
          }}
        >
          <Space>
            <Typography.Text>{auth?.realName}</Typography.Text>
            <Button type="text" onClick={handleSignOut}>
              退出登录
            </Button>
          </Space>
        </Header>
        <Content
          style={{
            width: 'calc(100% - 48px)',
            maxWidth: 1600,
            margin: '24px auto',
            padding: 24,
            background: '#fff',
            minHeight: 360,
          }}
        >
          <Suspense fallback={<Skeleton active paragraph={{ rows: 6 }} />}>
            <Outlet />
          </Suspense>
        </Content>
      </Layout>
    </Layout>
  );
}
