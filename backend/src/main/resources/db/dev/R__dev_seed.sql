-- 开发环境种子数据：只由 dev profile 的 Flyway location 加载。
-- 固定主键 + INSERT IGNORE，重复启动不会重复插入。

INSERT IGNORE INTO tenant (id, tenant_code, tenant_name, status) VALUES
    (1, 'T001', '测试租户', 'ENABLED');

INSERT IGNORE INTO acct_book (id, tenant_id, book_code, book_name, target_system, status) VALUES
    (1, 1, 'MOCK001', '模拟账套', 'MOCK', 'ENABLED');

INSERT IGNORE INTO acct_account
    (id, tenant_id, acct_book_id, account_code, account_name, balance_direction) VALUES
    (1, 1, 1, '1001', '银行存款', 'DEBIT'),
    (2, 1, 1, '1002', '应收利息', 'DEBIT'),
    (3, 1, 1, '1122', '个人消费贷', 'DEBIT'),
    (4, 1, 1, '2001', '贷款', 'CREDIT'),
    (5, 1, 1, '2002', '利息收入', 'CREDIT');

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

-- 只有一条借方规则，用于验证平衡校验失败
INSERT IGNORE INTO vch_template
    (id, tenant_id, template_code, template_name, version, biz_model_code, event_type_code,
     acct_book_id, voucher_word, priority, summary_template, status, publish_time, publish_by) VALUES
    (2, 1, 'LOAN_UNBALANCED', '贷款不平衡示例', 1, 'LOAN', 'UNBALANCED',
     NULL, '记', 0, '不平衡示例', 'PUBLISHED', NOW(), 1);

INSERT IGNORE INTO vch_template_rule
    (id, tenant_id, template_id, rule_code, line_no, side, subject_source_type,
     account_code, amount_source_type, amount_item_code, skip_if_zero) VALUES
    (3, 1, 2, 'R1', 1, 'DEBIT', 'FIXED', '1001', 'ITEM', 'PRINCIPAL', 1);
