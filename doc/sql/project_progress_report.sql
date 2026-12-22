-- =============================================================================
-- 库：space-fusion-biz-ops-new
-- 对象：public.b_projects_progress（项目进展填报记录表）
-- 依据：项目进展填报需求 —— 项目状态为「推进中」且当前用户为项目负责人时，
--       可填报「当期进展」「下期计划」；每次填报追加一条记录，历史不覆盖。
--
-- 说明：本脚本自包含、可重复执行。
-- =============================================================================

BEGIN;

CREATE TABLE IF NOT EXISTS public.b_projects_progress
(
    id               bigint       NOT NULL,
    project_id       bigint       NOT NULL,
    project_number   varchar(100),
    current_progress text        NOT NULL,
    next_plan        text        NOT NULL,
    created_at       timestamp,
    created_by       bigint,
    updated_at       timestamp,
    updated_by       bigint,
    del_flag         integer DEFAULT 0,
    CONSTRAINT pk_b_projects_progress PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS idx_b_projects_progress_pid
    ON public.b_projects_progress (project_id);

COMMENT ON TABLE  public.b_projects_progress                     IS '项目进展填报记录表；每次填报追加一条，历史不覆盖';
COMMENT ON COLUMN public.b_projects_progress.id                 IS '主键ID';
COMMENT ON COLUMN public.b_projects_progress.project_id         IS '项目ID；必填，所属项目';
COMMENT ON COLUMN public.b_projects_progress.project_number     IS '项目代号；填报时的项目代号快照，用于留痕';
COMMENT ON COLUMN public.b_projects_progress.current_progress   IS '当期进展；必填，本期进展说明';
COMMENT ON COLUMN public.b_projects_progress.next_plan          IS '下期计划；必填，下期计划安排';
COMMENT ON COLUMN public.b_projects_progress.created_at         IS '创建时间（填报时间）';
COMMENT ON COLUMN public.b_projects_progress.created_by         IS '创建人ID（填报人，须为项目负责人）';
COMMENT ON COLUMN public.b_projects_progress.updated_at         IS '更新时间';
COMMENT ON COLUMN public.b_projects_progress.updated_by         IS '更新人ID';
COMMENT ON COLUMN public.b_projects_progress.del_flag           IS '删除标识：0-正常，1-删除';

COMMIT;


-- =============================================================================
-- 回滚参考
-- =============================================================================
-- DROP TABLE IF EXISTS public.b_projects_progress;
