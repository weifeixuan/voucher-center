export interface PermissionOption {
  code: string;
  label: string;
  group: string;
}

export const PERMISSION_OPTIONS: PermissionOption[] = [
  { code: 'event:view', label: '查看事件', group: '运行监控' },
  { code: 'voucher:view', label: '查看凭证', group: '运行监控' },
  { code: 'push:view', label: '查看推送任务', group: '运行监控' },
  { code: 'push:retry', label: '重试推送任务', group: '运行监控' },
  { code: 'book:view', label: '查看账套', group: '基础配置' },
  { code: 'book:manage', label: '管理账套', group: '基础配置' },
  { code: 'account:view', label: '查看科目', group: '基础配置' },
  { code: 'account:manage', label: '管理科目与路由', group: '基础配置' },
  { code: 'route:view', label: '查看科目路由', group: '基础配置' },
  { code: 'template:view', label: '查看模板', group: '基础配置' },
  { code: 'template:manage', label: '管理模板', group: '基础配置' },
  { code: 'template:publish', label: '发布/停用模板', group: '基础配置' },
  { code: 'system:user:view', label: '查看用户', group: '系统管理' },
  { code: 'system:user:manage', label: '管理用户', group: '系统管理' },
  { code: 'system:role:view', label: '查看角色', group: '系统管理' },
  { code: 'system:role:manage', label: '管理角色', group: '系统管理' },
];
