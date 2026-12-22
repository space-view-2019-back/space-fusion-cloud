-- =============================================================================
-- 项目模型改造 V0.5：统一收敛为「项目名称 / 项目类型 / 用户 / 项目代号 / 项目负责人 / 用户初步诉求」
-- （V0.8 起中文名更正：project_category 的中文名为「项目类型」）
-- 依据：需求确认（2026-12-17）
--
-- 保留业务字段（6 项）：
--   项目名称      project_name
--   项目类型      project_category   ← 复用列，语义改为「编号规则分类」：1-型号 2-单机产品销售 3-协外 4-预先研究 5-自主研发
--   用户          undertaking_unit  ← 复用列，语义由「承研单位」改为「用户（委托方单位）」
--   项目代号      project_number    ← 复用列，由系统按编号规则自动生成：前缀+2位年份+3位顺序号（如 XH21015）
--   项目负责人    project_leader_id
--   用户初步诉求  user_initial_demand ← 新增列
--
-- 保留运行字段：project_type（开拓/立项）、created_at/created_by、updated_at/updated_by、
--                from_sync、request_id、version_id、del_flag
--
-- 删除业务字段：日期、立项依据、任务来源、经费渠道、经费概算、预计总成本、预留费用(+计算值)、
--                研制开始/结束时间、时长(+计算值)、交付物、项目启动时间、进度安排、其他说明、附件明细
-- 暂留字段：business_type（大屏 OpsOverviewMapper.xml 仍在使用，待大屏改造后再删）
--
-- 删除子表：r_projects_task_source（任务来源）、r_projects_attachment（附件明细）
--
-- 说明：本脚本自包含、可重复执行；执行前会自动快照主表及待删除子表。
--
-- 备份方式（2026-12-21 统一改造）：
--   备份不再新建 public.b_projects_bak_YYYYMMDD 散表，改为调用统一快照函数，
--   数据集中落在 bak_snapshot_header / bak_table_schema / bak_table_data 三张表。
--   前置：先执行 doc/sql/db_backup_common.sql
-- =============================================================================

BEGIN;

-- -----------------------------------------------------------------------------
-- ① 快照（统一备份表，一次性覆盖本脚本涉及的全部表）
--    同批次同表只快照一次；重复执行脚本不会重复写入
-- -----------------------------------------------------------------------------
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.tables
               WHERE table_schema = 'public' AND table_name = 'b_projects') THEN
        PERFORM public.bak_snapshot('20261217_project_market_model', 'b_projects');
    END IF;

    -- 待删除的子表同样快照，避免 DROP TABLE 后无法回退
    IF EXISTS (SELECT 1 FROM information_schema.tables
               WHERE table_schema = 'public' AND table_name = 'r_projects_task_source') THEN
        PERFORM public.bak_snapshot('20261217_project_market_model', 'r_projects_task_source');
    END IF;

    IF EXISTS (SELECT 1 FROM information_schema.tables
               WHERE table_schema = 'public' AND table_name = 'r_projects_attachment') THEN
        PERFORM public.bak_snapshot('20261217_project_market_model', 'r_projects_attachment');
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- ② 新增列
-- -----------------------------------------------------------------------------
ALTER TABLE public.b_projects
    ADD COLUMN IF NOT EXISTS user_initial_demand text;

-- 项目状态：1-推进中 2-转订单 3-关闭；创建时初始化为「推进中」
-- DEFAULT 1 会同时回填历史行，历史项目一律视为推进中
ALTER TABLE public.b_projects
    ADD COLUMN IF NOT EXISTS project_status integer NOT NULL DEFAULT 1;

-- 转订单金额（万元）：创建时为空，状态流转为「转订单」时写入
ALTER TABLE public.b_projects
    ADD COLUMN IF NOT EXISTS order_amount numeric(18, 2);

-- 责任部门：部门ID，对应 basic 模块 b_dept 主数据
ALTER TABLE public.b_projects
    ADD COLUMN IF NOT EXISTS responsible_dept_id bigint;

-- 项目类型：1-型号、2-单机产品销售、3-协外、4-预先研究、5-自主研发
-- ⚠ 该列在 2026-11-19 增补（project_v041_fields.sql）中已被 DROP，本脚本必须重新建列；
--   旧 varchar 列的数据已由 ① 全表快照保留，此处只删列不另建备份表。
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'project_category' AND data_type <> 'integer') THEN
        ALTER TABLE public.b_projects DROP COLUMN project_category;
    END IF;
END $$;

ALTER TABLE public.b_projects
    ADD COLUMN IF NOT EXISTS project_category integer;

-- -----------------------------------------------------------------------------
-- ③ 项目类型语义重建
--    旧值：1-技术服务、2-产品销售；新值：1-型号、2-单机产品销售、3-协外、4-预先研究、5-自主研发
--    两者语义不兼容且无法自动映射，历史行置空（历史数据仅供查看）
-- -----------------------------------------------------------------------------
UPDATE public.b_projects
    SET project_category = NULL
    WHERE project_category IS NOT NULL;

-- -----------------------------------------------------------------------------
-- ④ 删除多余列
--    注：business_type 暂不删除 —— OpsOverviewMapper.xml 大屏「项目总览」仍在
--        select/where 该列，删列将导致该接口 SQL 报错；待大屏同步改造后再清理。
-- -----------------------------------------------------------------------------
ALTER TABLE public.b_projects
    DROP COLUMN IF EXISTS creation_date,          -- 日期
    DROP COLUMN IF EXISTS project_type_attr,      -- 项目类型属性
    DROP COLUMN IF EXISTS establishment_basis,    -- 立项依据
    DROP COLUMN IF EXISTS funding_channel,        -- 经费渠道
    DROP COLUMN IF EXISTS budget_estimate,        -- 经费概算
    DROP COLUMN IF EXISTS estimated_total_cost,   -- 预计总成本
    DROP COLUMN IF EXISTS reserved_cost,          -- 预留费用
    DROP COLUMN IF EXISTS reserved_cost_calc,     -- 预留费用（系统计算值）
    DROP COLUMN IF EXISTS dev_start_date,         -- 研制开始时间
    DROP COLUMN IF EXISTS dev_end_date,           -- 研制结束时间
    DROP COLUMN IF EXISTS dev_duration_days,      -- 时长（天）
    DROP COLUMN IF EXISTS dev_duration_days_calc, -- 时长（天，系统计算值）
    DROP COLUMN IF EXISTS deliverables,           -- 交付物
    DROP COLUMN IF EXISTS start_time,             -- 项目启动时间
    DROP COLUMN IF EXISTS schedule_plan,          -- 进度安排
    DROP COLUMN IF EXISTS other_notes;            -- 其他需要说明的事项

-- -----------------------------------------------------------------------------
-- ⑤ 删除子表
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS public.r_projects_task_source;
DROP TABLE IF EXISTS public.r_projects_attachment;

-- -----------------------------------------------------------------------------
-- ⑥ 注释与字段长度
-- -----------------------------------------------------------------------------
ALTER TABLE public.b_projects
    ALTER COLUMN project_name    TYPE varchar(200),
    ALTER COLUMN project_number  TYPE varchar(100),
    ALTER COLUMN undertaking_unit TYPE varchar(200);

COMMENT ON TABLE  public.b_projects IS '项目信息主表（V0.8：项目名称/项目类型/项目分类/用户/项目代号/项目负责人/用户初步诉求）';
SELECT public.set_comment('b_projects', 'project_name', '项目名称；必填，最长200字，全系统唯一');
SELECT public.set_comment('b_projects', 'project_number', '项目代号；系统按编号规则自动生成：前缀+2位年份+3位顺序号，如 XH21015；创建后不可修改');
SELECT public.set_comment('b_projects', 'project_category', '项目类型；必填，枚举：1-型号 2-单机产品销售 3-协外 4-预先研究 5-自主研发；决定项目代号的生成规则');
SELECT public.set_comment('b_projects', 'undertaking_unit', '用户（委托方/客户单位名称）；必填，最长200字');
SELECT public.set_comment('b_projects', 'user_initial_demand', '用户初步诉求；非必填，最长1000字');
SELECT public.set_comment('b_projects', 'project_leader_id', '项目负责人人员ID；必填，第一责任人');
SELECT public.set_comment('b_projects', 'project_type', '项目类型；枚举：1-开拓项目 2-立项项目');
SELECT public.set_comment('b_projects', 'project_status', '项目状态；枚举：1-推进中 2-转订单 3-关闭；创建时初始化为推进中');
SELECT public.set_comment('b_projects', 'order_amount', '转订单金额（万元）；创建时为空，状态流转为转订单时写入');
SELECT public.set_comment('b_projects', 'responsible_dept_id', '责任部门；部门ID，对应 basic 模块 b_dept 主数据');

-- -----------------------------------------------------------------------------
-- ⑦ 项目代号唯一约束（仅约束未删除数据）
-- -----------------------------------------------------------------------------
CREATE UNIQUE INDEX IF NOT EXISTS uk_b_projects_project_number
    ON public.b_projects (project_number)
    WHERE del_flag = 0;

COMMIT;

-- =============================================================================
-- 回滚参考（需人工确认后执行）：
--   ① 先按结构快照补回被删的列：
--      SELECT schema_snapshot FROM public.bak_table_schema
--       WHERE bak_id = '20261217_project_market_model' AND table_name = 'b_projects';
--   ② 再回填数据（生成 INSERT 语句）：
--      SELECT public.bak_gen_restore_sql('20261217_project_market_model', 'b_projects');
--   ③ 恢复子表：
--      SELECT public.bak_gen_restore_sql('20261217_project_market_model', 'r_projects_task_source');
--      SELECT public.bak_gen_restore_sql('20261217_project_market_model', 'r_projects_attachment');
-- =============================================================================
