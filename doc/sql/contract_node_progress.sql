-- =============================================================================
-- 库：space-fusion-biz-ops-new（PostgreSQL）
-- 对象：public.b_contract_node_progress（合同节点逾期进展填报记录表）
-- 依据：合同节点逾期进展填报需求 —— 节点已逾期（计划时间早于当天且未完成）时，
--       由该项目负责人填报「逾期原因」「当期进展」「目标完成计划」；每次填报追加一条记录，历史不覆盖。
--
-- 说明：本脚本自包含、可重复执行。
-- =============================================================================

BEGIN;

CREATE TABLE IF NOT EXISTS public.b_contract_node_progress
(
    id                 bigint       NOT NULL,
    contract_node_id   bigint       NOT NULL,
    contract_id        bigint,
    contract_subject_id bigint,
    project_id         bigint,
    node_name          varchar(200),
    planned_date       date,
    overdue_reason     text         NOT NULL,
    current_progress   text         NOT NULL,
    target_plan        text         NOT NULL,
    created_at         timestamp,
    created_by         bigint,
    updated_at         timestamp,
    updated_by         bigint,
    del_flag           integer      DEFAULT 0,
    CONSTRAINT pk_b_contract_node_progress PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS idx_b_contract_node_progress_node
    ON public.b_contract_node_progress (contract_node_id);

CREATE INDEX IF NOT EXISTS idx_b_contract_node_progress_project
    ON public.b_contract_node_progress (project_id);

COMMENT ON TABLE  public.b_contract_node_progress                  IS '合同节点逾期进展填报记录表；每次填报追加一条，历史不覆盖';
COMMENT ON COLUMN public.b_contract_node_progress.id               IS '主键ID；应用侧雪花ID';
COMMENT ON COLUMN public.b_contract_node_progress.contract_node_id IS '合同节点ID；关联 r_contracts_subject_nodes.id';
COMMENT ON COLUMN public.b_contract_node_progress.contract_id      IS '合同ID；关联 b_contracts.id';
COMMENT ON COLUMN public.b_contract_node_progress.contract_subject_id IS '合同标的ID；关联 r_contracts_subject.id';
COMMENT ON COLUMN public.b_contract_node_progress.project_id       IS '项目ID；关联 b_projects.id';
COMMENT ON COLUMN public.b_contract_node_progress.node_name        IS '节点名称；填报时的快照，用于历史留痕';
COMMENT ON COLUMN public.b_contract_node_progress.planned_date     IS '计划时间；填报时的快照，逾期判定基准';
COMMENT ON COLUMN public.b_contract_node_progress.overdue_reason   IS '逾期原因；必填，文本';
COMMENT ON COLUMN public.b_contract_node_progress.current_progress IS '当期进展；必填，文本';
COMMENT ON COLUMN public.b_contract_node_progress.target_plan      IS '目标完成计划；必填，文本描述（非完成时间）';
COMMENT ON COLUMN public.b_contract_node_progress.created_at       IS '创建时间（填报时间）';
COMMENT ON COLUMN public.b_contract_node_progress.created_by       IS '创建人ID（填报人，须为项目负责人）';
COMMENT ON COLUMN public.b_contract_node_progress.updated_at       IS '更新时间';
COMMENT ON COLUMN public.b_contract_node_progress.updated_by       IS '更新人ID';
COMMENT ON COLUMN public.b_contract_node_progress.del_flag         IS '删除标识：0-正常，1-删除';

COMMIT;


-- =============================================================================
-- 回滚参考
-- =============================================================================
-- DROP TABLE IF EXISTS public.b_contract_node_progress;
