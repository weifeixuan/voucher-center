-- =====================================================================
-- 业务凭证中台：数据库建表脚本（第 1 版）
-- 适用：MySQL 8.0.16 及以上（检查约束需要这个版本）
-- 存储引擎、字符集、排序规则不逐表声明，使用服务器默认值；本地由 docker-compose 指定为 InnoDB / utf8mb4 / utf8mb4_0900_ai_ci
-- 用法：作为 Flyway 的第一个版本脚本，放入 src/main/resources/db/migration/V1__init.sql
-- 依据：《业务凭证中台_业务模型与数据模型设计_v0.1》（14 张表）
--
-- 约定：
--   1. 所有表（tenant 除外）都有 tenant_id，由应用统一追加租户条件。
--   2. 公共字段：create_time、create_by、update_time、update_by、row_version。
--   3. 状态、类型等取值固定的字段用可读的英文编码（如 GENERATED、DEBIT），不用数字。
--   4. 不建外键。表之间的引用关系由应用保证，原因见脚本末尾的说明。
--   5. 金额统一 DECIMAL(20,2)，红字分录金额为负数；时间统一 DATETIME；布尔统一 TINYINT(1)，1 是 0 否。
--   6. 表不声明 ENGINE / CHARSET / COLLATE，依赖服务器默认值，由部署环境保证。
-- =====================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 1. tenant 租户
--    租户表本身不带 tenant_id。
-- ---------------------------------------------------------------------
CREATE TABLE tenant (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_code   VARCHAR(32)  NOT NULL COMMENT '租户编码，上游推送事件时使用',
    tenant_name   VARCHAR(100) NOT NULL COMMENT '租户名称',
    status        VARCHAR(20)  NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED 启用 / DISABLED 停用',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by     BIGINT       NULL COMMENT '创建人（用户 id）',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    update_by     BIGINT       NULL COMMENT '修改人（用户 id）',
    row_version   INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (id),
    UNIQUE KEY uk_tenant_code (tenant_code)
) COMMENT = '租户';

-- ---------------------------------------------------------------------
-- 2. acct_book 账套
--    账套编码直接使用下游系统（金蝶、用友）里的账套编码。
--    下游的接口地址和鉴权信息不在这张表里，放在应用程序配置文件中，按 book_code 对应。
-- ---------------------------------------------------------------------
CREATE TABLE acct_book (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_id      BIGINT       NOT NULL COMMENT '所属租户（tenant.id）',
    book_code      VARCHAR(64)  NOT NULL COMMENT '账套编码，即下游系统里的账套编码',
    book_name      VARCHAR(100) NOT NULL COMMENT '账套名称',
    target_system  VARCHAR(20)  NOT NULL COMMENT '下游平台：KINGDEE_K3 金蝶云星空 / YONYOU_NC 用友 NC / MOCK 模拟下游（仅开发和测试环境）',
    retry_policy   JSON         NULL COMMENT '推送重试策略，为空时用应用默认策略。示例：{"maxRetry": 5, "intervals": [60, 300, 1800]}（单位：秒）',
    status         VARCHAR(20)  NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED 启用 / DISABLED 停用',
    create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by      BIGINT       NULL COMMENT '创建人（用户 id）',
    update_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    update_by      BIGINT       NULL COMMENT '修改人（用户 id）',
    row_version    INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (id),
    UNIQUE KEY uk_tenant_book_code (tenant_id, book_code)
) COMMENT = '账套';

-- ---------------------------------------------------------------------
-- 3. acct_account 科目清单
--    一个账套的科目，即下游系统里的科目。从下游导入或手工录入。
-- ---------------------------------------------------------------------
CREATE TABLE acct_account (
    id                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_id         BIGINT       NOT NULL COMMENT '所属租户（tenant.id）',
    acct_book_id      BIGINT       NOT NULL COMMENT '所属账套（acct_book.id）',
    account_code      VARCHAR(64)  NOT NULL COMMENT '科目编码，即下游系统里的科目编码',
    account_name      VARCHAR(200) NOT NULL COMMENT '科目名称',
    parent_code       VARCHAR(64)  NULL COMMENT '上级科目编码，一级科目为空',
    balance_direction VARCHAR(10)  NOT NULL COMMENT '余额方向：DEBIT 借 / CREDIT 贷',
    assist_required   JSON         NULL COMMENT '该科目必填的辅助核算类型列表，推送前据此校验。示例：["CUSTOMER", "BRANCH"]',
    create_time       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by         BIGINT       NULL COMMENT '创建人（用户 id）',
    update_time       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    update_by         BIGINT       NULL COMMENT '修改人（用户 id）',
    row_version       INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (id),
    UNIQUE KEY uk_book_account_code (acct_book_id, account_code)
) COMMENT = '科目清单（下游系统的科目）';

-- ---------------------------------------------------------------------
-- 4. acct_account_route 科目路由
--    某个维度值对应哪个科目，例如产品 P01 对应“个人消费贷本金”。
-- ---------------------------------------------------------------------
CREATE TABLE acct_account_route (
    id              BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_id       BIGINT      NOT NULL COMMENT '所属租户（tenant.id）',
    acct_book_id    BIGINT      NOT NULL COMMENT '所属账套（acct_book.id）',
    route_dim_code  VARCHAR(32) NOT NULL COMMENT '按哪个维度路由，即维度编码，如 PRODUCT',
    dim_value_code  VARCHAR(64) NOT NULL COMMENT '维度值的编码，如 P01',
    account_code    VARCHAR(64) NOT NULL COMMENT '对应的科目编码',
    create_time     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by       BIGINT      NULL COMMENT '创建人（用户 id）',
    update_time     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    update_by       BIGINT      NULL COMMENT '修改人（用户 id）',
    row_version     INT         NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (id),
    UNIQUE KEY uk_book_dim_value (acct_book_id, route_dim_code, dim_value_code)
) COMMENT = '科目路由（维度值到科目的对应关系）';

-- ---------------------------------------------------------------------
-- 5. vch_template 凭证模板
--    模板按版本管理：template_code 相同、version 递增的是同一个模板的多个版本。
--    已发布（PUBLISHED）的版本不可修改；要改就复制出一个新版本的草稿。
-- ---------------------------------------------------------------------
CREATE TABLE vch_template (
    id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_id        BIGINT       NOT NULL COMMENT '所属租户（tenant.id）',
    template_code    VARCHAR(32)  NOT NULL COMMENT '模板编码',
    template_name    VARCHAR(100) NOT NULL COMMENT '模板名称',
    version          INT          NOT NULL COMMENT '版本号，从 1 开始',
    biz_model_code   VARCHAR(32)  NOT NULL COMMENT '绑定的业务模型编码，如 LOAN',
    event_type_code  VARCHAR(32)  NOT NULL COMMENT '绑定的事件类型编码，如 DISBURSED',
    acct_book_id     BIGINT       NULL COMMENT '适用的账套（acct_book.id）；为空表示适用该租户下所有账套',
    voucher_word     VARCHAR(10)  NOT NULL COMMENT '凭证字：记 / 收 / 付 / 转',
    match_conditions JSON         NULL COMMENT '匹配条件，为空表示只要事件类型相同就匹配。示例：[{"code": "PRODUCT", "values": ["P01", "P02"]}, {"code": "BRANCH", "values": ["SH01"]}]',
    priority         INT          NOT NULL DEFAULT 0 COMMENT '优先级，数值大者优先',
    summary_template VARCHAR(200) NULL COMMENT '凭证头摘要模板',
    status           VARCHAR(20)  NOT NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT 草稿 / PUBLISHED 已发布 / DISABLED 已停用',
    publish_time     DATETIME     NULL COMMENT '发布时间',
    publish_by       BIGINT       NULL COMMENT '发布人（用户 id）',
    create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by        BIGINT       NULL COMMENT '创建人（用户 id）',
    update_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    update_by        BIGINT       NULL COMMENT '修改人（用户 id）',
    row_version      INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (id),
    UNIQUE KEY uk_tenant_template_version (tenant_id, template_code, version),
    KEY idx_tenant_match (tenant_id, biz_model_code, event_type_code, status)
) COMMENT = '凭证模板';

-- ---------------------------------------------------------------------
-- 6. vch_template_rule 分录规则
--    模板中的一行，定义一条分录的借贷方向、科目、金额和辅助核算。
--    每个模板最多一条 BALANCE 规则；借、贷两侧各至少一条非 BALANCE 规则（由应用校验）。
-- ---------------------------------------------------------------------
CREATE TABLE vch_template_rule (
    id                  BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_id           BIGINT        NOT NULL COMMENT '所属租户（tenant.id）',
    template_id         BIGINT        NOT NULL COMMENT '所属模板（vch_template.id）',
    rule_code           VARCHAR(32)   NOT NULL COMMENT '规则编码，在一个模板内唯一',
    line_no             INT           NOT NULL COMMENT '行序，从 1 开始',
    side                VARCHAR(10)   NOT NULL COMMENT '借贷方向：DEBIT 借 / CREDIT 贷',
    subject_source_type VARCHAR(10)   NOT NULL COMMENT '科目来源：FIXED 固定科目 / ROUTE 按维度路由',
    account_code        VARCHAR(64)   NULL COMMENT '固定科目编码（subject_source_type = FIXED 时必填）',
    route_dim_code      VARCHAR(32)   NULL COMMENT '路由所用的维度编码（subject_source_type = ROUTE 时必填）',
    amount_source_type  VARCHAR(10)   NOT NULL COMMENT '金额来源：ITEM 直取金额项 / RATIO 金额项乘比例 / BALANCE 平衡项 / FIXED 固定值',
    amount_item_code    VARCHAR(32)   NULL COMMENT '金额项编码（amount_source_type 为 ITEM、RATIO 时必填）',
    ratio               DECIMAL(20, 8) NULL COMMENT '比例（amount_source_type = RATIO 时必填），如 0.06 表示 6%',
    fixed_amount        DECIMAL(20, 2) NULL COMMENT '固定金额（amount_source_type = FIXED 时必填）',
    assist_mapping      JSON          NULL COMMENT '辅助核算映射：辅助核算类型到维度编码的对应。示例：{"CUSTOMER": "CUSTOMER", "BRANCH": "BRANCH"}',
    summary_template    VARCHAR(200)  NULL COMMENT '分录摘要模板',
    skip_if_zero        TINYINT(1)    NOT NULL DEFAULT 1 COMMENT '金额为 0 时是否跳过这条分录：1 是 / 0 否',
    create_time         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by           BIGINT        NULL COMMENT '创建人（用户 id）',
    update_time         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    update_by           BIGINT        NULL COMMENT '修改人（用户 id）',
    row_version         INT           NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (id),
    UNIQUE KEY uk_template_rule_code (template_id, rule_code),
    UNIQUE KEY uk_template_line_no (template_id, line_no),
    CONSTRAINT chk_rule_side CHECK (side IN ('DEBIT', 'CREDIT')),
    CONSTRAINT chk_rule_subject_type CHECK (subject_source_type IN ('FIXED', 'ROUTE')),
    CONSTRAINT chk_rule_amount_type CHECK (amount_source_type IN ('ITEM', 'RATIO', 'BALANCE', 'FIXED'))
) COMMENT = '分录规则';

-- ---------------------------------------------------------------------
-- 7. biz_event 业务事件
--    上游推送过来的一条事实记录，是凭证的唯一来源。
--    重复推送时，(tenant_id, source_system, source_event_no) 相同即为同一事件。
-- ---------------------------------------------------------------------
CREATE TABLE biz_event (
    id                 BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_id          BIGINT        NOT NULL COMMENT '所属租户（tenant.id）',
    source_system      VARCHAR(32)   NOT NULL COMMENT '来源系统标识，如 loan-core',
    source_event_no    VARCHAR(64)   NOT NULL COMMENT '来源事件编号，由上游保证唯一',
    biz_model_code     VARCHAR(32)   NOT NULL COMMENT '业务模型编码，如 LOAN',
    event_type_code    VARCHAR(32)   NOT NULL COMMENT '事件类型编码，如 DISBURSED',
    acct_book_id       BIGINT        NOT NULL COMMENT '账套（acct_book.id）',
    ref_event_id       BIGINT        NULL COMMENT '冲销事件引用的原事件（biz_event.id）；非冲销事件为空',
    doc_type           VARCHAR(50)   NULL COMMENT '业务单据类型',
    doc_no             VARCHAR(64)   NULL COMMENT '业务单据号',
    biz_date           DATE          NOT NULL COMMENT '业务发生日',
    amounts_json       JSON          NOT NULL COMMENT '金额项列表。示例：[{"item": "PRINCIPAL", "amount": 100000.00}]',
    dims_json          JSON          NULL COMMENT '维度列表。示例：[{"code": "CUSTOMER", "valueCode": "C001", "valueName": "张三"}]',
    status             VARCHAR(20)   NOT NULL COMMENT '状态：RECEIVED 已接收 / MATCHED 已匹配 / GENERATED 已生成 / NOT_MATCHED 未匹配 / FAILED 生成失败 / REVERSED 已冲销',
    matched_template_id BIGINT       NULL COMMENT '命中的模板（vch_template.id）',
    error_msg          VARCHAR(1000) NULL COMMENT '未匹配或生成失败的原因',
    raw_payload        MEDIUMTEXT    NULL COMMENT '上游发来的原始报文，用于排障和重跑',
    receive_time       DATETIME      NOT NULL COMMENT '接收时间',
    create_time        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by          BIGINT        NULL COMMENT '创建人（用户 id）；上游推送的事件为空',
    update_time        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    update_by          BIGINT        NULL COMMENT '修改人（用户 id）',
    row_version        INT           NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (id),
    UNIQUE KEY uk_tenant_source_event (tenant_id, source_system, source_event_no),
    UNIQUE KEY uk_tenant_ref_event (tenant_id, ref_event_id),
    KEY idx_tenant_status_time (tenant_id, status, receive_time),
    KEY idx_tenant_doc_no (tenant_id, doc_no)
) COMMENT = '业务事件';

-- ---------------------------------------------------------------------
-- 8. vch 凭证
--    金额在生成时固化，已推送的凭证不可修改，只能冲销。
-- ---------------------------------------------------------------------
CREATE TABLE vch (
    id                     BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_id              BIGINT        NOT NULL COMMENT '所属租户（tenant.id）',
    acct_book_id           BIGINT        NOT NULL COMMENT '账套（acct_book.id）',
    event_id               BIGINT        NOT NULL COMMENT '来源事件（biz_event.id）',
    template_id            BIGINT        NOT NULL COMMENT '依据的模板（vch_template.id）',
    template_version       INT           NOT NULL COMMENT '依据的模板版本号（快照）',
    source_type            VARCHAR(10)   NOT NULL COMMENT '凭证来源：AUTO 业务事件自动生成 / REVERSAL 人工红冲（预留）/ MANUAL 页面录入（预留）',
    voucher_no             VARCHAR(32)   NOT NULL COMMENT '内部凭证号，租户内按账套、按月编号，允许跳号',
    voucher_word           VARCHAR(10)   NOT NULL COMMENT '凭证字：记 / 收 / 付 / 转',
    posting_date           DATE          NOT NULL COMMENT '记账日期',
    total_debit            DECIMAL(20, 2) NOT NULL COMMENT '借方合计',
    total_credit           DECIMAL(20, 2) NOT NULL COMMENT '贷方合计',
    entry_count            INT           NOT NULL COMMENT '分录条数',
    status                 VARCHAR(20)   NOT NULL COMMENT '状态：GENERATED 已生成 / PUSHING 推送中 / PUSHED 已推送 / PUSH_FAILED 推送失败 / VOIDED 已作废 / REVERSED 已冲销；预留：DRAFT 草稿 / PENDING_AUDIT 待复核 / AUDITED 已复核',
    summary                VARCHAR(200)  NULL COMMENT '凭证头摘要',
    maker                  VARCHAR(50)   NULL COMMENT '制单人',
    auditor                VARCHAR(50)   NULL COMMENT '复核人（仅人工红冲、页面录入的凭证使用）',
    audit_time             DATETIME      NULL COMMENT '复核时间（仅人工红冲、页面录入的凭证使用）',
    is_reversal            TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '是否红字凭证：1 是 / 0 否',
    reversal_of_voucher_id BIGINT        NULL COMMENT '冲销的原凭证（vch.id）；非红字凭证为空',
    error_msg              VARCHAR(1000) NULL COMMENT '异常信息',
    create_time            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by              BIGINT        NULL COMMENT '创建人（用户 id）；自动生成的凭证为空',
    update_time            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    update_by              BIGINT        NULL COMMENT '修改人（用户 id）',
    row_version            INT           NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (id),
    UNIQUE KEY uk_tenant_voucher_no (tenant_id, voucher_no),
    UNIQUE KEY uk_event_book (event_id, acct_book_id),
    KEY idx_book_status_date (acct_book_id, status, posting_date),
    CONSTRAINT chk_vch_balance CHECK (total_debit = total_credit)
) COMMENT = '凭证';

-- ---------------------------------------------------------------------
-- 9. vch_entry 凭证分录
--    一行一条分录。红字分录金额为负数，其余为正数；方向由 side 决定。
-- ---------------------------------------------------------------------
CREATE TABLE vch_entry (
    id           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_id    BIGINT        NOT NULL COMMENT '所属租户（tenant.id）',
    voucher_id   BIGINT        NOT NULL COMMENT '所属凭证（vch.id）',
    line_no      INT           NOT NULL COMMENT '行号，从 1 开始',
    summary      VARCHAR(200)  NULL COMMENT '摘要',
    account_code VARCHAR(64)   NOT NULL COMMENT '科目编码（生成时固化）',
    account_name VARCHAR(200)  NOT NULL COMMENT '科目名称（生成时固化）',
    side         VARCHAR(10)   NOT NULL COMMENT '借贷方向：DEBIT 借 / CREDIT 贷',
    amount       DECIMAL(20, 2) NOT NULL COMMENT '金额，红字为负数，其余为正数；方向由 side 决定',
    assist_json  JSON          NULL COMMENT '辅助核算。示例：[{"type": "CUSTOMER", "code": "C001", "name": "张三"}]',
    rule_code    VARCHAR(32)   NULL COMMENT '生成该行所用的分录规则编码（vch_template_rule.rule_code）',
    tax_rate     DECIMAL(9, 4) NULL COMMENT '税率（可空），下游的税类科目需要时填写',
    tax_amount   DECIMAL(20, 2) NULL COMMENT '税额（可空）',
    create_time  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by    BIGINT        NULL COMMENT '创建人（用户 id）',
    update_time  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    update_by    BIGINT        NULL COMMENT '修改人（用户 id）',
    row_version  INT           NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (id),
    UNIQUE KEY uk_voucher_line (voucher_id, line_no),
    CONSTRAINT chk_entry_side CHECK (side IN ('DEBIT', 'CREDIT'))
) COMMENT = '凭证分录';

-- ---------------------------------------------------------------------
-- 10. push_task 推送任务
--     一张凭证对应一个推送任务。只保留最近一次尝试的请求和响应。
--     request_no 在重试时保持不变，下游用它识别重复请求。
-- ---------------------------------------------------------------------
CREATE TABLE push_task (
    id                BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_id         BIGINT        NOT NULL COMMENT '所属租户（tenant.id）',
    voucher_id        BIGINT        NOT NULL COMMENT '要推送的凭证（vch.id）',
    request_no        VARCHAR(64)   NOT NULL COMMENT '提交给下游的请求编号，重试时保持不变',
    status            VARCHAR(20)   NOT NULL COMMENT '状态：PENDING 待推送 / PUSHING 推送中 / SUCCESS 成功 / FAILED 失败 / CANCELED 已取消',
    attempt_count     INT           NOT NULL DEFAULT 0 COMMENT '已尝试次数',
    next_retry_time   DATETIME      NULL COMMENT '下次重试时间；待推送且此时间为空或已到时才会被领取',
    request_payload   MEDIUMTEXT    NULL COMMENT '最近一次尝试发送给下游的请求报文',
    response_payload  MEDIUMTEXT    NULL COMMENT '最近一次尝试下游返回的响应报文',
    http_status       INT           NULL COMMENT '最近一次尝试的 HTTP 状态码',
    ext_voucher_no    VARCHAR(64)   NULL COMMENT '下游返回的凭证号',
    ext_voucher_id    VARCHAR(64)   NULL COMMENT '下游返回的凭证标识',
    error_code        VARCHAR(64)   NULL COMMENT '最近一次失败的错误码',
    error_msg         VARCHAR(1000) NULL COMMENT '最近一次失败的错误信息',
    last_attempt_time DATETIME      NULL COMMENT '最近一次尝试的时间',
    push_time         DATETIME      NULL COMMENT '推送成功的时间',
    create_time       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by         BIGINT        NULL COMMENT '创建人（用户 id）；自动创建的任务为空',
    update_time       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    update_by         BIGINT        NULL COMMENT '修改人（用户 id）',
    row_version       INT           NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (id),
    UNIQUE KEY uk_voucher (voucher_id),
    KEY idx_status_retry (status, next_retry_time)
) COMMENT = '推送任务';

-- ---------------------------------------------------------------------
-- 11. sys_user 用户
--     username 在全部租户范围内唯一。平台管理员（user_type = PLATFORM）的 tenant_id 为空。
-- ---------------------------------------------------------------------
CREATE TABLE sys_user (
    id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_id        BIGINT       NULL COMMENT '所属租户（tenant.id）；平台管理员为空',
    username         VARCHAR(64)  NOT NULL COMMENT '登录账号，在全部租户范围内唯一',
    password_hash    VARCHAR(100) NOT NULL COMMENT '密码的 BCrypt 哈希值，不保存明文',
    real_name        VARCHAR(50)  NOT NULL COMMENT '姓名',
    user_type        VARCHAR(20)  NOT NULL COMMENT '用户类型：PLATFORM 平台管理员 / TENANT 租户用户',
    status           VARCHAR(20)  NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED 启用 / DISABLED 停用',
    login_fail_count INT          NOT NULL DEFAULT 0 COMMENT '连续登录失败次数，登录成功后清零',
    lock_end_time    DATETIME     NULL COMMENT '锁定截止时间；为空或已过期表示未锁定',
    must_change_pwd  TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否必须修改密码：1 是 / 0 否。新建账号和重置密码后为 1',
    last_login_time  DATETIME     NULL COMMENT '上次登录时间',
    create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by        BIGINT       NULL COMMENT '创建人（用户 id）',
    update_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    update_by        BIGINT       NULL COMMENT '修改人（用户 id）',
    row_version      INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    KEY idx_tenant (tenant_id)
) COMMENT = '用户';

-- ---------------------------------------------------------------------
-- 12. sys_role 角色
--     每个租户开通时自动创建一个内置角色“租户管理员”（built_in = 1）。
-- ---------------------------------------------------------------------
CREATE TABLE sys_role (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_id   BIGINT       NOT NULL COMMENT '所属租户（tenant.id）',
    role_code   VARCHAR(32)  NOT NULL COMMENT '角色编码',
    role_name   VARCHAR(50)  NOT NULL COMMENT '角色名称',
    remark      VARCHAR(200) NULL COMMENT '备注',
    built_in    TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否内置角色：1 是（不可删除、不可修改权限）/ 0 否',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by   BIGINT       NULL COMMENT '创建人（用户 id）',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    update_by   BIGINT       NULL COMMENT '修改人（用户 id）',
    row_version INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (id),
    UNIQUE KEY uk_tenant_role_code (tenant_id, role_code)
) COMMENT = '角色';

-- ---------------------------------------------------------------------
-- 13. sys_user_role 用户与角色的对应关系
-- ---------------------------------------------------------------------
CREATE TABLE sys_user_role (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_id   BIGINT   NOT NULL COMMENT '所属租户（tenant.id）',
    user_id     BIGINT   NOT NULL COMMENT '用户（sys_user.id）',
    role_id     BIGINT   NOT NULL COMMENT '角色（sys_role.id）',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by   BIGINT   NULL COMMENT '创建人（用户 id）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_role (user_id, role_id)
) COMMENT = '用户与角色的对应关系';

-- ---------------------------------------------------------------------
-- 14. sys_role_permission 角色拥有的权限点
--     权限点由代码定义，例如 template:publish、event:rerun、push:retry。
-- ---------------------------------------------------------------------
CREATE TABLE sys_role_permission (
    id              BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_id       BIGINT      NOT NULL COMMENT '所属租户（tenant.id）',
    role_id         BIGINT      NOT NULL COMMENT '角色（sys_role.id）',
    permission_code VARCHAR(50) NOT NULL COMMENT '权限点编码，如 template:publish',
    create_time     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by       BIGINT      NULL COMMENT '创建人（用户 id）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_permission (role_id, permission_code)
) COMMENT = '角色拥有的权限点';

-- =====================================================================
-- 说明
--
-- 1. 没有建外键。
--    事件、凭证、分录三张表的数据量大，以后可能按租户或月份分区，而 MySQL 的分区表
--    不支持外键。为了让所有表的风格一致，统一不建外键，表之间的引用关系由应用保证。
--
-- 2. 没有做分区。
--    按日均数万张凭证估算，第一版不需要分区。数据量增长后，再为 biz_event、vch、
--    vch_entry 三张表增加分区，不需要改动表结构以外的内容。
--
-- 3. 推送任务的领取要跨租户。
--    push_task 表带 tenant_id，但定时任务是跨租户领取任务的。领取任务的 SQL 需要跳过
--    自动追加租户条件的处理，这一点在应用里单独处理。
--
-- 4. 初始数据不在本脚本里。
--    平台管理员账号的创建方式另行确定，见交付说明。
-- =====================================================================
