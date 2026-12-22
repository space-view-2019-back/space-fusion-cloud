-- =============================================================================
-- 库：space-fusion-biz-ops-new
-- 对象：public.b_projects_weekly_progress（项目周进展表）
-- 依据：项目导入模板中的动态列「本周工作进展（截至X月X日）」——列名日期不固定，
--       通常按周分隔；以「周期截止日」为唯一标识落库，后续按项目ID取进展列表。
--
-- 说明：本脚本自包含、可重复执行。
-- =============================================================================

BEGIN;

CREATE TABLE IF NOT EXISTS public.b_projects_weekly_progress
(
    id               bigint       NOT NULL,
    project_id       bigint       NOT NULL,
    project_number   varchar(100),
    period_start_date date       NOT NULL,
    period_end_date  date        NOT NULL,
    content          text,
    sort_no          integer,
    source           integer DEFAULT 1,
    created_at       timestamp,
    created_by       bigint,
    updated_at       timestamp,
    updated_by       bigint,
    del_flag         integer DEFAULT 0,
    CONSTRAINT pk_b_projects_weekly_progress PRIMARY KEY (id)
);

-- 按项目取进展列表
CREATE INDEX IF NOT EXISTS idx_b_projects_weekly_progress_pid
    ON public.b_projects_weekly_progress (project_id);

-- 幂等：同一项目同一周期截止日只保留一条（重复导入只覆盖内容）
CREATE UNIQUE INDEX IF NOT EXISTS uk_b_projects_weekly_progress_period
    ON public.b_projects_weekly_progress (project_id, period_end_date)
    WHERE del_flag = 0;

COMMENT ON TABLE  public.b_projects_weekly_progress                    IS '项目周进展表；一行=一个项目的一个周区间进展，来源为导入模板动态列或手工填报';
COMMENT ON COLUMN public.b_projects_weekly_progress.id                IS '主键ID';
COMMENT ON COLUMN public.b_projects_weekly_progress.project_id        IS '项目ID；必填，所属项目';
COMMENT ON COLUMN public.b_projects_weekly_progress.project_number    IS '项目代号快照；写入时的项目代号，用于留痕';
COMMENT ON COLUMN public.b_projects_weekly_progress.period_start_date IS '周期起始日（含）；冗余存储，便于直接展示';
COMMENT ON COLUMN public.b_projects_weekly_progress.period_end_date   IS '周期截止日（含）；与项目ID共同构成唯一标识';
COMMENT ON COLUMN public.b_projects_weekly_progress.content           IS '周进展内容';
COMMENT ON COLUMN public.b_projects_weekly_progress.sort_no           IS '周期序号；从1起按周期先后编排';
COMMENT ON COLUMN public.b_projects_weekly_progress.source            IS '数据来源：1-导入，2-手工填报';
COMMENT ON COLUMN public.b_projects_weekly_progress.created_at        IS '创建时间';
COMMENT ON COLUMN public.b_projects_weekly_progress.created_by        IS '创建人ID';
COMMENT ON COLUMN public.b_projects_weekly_progress.updated_at        IS '更新时间';
COMMENT ON COLUMN public.b_projects_weekly_progress.updated_by        IS '更新人ID';
COMMENT ON COLUMN public.b_projects_weekly_progress.del_flag          IS '删除标识：0-正常，1-删除';

COMMIT;


-- =============================================================================
-- 回滚参考
-- =============================================================================
-- DROP TABLE IF EXISTS public.b_projects_weekly_progress;
