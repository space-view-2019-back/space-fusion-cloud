-- =============================================================================
-- 库：space-fusion-biz-ops-new（PostgreSQL）
-- 对象：public.b_contract_node_receipt   节点收款单（收款节点收款统一单据）
-- 依据：需求 V0.41 §4.5.1.4 / F-CTR-13、F-CTR-16a、R30
--
-- 说明：
--   1. 本表为收款侧**统一收款单据**，两个入口共用，结果一致（确认后节点置为完成状态）：
--        ① source_type = 'MARKET'         —— 市场部直接登记（原「到款通知单」入口，保存即完成节点）
--        ② source_type = 'LEADER_REQUEST' —— 负责人发起请款 + 上传请款凭证 → 市场部确认收款
--   2. 本期不关联审批流程，故未包含流程/审批状态字段；确认收款直接生效。
--   3. 主键使用应用侧雪花ID（对应实体 @TableId(type = IdType.ASSIGN_ID)），
--      不使用数据库序列。
--   4. 关联关系：
--        project_id          → b_projects.id（由合同标的带出，冗余）
--        contract_id         → b_contracts.id
--        contract_subject_id → r_contracts_subject.id
--        contract_node_id    → r_contracts_subject_nodes.id（合同节点，业务主关联）
--   5. 合同性质约束：仅允许 contract_nature = 'RECEIVABLE'（项目收款合同），
--      由 Service 层校验，数据库层不建跨表约束。
--   6. 「已到款金额」口径：仅统计 confirm_status = 'CONFIRMED' 的单据；
--      节点的累计已收款金额同样按已确认单据合计，两个入口混用不会互相覆盖。
--   7. 旧表 b_receipt_notice（到款通知单）数据迁移见
--      doc/sql/migrate_receipt_notice_to_node_receipt.sql。
-- =============================================================================

BEGIN;

CREATE TABLE IF NOT EXISTS public.b_contract_node_receipt
(
    id                      bigint        NOT NULL,
    project_id              bigint,
    contract_id             bigint        NOT NULL,
    contract_subject_id     bigint,
    contract_node_id        bigint        NOT NULL,
    source_type             varchar(20)   NOT NULL DEFAULT 'LEADER_REQUEST',
    receipt_amount          numeric(18, 4) NOT NULL,
    receipt_date            date          NOT NULL,
    payer_unit              varchar(200)  NOT NULL,
    receipt_description     varchar(1000),
    initiate_attachment_info varchar,
    confirm_status          varchar(20)   NOT NULL DEFAULT 'PENDING_CONFIRM',
    confirm_user_id         bigint,
    confirm_time            timestamp,
    confirm_attachment_info varchar,
    created_at              timestamp,
    created_by              bigint,
    updated_at              timestamp,
    updated_by              bigint,
    del_flag                integer       DEFAULT 0,
    CONSTRAINT pk_b_contract_node_receipt PRIMARY KEY (id)
);

COMMENT ON TABLE  public.b_contract_node_receipt                               IS '节点收款单（收款侧统一收款单据：市场部登记 / 负责人请款+确认，需求 §4.5.1.4 / F-CTR-13、F-CTR-16a）';
COMMENT ON COLUMN public.b_contract_node_receipt.project_id                    IS '所属项目ID；由合同标的带出，冗余存储便于统计';
COMMENT ON COLUMN public.b_contract_node_receipt.contract_id                   IS '合同ID；必填，必须为项目收款合同（contract_nature=RECEIVABLE）';
COMMENT ON COLUMN public.b_contract_node_receipt.contract_subject_id           IS '合同标的ID；由合同节点带出';
COMMENT ON COLUMN public.b_contract_node_receipt.contract_node_id              IS '合同节点ID；必填，关联 r_contracts_subject_nodes.id';
COMMENT ON COLUMN public.b_contract_node_receipt.source_type                   IS '来源：MARKET-市场部直接登记（原到款通知单入口，保存即已确认）；LEADER_REQUEST-负责人发起请款，需市场部确认';
COMMENT ON COLUMN public.b_contract_node_receipt.receipt_amount                IS '收款金额（万元）；必填，同一节点累计（含待确认）不得超过节点含税金额';
COMMENT ON COLUMN public.b_contract_node_receipt.receipt_date                  IS '收款日期；必填';
COMMENT ON COLUMN public.b_contract_node_receipt.payer_unit                    IS '付款单位；必填，默认带出合同对方单位，可修改';
COMMENT ON COLUMN public.b_contract_node_receipt.receipt_description           IS '收款描述；非必填，最长1000字';
COMMENT ON COLUMN public.b_contract_node_receipt.initiate_attachment_info      IS '发起附件（JSON 数组，元素含 fileName/fileUrl/fileSize）；LEADER_REQUEST 发起时必填（负责人请款凭证）';
COMMENT ON COLUMN public.b_contract_node_receipt.confirm_status                IS '确认状态：PENDING_CONFIRM-待确认，CONFIRMED-已确认（已确认单据计入已到款金额，确认后节点置为完成状态）';
COMMENT ON COLUMN public.b_contract_node_receipt.confirm_user_id               IS '确认人ID；MARKET 来源为登记人，LEADER_REQUEST 来源为确认人';
COMMENT ON COLUMN public.b_contract_node_receipt.confirm_time                  IS '确认时间；MARKET 来源为登记时间，LEADER_REQUEST 来源为确认时间';
COMMENT ON COLUMN public.b_contract_node_receipt.confirm_attachment_info       IS '确认附件（JSON 数组，元素含 fileName/fileUrl/fileSize）；LEADER_REQUEST 确认收款时必填';
COMMENT ON COLUMN public.b_contract_node_receipt.del_flag                      IS '删除标识：0-正常，1-删除';

CREATE INDEX IF NOT EXISTS idx_b_contract_node_receipt_contract
    ON public.b_contract_node_receipt (contract_id);
CREATE INDEX IF NOT EXISTS idx_b_contract_node_receipt_node
    ON public.b_contract_node_receipt (contract_node_id);
CREATE INDEX IF NOT EXISTS idx_b_contract_node_receipt_project
    ON public.b_contract_node_receipt (project_id);
CREATE INDEX IF NOT EXISTS idx_b_contract_node_receipt_status
    ON public.b_contract_node_receipt (contract_node_id, confirm_status);
CREATE INDEX IF NOT EXISTS idx_b_contract_node_receipt_source
    ON public.b_contract_node_receipt (source_type, receipt_date DESC);

COMMIT;
