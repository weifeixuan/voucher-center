-- 开发环境种子数据：只由 dev profile 的 Flyway location 加载。
-- 固定主键 + INSERT IGNORE，重复启动不会重复插入。

INSERT IGNORE INTO tenant (id, tenant_code, tenant_name, status) VALUES
    (1, 'T001', '测试租户', 'ENABLED');

INSERT IGNORE INTO sys_user
    (id, tenant_id, username, password_hash, real_name, user_type, status) VALUES
    (1, 1, 'tenant-admin', '$2a$10$Nk3TZnQrtMcEg7ZjMFSqduu3J/1IPUxsPnaCvsqmdroKYZqQ7wK26',
     '租户管理员', 'TENANT', 'ENABLED');

INSERT IGNORE INTO tenant (id, tenant_code, tenant_name, status) VALUES
    (999, 'PLATFORM', '平台租户', 'ENABLED');

INSERT IGNORE INTO sys_user
    (id, tenant_id, username, password_hash, real_name, user_type, status) VALUES
    (2, NULL, 'platform-admin', '$2a$10$Nk3TZnQrtMcEg7ZjMFSqduu3J/1IPUxsPnaCvsqmdroKYZqQ7wK26',
     '平台管理员', 'PLATFORM', 'ENABLED');

INSERT IGNORE INTO sys_role
    (id, tenant_id, role_code, role_name, remark, built_in) VALUES
    (1, 1, 'TENANT_ADMIN', '租户管理员', '内置租户管理员', 1);

INSERT IGNORE INTO sys_role
    (id, tenant_id, role_code, role_name, remark, built_in) VALUES
    (2, 999, 'PLATFORM_ADMIN', '平台管理员', '内置平台管理员', 1);

INSERT IGNORE INTO sys_user_role (tenant_id, user_id, role_id) VALUES
    (1, 1, 1);

INSERT IGNORE INTO sys_user_role (tenant_id, user_id, role_id) VALUES
    (999, 2, 2);

INSERT IGNORE INTO sys_role_permission
    (tenant_id, role_id, permission_code) VALUES
    (1, 1, 'system:user:manage'),
    (1, 1, 'system:user:view'),
    (1, 1, 'system:role:manage'),
    (1, 1, 'system:role:view'),
    (1, 1, 'event:view'),
    (1, 1, 'voucher:view'),
    (1, 1, 'book:view'),
    (1, 1, 'book:manage'),
    (1, 1, 'account:view'),
    (1, 1, 'account:manage'),
    (1, 1, 'route:view'),
    (1, 1, 'template:view'),
    (1, 1, 'template:manage'),
    (1, 1, 'template:publish'),
    (1, 1, 'push:view'),
    (1, 1, 'push:retry');

INSERT IGNORE INTO sys_role_permission
    (id, tenant_id, role_id, permission_code) VALUES
    (999, 999, 2, 'platform:tenant:manage');

INSERT IGNORE INTO acct_book (id, tenant_id, book_code, book_name, target_system, status) VALUES
    (1, 1, 'MOCK001', '模拟账套', 'MOCK', 'ENABLED');

INSERT IGNORE INTO acct_account
    (id, tenant_id, acct_book_id, account_code, account_name) VALUES
    (1, 1, 1, '1001', '银行存款'),
    (2, 1, 1, '1002', '应收利息'),
    (3, 1, 1, '1122', '个人消费贷'),
    (4, 1, 1, '2001', '贷款'),
    (5, 1, 1, '2002', '利息收入');

INSERT IGNORE INTO acct_account_route
    (id, tenant_id, acct_book_id, route_dim_code, dim_value_code, account_code) VALUES
    (1, 1, 1, 'PRODUCT', 'P01', '1122');

INSERT IGNORE INTO vch_template
    (id, tenant_id, template_code, template_name, version, biz_model_code, event_type_code,
     acct_book_id, voucher_word, priority, summary_template, status, publish_time, publish_by) VALUES
    (1, 1, 'LOAN_DISBURSED', '贷款放款', 1, 'LOAN', 'DISBURSED',
     NULL, '记', 0, '贷款放款', 'PUBLISHED', NOW(), 1);

INSERT IGNORE INTO vch_template_rule
    (id, tenant_id, template_id, rule_code, line_no, side, subject_source_type,
     account_code, amount_source_type, amount_item_code, skip_if_zero) VALUES
    (1, 1, 1, 'R1', 1, 'DEBIT', 'FIXED', '1001', 'ITEM', 'PRINCIPAL', 1),
    (2, 1, 1, 'R2', 2, 'CREDIT', 'FIXED', '2001', 'ITEM', 'PRINCIPAL', 1);

-- 标准还款模板：银行存款倒挤，贷款本金和利息收入分别贷记
INSERT IGNORE INTO vch_template
    (id, tenant_id, template_code, template_name, version, biz_model_code, event_type_code,
     acct_book_id, voucher_word, priority, summary_template, status, publish_time, publish_by) VALUES
    (2, 1, 'LOAN_REPAY', '贷款还款', 1, 'LOAN', 'REPAY',
     NULL, '记', 0, '贷款还款', 'PUBLISHED', NOW(), 1);

INSERT IGNORE INTO vch_template_rule
    (id, tenant_id, template_id, rule_code, line_no, side, subject_source_type,
     account_code, amount_source_type, amount_item_code, skip_if_zero) VALUES
    (3, 1, 2, 'R1', 1, 'DEBIT', 'FIXED', '1001', 'BALANCE', NULL, 1),
    (4, 1, 2, 'R2', 2, 'CREDIT', 'FIXED', '2001', 'ITEM', 'PRINCIPAL', 1),
    (5, 1, 2, 'R3', 3, 'CREDIT', 'FIXED', '2002', 'ITEM', 'INTEREST', 1);

-- 只有一条借方规则，用于回归验证“借贷不平衡”；不属于标准业务模板
INSERT IGNORE INTO vch_template
    (id, tenant_id, template_code, template_name, version, biz_model_code, event_type_code,
     acct_book_id, voucher_word, priority, summary_template, status, publish_time, publish_by) VALUES
    (3, 1, 'LOAN_UNBALANCED_FIXTURE', '贷款不平衡测试夹具', 1, 'LOAN', 'COMMENCED',
     NULL, '记', 0, '不平衡测试样例', 'PUBLISHED', NOW(), 1);

INSERT IGNORE INTO vch_template_rule
    (id, tenant_id, template_id, rule_code, line_no, side, subject_source_type,
     account_code, amount_source_type, amount_item_code, skip_if_zero) VALUES
    (6, 1, 3, 'R1', 1, 'DEBIT', 'FIXED', '1001', 'ITEM', 'PRINCIPAL', 1);
