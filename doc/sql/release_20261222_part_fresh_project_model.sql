-- =============================================================================
-- 【生产环境执行汇总脚本 · 片段 B】项目 V0.41 / V0.5 改造
--   —— 仅当生产库「尚未执行过」这两套改造时才执行
-- =============================================================================
-- 库：space-fusion-biz-ops-new（PostgreSQL）
--
-- 来源：project_v041_fields.sql（本次改动：备份方式统一 + 列长逐列守卫 + 注释改 set_comment）
--       project_market_model.sql
--
-- ⚠⚠ 执行前必须先看 doc/sql/release_20261222_prod_release.sql 头部的【执行前判定表】
-- -----------------------------------------------------------------------------
-- 【为什么拆成独立片段】
--   实测（2026-12-22，开发库 10.67.206.11）：开发库**已经执行过**这两套改造
--   （b_projects 已无 creation_date / funding_channel / dev_* 等列，已有 project_status、
--   product_category、project_category(integer) 等新列）。
--   生产库若与之同构，重复执行这两段会带来**实质数据损失**：
--     · v041 增补①：project_category(integer) → varchar(100)   ← 值变成 '1'/'2' 字符串
--     · v041 增补③：DROP COLUMN project_category                ← **历史值彻底丢失**
--     · market_model ③：重建 integer 列并全部置 NULL
--   实测开发库 b_projects 共 37 行，其中 27 行 project_category 有值 —— 执行本片段会把这 27 行清空。
--
--   因此：**生产库若已执行过改造，只跑主文件 release_20261222_prod_release.sql，不要跑本片段。**
--
-- 【判定方法】在生产库执行：
--   SELECT column_name FROM information_schema.columns
--    WHERE table_schema='public' AND table_name='b_projects'
--      AND column_name IN ('creation_date','project_status','project_category','user_initial_demand');
--
--   有 'creation_date'      → v041 未执行 → 需要执行本片段
--   无 'project_status'     → market_model 未执行 → 需要执行本片段
--   两项都没有              → 改造已执行 → **跳过本片段**
--
-- 【前置】本片段用到 public.bak_snapshot() 与 public.set_comment()，
--         必须先执行主文件的步骤 1（db_backup_common.sql）。
-- =============================================================================


-- =============================================================================
-- 片段 B-1：项目 V0.41 字段改造（project_v041_fields.sql）
-- =============================================================================
BEGIN;

-- ⓪ 全表快照（一次性覆盖本次改造涉及的全部列变更）
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.tables
               WHERE table_schema = 'public' AND table_name = 'b_projects') THEN
        PERFORM public.bak_snapshot('20261110_project_v041_fields', 'b_projects');
    END IF;
END $$;

-- ⓪① 删除废弃字段（R34 明确不保留）；备份已由上方全表快照完成
ALTER TABLE public.b_projects
    DROP COLUMN IF EXISTS project_abbreviation,
    DROP COLUMN IF EXISTS creator_user_id,
    DROP COLUMN IF EXISTS customer_name,
    DROP COLUMN IF EXISTS development_cycle,
    DROP COLUMN IF EXISTS project_background;

-- ① 列改造
--    funding_source → funding_channel；project_attributes 删除；
--    project_category（非 integer 的旧型号类别列）删除
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'funding_source')
       AND NOT EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'funding_channel') THEN
        ALTER TABLE public.b_projects RENAME COLUMN funding_source TO funding_channel;
    END IF;

    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'project_attributes') THEN
        ALTER TABLE public.b_projects DROP COLUMN project_attributes;
    END IF;

    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'project_category' AND data_type <> 'integer') THEN
        ALTER TABLE public.b_projects DROP COLUMN project_category;
    END IF;

    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'model_category') THEN
        ALTER TABLE public.b_projects DROP COLUMN model_category;
    END IF;
END $$;

-- ② 新增字段
ALTER TABLE public.b_projects
    ADD COLUMN IF NOT EXISTS business_type        integer,
    ADD COLUMN IF NOT EXISTS project_type_attr    integer,
    ADD COLUMN IF NOT EXISTS undertaking_unit     varchar(200),
    ADD COLUMN IF NOT EXISTS budget_estimate      numeric(18, 2),
    ADD COLUMN IF NOT EXISTS estimated_total_cost numeric(18, 2),
    ADD COLUMN IF NOT EXISTS reserved_cost        numeric(18, 2),
    ADD COLUMN IF NOT EXISTS reserved_cost_calc   numeric(18, 2),
    ADD COLUMN IF NOT EXISTS dev_start_date       date,
    ADD COLUMN IF NOT EXISTS dev_end_date         date,
    ADD COLUMN IF NOT EXISTS dev_duration_days    integer,
    ADD COLUMN IF NOT EXISTS dev_duration_days_calc integer,
    ADD COLUMN IF NOT EXISTS project_category     integer,
    ADD COLUMN IF NOT EXISTS schedule_plan        text,
    ADD COLUMN IF NOT EXISTS project_type         integer;

-- ③ 字段长度与 DTO 校验对齐
--    【汇总时新增安全校验 E】改列宽前先查超长值，避免 PostgreSQL 报「值太长了」
DO $$
DECLARE
    v_cnt bigint;
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'project_name'
                 AND (character_maximum_length IS NULL OR character_maximum_length < 200)) THEN
        SELECT count(*) INTO v_cnt FROM public.b_projects WHERE length(project_name) > 200;
        IF v_cnt > 0 THEN
            RAISE EXCEPTION 'b_projects.project_name 有 % 行长度超过 200，无法直接改列宽，请先人工处理', v_cnt;
        END IF;
    END IF;

    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'project_number'
                 AND (character_maximum_length IS NULL OR character_maximum_length < 100)) THEN
        SELECT count(*) INTO v_cnt FROM public.b_projects WHERE length(project_number) > 100;
        IF v_cnt > 0 THEN
            RAISE EXCEPTION 'b_projects.project_number 有 % 行长度超过 100，无法直接改列宽，请先人工处理', v_cnt;
        END IF;
    END IF;

    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'funding_channel'
                 AND (character_maximum_length IS NULL OR character_maximum_length < 100)) THEN
        SELECT count(*) INTO v_cnt FROM public.b_projects WHERE length(funding_channel) > 100;
        IF v_cnt > 0 THEN
            RAISE EXCEPTION 'b_projects.funding_channel 有 % 行长度超过 100，无法直接改列宽，请先人工处理', v_cnt;
        END IF;
    END IF;
END $$;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'project_name') THEN
        ALTER TABLE public.b_projects ALTER COLUMN project_name TYPE varchar(200);
    END IF;

    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'project_number') THEN
        ALTER TABLE public.b_projects ALTER COLUMN project_number TYPE varchar(100);
    END IF;

    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'funding_channel') THEN
        ALTER TABLE public.b_projects ALTER COLUMN funding_channel TYPE varchar(100);
    END IF;
END $$;

-- ④ 子表：#7 任务来源（多值）、#22 附件明细（多文件）
CREATE TABLE IF NOT EXISTS public.r_projects_task_source
(
    id          bigint       NOT NULL,
    project_id  bigint       NOT NULL,
    source_name varchar(200) NOT NULL,
    sort_order  integer DEFAULT 0,
    created_at  timestamp,
    created_by  bigint,
    updated_at  timestamp,
    updated_by  bigint,
    del_flag    integer DEFAULT 0,
    CONSTRAINT pk_r_projects_task_source PRIMARY KEY (id)
);
CREATE INDEX IF NOT EXISTS idx_r_projects_task_source_pid
    ON public.r_projects_task_source (project_id);

CREATE TABLE IF NOT EXISTS public.r_projects_attachment
(
    id             bigint        NOT NULL,
    project_id     bigint        NOT NULL,
    project_number varchar(100),
    file_name      varchar(255),
    file_url       varchar(1000) NOT NULL,
    file_size      bigint,
    sort_order     integer DEFAULT 0,
    created_at     timestamp,
    created_by     bigint,
    updated_at     timestamp,
    updated_by     bigint,
    del_flag       integer DEFAULT 0,
    CONSTRAINT pk_r_projects_attachment PRIMARY KEY (id)
);
ALTER TABLE public.r_projects_attachment
    ADD COLUMN IF NOT EXISTS project_number varchar(100);
CREATE INDEX IF NOT EXISTS idx_r_projects_attachment_pid
    ON public.r_projects_attachment (project_id);

-- ⑤ 表 / 列注释
COMMENT ON TABLE  public.r_projects_task_source IS '项目任务来源（多值子表）';
SELECT public.set_comment('r_projects_task_source', 'project_id', '项目ID；必填，所属项目');
SELECT public.set_comment('r_projects_task_source', 'source_name', '任务来源；必填，委托方或需求提出方单位名称，最长200字，支持选择已有单位或新增自定义单位');
SELECT public.set_comment('r_projects_task_source', 'sort_order', '排序号；非必填，按录入顺序升序，默认0');

COMMENT ON TABLE  public.r_projects_attachment IS '项目附件明细（多文件子表）';
SELECT public.set_comment('r_projects_attachment', 'project_id', '项目ID；必填，所属项目');
SELECT public.set_comment('r_projects_attachment', 'project_number', '项目编号；必填，保存时的项目编号快照，用于附件与项目编号关联留痕');
SELECT public.set_comment('r_projects_attachment', 'file_name', '文件名；非必填，最长255字');
SELECT public.set_comment('r_projects_attachment', 'file_url', '文件访问地址；必填，文件上传后返回的访问地址，最长1000字');
SELECT public.set_comment('r_projects_attachment', 'file_size', '文件大小（字节）；非必填');
SELECT public.set_comment('r_projects_attachment', 'sort_order', '排序号；非必填，按上传顺序升序，默认0');

SELECT public.set_comment('b_projects', 'creation_date', '日期；必填，单据或立项记录的填报日期，默认当天可修改，用于检索与归集口径');
SELECT public.set_comment('b_projects', 'project_name', '项目名称；必填，项目全称，用于立项与合同对应，最长200字');
SELECT public.set_comment('b_projects', 'project_number', '项目编号；必填，全系统唯一，作为财经侧项目对照键，最长100字');
SELECT public.set_comment('b_projects', 'business_type', '业务类型；必填，按公司业务分类归口（领域与属性组合）；枚举：1-航天技术应用-民品');
SELECT public.set_comment('b_projects', 'project_type_attr', '项目类型属性；必填，项目性质分类，与项目类型（开拓项目/立项项目）为不同维度；枚举：1-其他，2-研发，3-技改');
SELECT public.set_comment('b_projects', 'establishment_basis', '立项依据；必填，项目立项所依据的合同、批复或任务书，最长500字，可关联附件');
SELECT public.set_comment('b_projects', 'undertaking_unit', '承研单位；必填，实际承担研制任务的单位，最长200字');
SELECT public.set_comment('b_projects', 'project_leader_id', '项目负责人；必填，项目第一责任人，创建项目时绑定，用于审批节点解析、看板与数据范围');
SELECT public.set_comment('b_projects', 'funding_channel', '经费渠道；必填，经费的出资方向或渠道，最长100字，可与任务来源并存');
SELECT public.set_comment('b_projects', 'budget_estimate', '经费概算（万元）；必填，项目立项批准的预算总额，≥0，精度2位小数');
SELECT public.set_comment('b_projects', 'estimated_total_cost', '预计总成本（万元）；必填，测算的项目总成本，≥0，精度2位小数');
SELECT public.set_comment('b_projects', 'reserved_cost', '预留费用（万元）；必填，概算与成本的差额，作为风险及机动预留，默认按经费概算-预计总成本计算，允许人工修正');
SELECT public.set_comment('b_projects', 'reserved_cost_calc', '预留费用（万元）系统计算值；系统写入，不参与人工修正，与修正值并存留痕');
SELECT public.set_comment('b_projects', 'dev_start_date', '研制开始时间；必填，研制工作正式启动日期，须小于等于研制结束时间');
SELECT public.set_comment('b_projects', 'dev_end_date', '研制结束时间；必填，研制工作计划完成日期，须大于等于研制开始时间');
SELECT public.set_comment('b_projects', 'dev_duration_days', '时长（天）；必填，研制周期自然天数，默认按研制结束时间-研制开始时间计算（含首尾两日），允许人工修正');
SELECT public.set_comment('b_projects', 'dev_duration_days_calc', '时长（天）系统计算值；系统写入，不参与人工修正，与修正值并存留痕');
SELECT public.set_comment('b_projects', 'deliverables', '交付物；必填，需向委托方交付的成果或服务，最长500字');
SELECT public.set_comment('b_projects', 'start_time', '项目启动时间；非必填，项目实际开工或执行启动日期，默认取研制开始时间');
SELECT public.set_comment('b_projects', 'project_category', '项目类别；必填，合同或业务性质分类；枚举：1-技术服务，2-产品销售');
SELECT public.set_comment('b_projects', 'schedule_plan', '进度安排；非必填，关键交付节点与质量保障约定，最长1000字');
SELECT public.set_comment('b_projects', 'other_notes', '其他需要说明的事项；非必填，特殊约定、风险提示等补充说明，最长1000字');
SELECT public.set_comment('b_projects', 'project_type', '项目类型；必填，决定是否可编制项目预算与默认立项审批链终审人；枚举：1-开拓项目，2-立项项目');

COMMIT;

-- -----------------------------------------------------------------------------
-- 增补①（2026-11-12）：字典字段 integer → varchar
--   【汇总时新增守卫 A】逐列判断列是否存在，避免列已被后续脚本删除时报 42703
-- -----------------------------------------------------------------------------
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'business_type') THEN
        ALTER TABLE public.b_projects
            ALTER COLUMN business_type TYPE varchar(100) USING business_type::text;
    END IF;

    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'project_type_attr') THEN
        ALTER TABLE public.b_projects
            ALTER COLUMN project_type_attr TYPE varchar(100) USING project_type_attr::text;
    END IF;

    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'project_category') THEN
        ALTER TABLE public.b_projects
            ALTER COLUMN project_category TYPE varchar(100) USING project_category::text;
    END IF;
END $$;

SELECT public.set_comment('b_projects', 'business_type', '业务类型；必填，按公司业务分类归口（领域与属性组合）；存字典值 d_custom_dict.value');
SELECT public.set_comment('b_projects', 'project_type_attr', '项目类型属性；必填，项目性质分类，与项目类型（开拓项目/立项项目）为不同维度；存字典值 d_custom_dict.value');
SELECT public.set_comment('b_projects', 'project_category', '项目类别；必填，合同或业务性质分类；存字典值 d_custom_dict.value');

-- -----------------------------------------------------------------------------
-- 增补②（2026-11-13）：合同性质（b_contracts.contract_nature）长度放宽
--   【汇总时新增守卫 B】表/列不存在时跳过
-- -----------------------------------------------------------------------------
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_contracts'
                 AND column_name = 'contract_nature') THEN
        ALTER TABLE public.b_contracts
            ALTER COLUMN contract_nature TYPE varchar(30) USING contract_nature::text;
    END IF;
END $$;

SELECT public.set_comment('b_contracts', 'contract_nature',
    '项目合同类型；固定两类：项目收款合同、项目付款合同');

-- -----------------------------------------------------------------------------
-- 增补③（2026-11-19）：删除项目类别（b_projects.project_category）
--   字段整体下线；片段 B-2 会以 integer 语义重建该列
-- -----------------------------------------------------------------------------
-- 如需保留存量数据，先调用统一快照函数：
--   SELECT public.bak_snapshot('20261119_project_category_drop', 'b_projects');
ALTER TABLE public.b_projects
    DROP COLUMN IF EXISTS project_category;


-- =============================================================================
-- 片段 B-2：项目模型改造 V0.5（project_market_model.sql）
--   保留：项目名称 / 项目类型(project_category) / 用户(undertaking_unit) /
--         项目代号(project_number) / 项目负责人 / 用户初步诉求
--   新增：user_initial_demand、project_status、order_amount、responsible_dept_id
--   删除：creation_date、project_type_attr、establishment_basis、funding_channel、
--         budget_estimate、estimated_total_cost、reserved_cost(+calc)、
--         dev_start_date、dev_end_date、dev_duration_days(+calc)、deliverables、
--         start_time、schedule_plan、other_notes
--   删除子表：r_projects_task_source、r_projects_attachment
--   暂留：business_type（大屏 OpsOverviewMapper.xml 仍在使用）
-- =============================================================================
BEGIN;

-- ① 快照（统一备份表，一次性覆盖本脚本涉及的全部表）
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

-- ② 新增列
ALTER TABLE public.b_projects
    ADD COLUMN IF NOT EXISTS user_initial_demand text;

-- 项目状态：1-推进中 2-转订单 3-关闭；创建时初始化为「推进中」
-- DEFAULT 1 会同时回填历史行，历史项目一律视为推进中
ALTER TABLE public.b_projects
    ADD COLUMN IF NOT EXISTS project_status integer NOT NULL DEFAULT 1;

-- 转订单金额（万元）
ALTER TABLE public.b_projects
    ADD COLUMN IF NOT EXISTS order_amount numeric(18, 2);

-- 责任部门：部门ID，对应 basic 模块 b_dept 主数据
ALTER TABLE public.b_projects
    ADD COLUMN IF NOT EXISTS responsible_dept_id bigint;

-- 项目类型：1-型号、2-单机产品销售、3-协外、4-预先研究、5-自主研发
-- ⚠ 该列在 2026-11-19 增补中已被 DROP，本脚本必须重新建列；
--   旧 varchar 列的数据已由 ① 全表快照保留。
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

-- ③ 项目类型语义重建
--    旧值：1-技术服务、2-产品销售；新值：1-型号、2-单机产品销售、3-协外、4-预先研究、5-自主研发
--    两者语义不兼容且无法自动映射，历史行置空（历史数据仅供查看）
UPDATE public.b_projects
    SET project_category = NULL
    WHERE project_category IS NOT NULL;

-- ④ 删除多余列
--    注：business_type 暂不删除 —— OpsOverviewMapper.xml 大屏「项目总览」仍在
--        select/where 该列，删列将导致该接口 SQL 报错；待大屏同步改造后再清理。
ALTER TABLE public.b_projects
    DROP COLUMN IF EXISTS creation_date,
    DROP COLUMN IF EXISTS project_type_attr,
    DROP COLUMN IF EXISTS establishment_basis,
    DROP COLUMN IF EXISTS funding_channel,
    DROP COLUMN IF EXISTS budget_estimate,
    DROP COLUMN IF EXISTS estimated_total_cost,
    DROP COLUMN IF EXISTS reserved_cost,
    DROP COLUMN IF EXISTS reserved_cost_calc,
    DROP COLUMN IF EXISTS dev_start_date,
    DROP COLUMN IF EXISTS dev_end_date,
    DROP COLUMN IF EXISTS dev_duration_days,
    DROP COLUMN IF EXISTS dev_duration_days_calc,
    DROP COLUMN IF EXISTS deliverables,
    DROP COLUMN IF EXISTS start_time,
    DROP COLUMN IF EXISTS schedule_plan,
    DROP COLUMN IF EXISTS other_notes;

-- ⑤ 删除子表
DROP TABLE IF EXISTS public.r_projects_task_source;
DROP TABLE IF EXISTS public.r_projects_attachment;

-- ⑥ 注释与字段长度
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

-- ⑦ 项目代号唯一约束（仅约束未删除数据）
--    【汇总时新增安全校验 F】先查重，存在重复时给出明细并中止，避免建索引失败
DO $$
DECLARE
    v_dup text;
BEGIN
    SELECT string_agg(d.project_number || '(' || d.cnt || ')', ', ')
      INTO v_dup
      FROM (SELECT project_number, count(*) AS cnt
              FROM public.b_projects
             WHERE del_flag = 0 AND project_number IS NOT NULL
             GROUP BY project_number
            HAVING count(*) > 1) d;

    IF v_dup IS NOT NULL THEN
        RAISE EXCEPTION 'b_projects.project_number 存在重复（未删除数据）：%，请先人工处理后再建唯一索引', v_dup;
    END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uk_b_projects_project_number
    ON public.b_projects (project_number)
    WHERE del_flag = 0;

COMMIT;


-- =============================================================================
-- 回滚参考
-- =============================================================================
-- SELECT schema_snapshot FROM public.bak_table_schema
--  WHERE bak_id = '20261217_project_market_model' AND table_name = 'b_projects';
-- SELECT public.bak_gen_restore_sql('20261217_project_market_model', 'b_projects');
-- SELECT public.bak_gen_restore_sql('20261217_project_market_model', 'r_projects_task_source');
-- SELECT public.bak_gen_restore_sql('20261217_project_market_model', 'r_projects_attachment');
-- =============================================================================
