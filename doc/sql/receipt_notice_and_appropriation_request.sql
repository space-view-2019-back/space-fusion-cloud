-- =============================================================================
-- 库：space-fusion-biz-ops-new（PostgreSQL）
-- 对象：public.b_receipt_notice           到款通知单（收款节点）
--       public.b_appropriation_request    合同经费拨款请示（付款节点）
-- 依据：需求 V0.41 §4.5.1.4.2 / §4.5.1.4.3、F-CTR-16a、F-CTR-17
--
-- 说明：
--   1. 两张表为新增表，无历史数据与历史表，脚本为纯建表 + 索引 + 注释，可重复执行。
--   2. 本期不关联审批流程，故未包含流程/审批状态字段。
--   3. 主键使用应用侧雪花ID（对应实体 @TableId(type = IdType.ASSIGN_ID)），
--      不使用数据库序列。
--   4. 关联关系：
--        project_id          → b_projects.id（由合同标的带出，冗余）
--        contract_id         → b_contracts.id
--        contract_subject_id → r_contracts_subject.id
--        contract_node_id    → r_contracts_subject_nodes.id（合同节点，业务主关联）
--   5. 合同性质约束：
--        到款通知单        仅允许 contract_nature = 'RECEIVABLE'（项目收款合同）
--        合同经费拨款请示  仅允许 contract_nature = 'EXPENDITURE'（项目付款合同）
--      由 Service 层校验，数据库层不建跨表约束。
-- =============================================================================

BEGIN;

-- -----------------------------------------------------------------------------
-- ① 到款通知单（收款节点）
--    字段来源：需求 §4.5.1.4.2（到款金额 / 到款日期 / 付款单位 / 合同节点 / 到款描述）
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.b_receipt_notice
(
    id                  bigint        NOT NULL,
    project_id          bigint,
    contract_id         bigint        NOT NULL,
    contract_subject_id bigint,
    contract_node_id    bigint        NOT NULL,
    receipt_amount      numeric(18, 4) NOT NULL,
    receipt_date        date          NOT NULL,
    payer_unit          varchar(200)  NOT NULL,
    receipt_description varchar(1000),
    created_at          timestamp,
    created_by          bigint,
    updated_at          timestamp,
    updated_by          bigint,
    del_flag            integer       DEFAULT 0,
    CONSTRAINT pk_b_receipt_notice PRIMARY KEY (id)
);

COMMENT ON TABLE  public.b_receipt_notice                     IS '到款通知单（收款节点到款实绩，需求 §4.5.1.4.2）';
COMMENT ON COLUMN public.b_receipt_notice.project_id          IS '所属项目ID；由合同标的带出，冗余存储便于统计';
COMMENT ON COLUMN public.b_receipt_notice.contract_id         IS '合同ID；必填，必须为项目收款合同（contract_nature=RECEIVABLE）';
COMMENT ON COLUMN public.b_receipt_notice.contract_subject_id IS '合同标的ID；由合同节点带出';
COMMENT ON COLUMN public.b_receipt_notice.contract_node_id    IS '合同节点ID；必填，关联 r_contracts_subject_nodes.id';
COMMENT ON COLUMN public.b_receipt_notice.receipt_amount      IS '到款金额（万元）；必填，累计不得超过节点含税金额';
COMMENT ON COLUMN public.b_receipt_notice.receipt_date        IS '到款日期；必填，计入「今年已到款金额」口径';
COMMENT ON COLUMN public.b_receipt_notice.payer_unit          IS '付款单位；必填，默认带出合同对方单位，可修改';
COMMENT ON COLUMN public.b_receipt_notice.receipt_description IS '到款描述；非必填，最长1000字';
COMMENT ON COLUMN public.b_receipt_notice.del_flag            IS '删除标识：0-正常，1-删除';

CREATE INDEX IF NOT EXISTS idx_b_receipt_notice_contract
    ON public.b_receipt_notice (contract_id);
CREATE INDEX IF NOT EXISTS idx_b_receipt_notice_node
    ON public.b_receipt_notice (contract_node_id);
CREATE INDEX IF NOT EXISTS idx_b_receipt_notice_project
    ON public.b_receipt_notice (project_id);
CREATE INDEX IF NOT EXISTS idx_b_receipt_notice_date
    ON public.b_receipt_notice (receipt_date);

-- -----------------------------------------------------------------------------
-- ② 合同经费拨款请示（付款节点）
--    字段来源：需求 §4.5.1.4.3（本次拨款金额 / 发票类型及税率 / 税率 / 拨款描述）
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.b_appropriation_request
(
    id                        bigint        NOT NULL,
    project_id                bigint,
    contract_id               bigint        NOT NULL,
    contract_subject_id       bigint,
    contract_node_id          bigint        NOT NULL,
    appropriation_amount      numeric(18, 4) NOT NULL,
    invoice_type              varchar(100)  NOT NULL,
    tax_rate                  numeric(10, 4),
    appropriation_description varchar(1000),
    created_at                timestamp,
    created_by                bigint,
    updated_at                timestamp,
    updated_by                bigint,
    del_flag                  integer       DEFAULT 0,
    CONSTRAINT pk_b_appropriation_request PRIMARY KEY (id)
);

COMMENT ON TABLE  public.b_appropriation_request                           IS '合同经费拨款请示（付款节点付款实绩，需求 §4.5.1.4.3）';
COMMENT ON COLUMN public.b_appropriation_request.project_id                IS '所属项目ID；由合同标的带出，冗余存储便于统计';
COMMENT ON COLUMN public.b_appropriation_request.contract_id               IS '合同ID；必填，必须为项目付款合同（contract_nature=EXPENDITURE）';
COMMENT ON COLUMN public.b_appropriation_request.contract_subject_id       IS '合同标的ID；由合同节点带出';
COMMENT ON COLUMN public.b_appropriation_request.contract_node_id          IS '合同节点ID；必填，关联 r_contracts_subject_nodes.id';
COMMENT ON COLUMN public.b_appropriation_request.appropriation_amount      IS '本次拨款金额（万元）；必填，累计不得超过节点含税金额';
COMMENT ON COLUMN public.b_appropriation_request.invoice_type              IS '发票类型；必填，由字典维护，选定后联动税率';
COMMENT ON COLUMN public.b_appropriation_request.tax_rate                  IS '税率（%）；必填，默认取发票类型对应税率，可调整';
COMMENT ON COLUMN public.b_appropriation_request.appropriation_description IS '拨款描述；非必填，最长1000字';
COMMENT ON COLUMN public.b_appropriation_request.del_flag                  IS '删除标识：0-正常，1-删除';

CREATE INDEX IF NOT EXISTS idx_b_appropriation_request_contract
    ON public.b_appropriation_request (contract_id);
CREATE INDEX IF NOT EXISTS idx_b_appropriation_request_node
    ON public.b_appropriation_request (contract_node_id);
CREATE INDEX IF NOT EXISTS idx_b_appropriation_request_project
    ON public.b_appropriation_request (project_id);
CREATE INDEX IF NOT EXISTS idx_b_appropriation_request_created
    ON public.b_appropriation_request (created_at DESC);

COMMIT;
