INSERT IGNORE INTO sys_role_permission (tenant_id, role_id, permission_code)
SELECT tenant_id, id, 'system:user:view'
FROM sys_role
WHERE role_code = 'TENANT_ADMIN';

INSERT IGNORE INTO sys_role_permission (tenant_id, role_id, permission_code)
SELECT tenant_id, id, 'system:role:view'
FROM sys_role
WHERE role_code = 'TENANT_ADMIN';
