-- =============================================================================
-- 库：space-fusion-biz-ops-new（PostgreSQL）
-- 对象：public.b_contract_node_change_record   合同节点变更记录
-- 依据：需求 V0.41 §4.5.1.4 / §4.5.1.4.1、F-CTR-10、F-CTR-11、F-CTR-12、F-CTR-13、R23
--
-- 说明：
--   1. 新增表，无历史数据，脚本为纯建表 + 索引 + 注释，可重复执行。
--   2. 本期审批流未接入（钉钉抓取模式与 OA 通用流程均未落地），节点变更直接生效：
--        process_source  固定 NONE
--        approval_status 固定 NOT_REQUIRED
--        process_id / approval_opinion 留空
--      后续接入审批仅需填充上述字段，表结构无需调整。
--   3. 历史记录只读：应用层不提供 update / delete 接口，仅提供分页与按节点查询。
--   4. 主键使用应用侧雪花ID（对应实体 @TableId(type = IdType.ASSIGN_ID)），不使用数据库序列。
--   5. 关联关系：
--        contract_id         → b_contracts.id
--        contract_subject_id → r_contracts_subject.id
--        contract_node_id    → r_contracts_subject_nodes.id（业务主关联）
--      数据库层不建跨表外键约束，一致性由 Service 层保证。
-- =============================================================================

BEGIN;

CREATE TABLE IF NOT EXISTS public.b_contract_node_change_record
(
    id                   bigint       NOT NULL,
    contract_id          bigint       NOT NULL,
    contract_subject_id  bigint,
    contract_node_id     bigint       NOT NULL,
    node_name            varchar(200),
    contract_nature      varchar(32)  NOT NULL,
    action_type          varchar(32)  NOT NULL,
    before_planned_date  date,
    after_planned_date   date,
    change_data          text         DEFAULT '[]',
    change_reason        varchar(500),
    proof_files          text         DEFAULT '[]',
    process_source       varchar(32)  DEFAULT 'NONE',
    process_id           bigint,
    approval_status      varchar(32)  DEFAULT 'NOT_REQUIRED',
    approval_opinion     varchar(1000),
    created_at           timestamp,
    created_by           bigint,
    updated_at           timestamp,
    updated_by           bigint,
    del_flag             integer      DEFAULT 0,
    CONSTRAINT pk_b_contract_node_change_record PRIMARY KEY (id)
);

COMMENT ON TABLE  public.b_contract_node_change_record                      IS '合同节点变更记录（只读留痕，需求 §4.5.1.4 / F-CTR-12）';
COMMENT ON COLUMN public.b_contract_node_change_record.contract_id          IS '合同ID；关联 b_contracts.id';
COMMENT ON COLUMN public.b_contract_node_change_record.contract_subject_id IS '合同标的ID；关联 r_contracts_subject.id';
COMMENT ON COLUMN public.b_contract_node_change_record.contract_node_id    IS '合同节点ID；关联 r_contracts_subject_nodes.id';
COMMENT ON COLUMN public.b_contract_node_change_record.node_name           IS '节点名称（变更后快照，便于历史展示）';
COMMENT ON COLUMN public.b_contract_node_change_record.contract_nature     IS '项目合同类型：RECEIVABLE-项目收款合同，EXPENDITURE-项目付款合同';
COMMENT ON COLUMN public.b_contract_node_change_record.action_type         IS '变更动作类型：CONFIRM-确认完成，ADJUST-节点调整';
COMMENT ON COLUMN public.b_contract_node_change_record.before_planned_date IS '变更前计划时间';
COMMENT ON COLUMN public.b_contract_node_change_record.after_planned_date  IS '变更后计划时间';
COMMENT ON COLUMN public.b_contract_node_change_record.change_data         IS '变更明细JSON数组；元素含 field/label/before/after';
COMMENT ON COLUMN public.b_contract_node_change_record.change_reason       IS '变更原因；变更计划时间时必填';
COMMENT ON COLUMN public.b_contract_node_change_record.proof_files         IS '证明材料JSON数组；元素含 fileName/fileUrl/fileSize；收款节点变更计划时间时必填';
COMMENT ON COLUMN public.b_contract_node_change_record.process_source      IS '审批来源：NONE-无审批流程（本期），OA-OA通用审批（预留）';
COMMENT ON COLUMN public.b_contract_node_change_record.process_id          IS '审批流程实例ID；本期为空，审批接入后使用';
COMMENT ON COLUMN public.b_contract_node_change_record.approval_status     IS '审批状态：NOT_REQUIRED-无需审批（本期），PENDING/APPROVED/REJECTED（预留）';
COMMENT ON COLUMN public.b_contract_node_change_record.approval_opinion    IS '审批意见；本期为空，审批接入后使用';
COMMENT ON COLUMN public.b_contract_node_change_record.del_flag            IS '删除标识：0-正常，1-删除';

CREATE INDEX IF NOT EXISTS idx_b_ctr_node_change_contract
    ON public.b_contract_node_change_record (contract_id);
CREATE INDEX IF NOT EXISTS idx_b_ctr_node_change_node
    ON public.b_contract_node_change_record (contract_node_id);
CREATE INDEX IF NOT EXISTS idx_b_ctr_node_change_subject
    ON public.b_contract_node_change_record (contract_subject_id);
CREATE INDEX IF NOT EXISTS idx_b_ctr_node_change_created
    ON public.b_contract_node_change_record (created_at DESC);

COMMIT;
