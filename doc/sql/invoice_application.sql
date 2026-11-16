-- =============================================================================
-- 库：space-fusion-biz-ops-new（PostgreSQL）
-- 对象：public.b_invoice_application    发票开具申请单（收款节点）
-- 依据：需求 V0.41 §4.5.1.4.x 发票开具申请
--
-- 说明：
--   1. 新增表，无历史数据与历史表，脚本为纯建表 + 索引 + 注释，可重复执行。
--   2. 本期不关联审批流程，故未包含流程/审批状态字段；后续流程开发完成后补充。
--   3. 主键使用应用侧雪花ID（对应实体 @TableId(type = IdType.ASSIGN_ID)），不使用数据库序列。
--   4. 关联关系：
--        project_id          → b_projects.id（由合同标的带出，冗余）
--        contract_id         → b_contracts.id
--        contract_subject_id → r_contracts_subject.id
--        contract_node_id    → r_contracts_subject_nodes.id（收款节点，业务主关联）
--   5. 合同性质约束：仅允许 contract_nature = 'RECEIVABLE'（项目收款合同），由 Service 层校验。
-- =============================================================================

BEGIN;

CREATE TABLE IF NOT EXISTS public.b_invoice_application
(
    id                  bigint         NOT NULL,
    project_id          bigint,
    contract_id         bigint         NOT NULL,
    contract_subject_id bigint,
    contract_node_id    bigint         NOT NULL,
    invoice_amount      numeric(18, 4) NOT NULL,
    invoice_type        varchar(50)    NOT NULL,
    tax_rate            numeric(10, 4) NOT NULL,
    created_at          timestamp,
    created_by          bigint,
    updated_at          timestamp,
    updated_by          bigint,
    del_flag            integer        DEFAULT 0,
    CONSTRAINT pk_b_invoice_application PRIMARY KEY (id)
);

COMMENT ON TABLE  public.b_invoice_application                     IS '发票开具申请单（收款节点开票申请）';
COMMENT ON COLUMN public.b_invoice_application.project_id          IS '所属项目ID；由合同标的带出，冗余存储便于统计';
COMMENT ON COLUMN public.b_invoice_application.contract_id         IS '合同ID；必填，必须为项目收款合同（contract_nature=RECEIVABLE）';
COMMENT ON COLUMN public.b_invoice_application.contract_subject_id IS '合同标的ID；由收款节点带出';
COMMENT ON COLUMN public.b_invoice_application.contract_node_id    IS '收款节点ID；必填，关联 r_contracts_subject_nodes.id';
COMMENT ON COLUMN public.b_invoice_application.invoice_amount      IS '本次开具金额（元）；必填';
COMMENT ON COLUMN public.b_invoice_application.invoice_type        IS '发票种类：SERVICE-服务业、CONSTRUCTION-建筑业、VAT_SPECIAL-增值税专用发票、VAT_ORDINARY-增值税普通发票';
COMMENT ON COLUMN public.b_invoice_application.tax_rate            IS '发票税率（%）；必填';
COMMENT ON COLUMN public.b_invoice_application.del_flag            IS '删除标识：0-正常，1-删除';

CREATE INDEX IF NOT EXISTS idx_b_invoice_application_contract
    ON public.b_invoice_application (contract_id);
CREATE INDEX IF NOT EXISTS idx_b_invoice_application_node
    ON public.b_invoice_application (contract_node_id);
CREATE INDEX IF NOT EXISTS idx_b_invoice_application_project
    ON public.b_invoice_application (project_id);
CREATE INDEX IF NOT EXISTS idx_b_invoice_application_created
    ON public.b_invoice_application (created_at DESC);

COMMIT;
