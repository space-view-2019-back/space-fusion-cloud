-- =============================================================================
-- 库：space-fusion-biz-ops-new
-- 对象：public.b_projects（项目主表）、r_projects_task_source、r_projects_attachment
-- 依据：需求 V0.41 §4.4.3「创建项目字段（22 项）」、R34、F-TYPE-01、F-PRJ-02a～02d
--
-- 字段与列对照：
--   #1  日期            creation_date
--   #2  项目名称        project_name
--   #3  项目编号        project_number
--   #4  业务类型        business_type          枚举：1-航天技术应用-民品
--   #5  项目类型属性    project_type_attr      枚举：1-其他 2-研发 3-技改
--   #6  立项依据        establishment_basis
--   #7  任务来源        r_projects_task_source（子表，多值）
--   #8  承研单位        undertaking_unit
--   #9  项目负责人      project_leader_id
--   #10 经费渠道        funding_channel
--   #11 经费概算（万元） budget_estimate
--   #12 预计总成本（万元）estimated_total_cost
--   #13 预留费用（万元） reserved_cost / reserved_cost_calc
--   #14 研制开始时间    dev_start_date
--   #15 研制结束时间    dev_end_date
--   #16 时长（天）      dev_duration_days / dev_duration_days_calc
--   #17 交付物          deliverables
--   #18 项目启动时间    start_time
--   #19 项目类别        project_category       1=技术服务 2=产品销售
--   #20 进度安排        schedule_plan
--   #21 其他需要说明事项 other_notes
--   #22 附件明细        r_projects_attachment（子表，多文件）
--   补充运行字段：项目类型 project_type（1=开拓项目 2=立项项目）
--
-- 说明：本脚本自包含、可重复执行。
-- =============================================================================

BEGIN;

-- -----------------------------------------------------------------------------
-- ⓪ 删除废弃字段（R34 明确不保留）
--    先备份原值；若字段已删除则跳过备份
-- -----------------------------------------------------------------------------
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'project_abbreviation') THEN
        EXECUTE 'CREATE TABLE IF NOT EXISTS public.b_projects_bak_20261110 AS
                 SELECT id,
                        project_number,
                        project_abbreviation,
                        creator_user_id,
                        customer_name,
                        development_cycle,
                        project_background
                 FROM public.b_projects';
    END IF;
END $$;

ALTER TABLE public.b_projects
    DROP COLUMN IF EXISTS project_abbreviation,
    DROP COLUMN IF EXISTS creator_user_id,
    DROP COLUMN IF EXISTS customer_name,
    DROP COLUMN IF EXISTS development_cycle,
    DROP COLUMN IF EXISTS project_background;

-- -----------------------------------------------------------------------------
-- ① 列改造
--    funding_source     → funding_channel  经费渠道
--    project_attributes → 原为自由文本，无法映射数字枚举，备份后重建为 integer
--    project_category   → 原为型号类别（宇航/研发，型号同步写入），不再保留；
--                         备份后删除，#19 项目类别按 integer 枚举重新建列
-- -----------------------------------------------------------------------------
DO $$
BEGIN
    -- 仅当「旧列在、新列不在」时才改名，避免重复执行时报重名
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
        EXECUTE 'CREATE TABLE IF NOT EXISTS public.b_projects_attr_bak_20261110 AS
                 SELECT id, project_attributes FROM public.b_projects WHERE project_attributes IS NOT NULL';
        ALTER TABLE public.b_projects DROP COLUMN project_attributes;
    END IF;

    -- 旧的 project_category 为型号类别（非 integer），备份后删除
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'project_category' AND data_type <> 'integer') THEN
        EXECUTE 'CREATE TABLE IF NOT EXISTS public.b_projects_category_bak_20261110 AS
                 SELECT id, project_category FROM public.b_projects WHERE project_category IS NOT NULL';
        ALTER TABLE public.b_projects DROP COLUMN project_category;
    END IF;

    -- 兼容曾执行过「project_category 改名 model_category」版本的库
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'model_category') THEN
        EXECUTE 'CREATE TABLE IF NOT EXISTS public.b_projects_model_category_bak_20261110 AS
                 SELECT id, model_category FROM public.b_projects WHERE model_category IS NOT NULL';
        ALTER TABLE public.b_projects DROP COLUMN model_category;
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- ② 新增字段（字典字段统一 integer）
-- -----------------------------------------------------------------------------
ALTER TABLE public.b_projects
    -- #4 业务类型
    ADD COLUMN IF NOT EXISTS business_type        integer,
    -- #5 项目类型（项目类型属性）
    ADD COLUMN IF NOT EXISTS project_type_attr    integer,
    -- #8 承研单位
    ADD COLUMN IF NOT EXISTS undertaking_unit     varchar(200),
    -- #11 经费概算（万元）
    ADD COLUMN IF NOT EXISTS budget_estimate      numeric(18, 2),
    -- #12 预计总成本（万元）
    ADD COLUMN IF NOT EXISTS estimated_total_cost numeric(18, 2),
    -- #13 预留费用（万元）：生效值 + 系统计算值
    ADD COLUMN IF NOT EXISTS reserved_cost        numeric(18, 2),
    ADD COLUMN IF NOT EXISTS reserved_cost_calc   numeric(18, 2),
    -- #14 研制开始时间
    ADD COLUMN IF NOT EXISTS dev_start_date       date,
    -- #15 研制结束时间
    ADD COLUMN IF NOT EXISTS dev_end_date         date,
    -- #16 时长（天）：生效值 + 系统计算值
    ADD COLUMN IF NOT EXISTS dev_duration_days    integer,
    ADD COLUMN IF NOT EXISTS dev_duration_days_calc integer,
    -- #19 项目类别
    ADD COLUMN IF NOT EXISTS project_category     integer,
    -- #20 进度安排
    ADD COLUMN IF NOT EXISTS schedule_plan        text,
    -- 补充运行字段：项目类型（开拓项目 / 立项项目）
    ADD COLUMN IF NOT EXISTS project_type         integer;

-- -----------------------------------------------------------------------------
-- ③ 字段长度与 DTO 校验对齐
-- -----------------------------------------------------------------------------
ALTER TABLE public.b_projects
    ALTER COLUMN project_name    TYPE varchar(200),
    ALTER COLUMN project_number  TYPE varchar(100),
    ALTER COLUMN funding_channel TYPE varchar(100);

-- -----------------------------------------------------------------------------
-- ④ 子表：#7 任务来源（多值）、#22 附件明细（多文件）
-- -----------------------------------------------------------------------------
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
-- 兼容已按旧版本建过表的库
ALTER TABLE public.r_projects_attachment
    ADD COLUMN IF NOT EXISTS project_number varchar(100);
CREATE INDEX IF NOT EXISTS idx_r_projects_attachment_pid
    ON public.r_projects_attachment (project_id);

-- -----------------------------------------------------------------------------
-- ⑤ 表 / 列注释（字段名与来源列均为 §4.4.3 表格原文）
-- -----------------------------------------------------------------------------
COMMENT ON TABLE  public.r_projects_task_source IS '项目任务来源（多值子表）';
COMMENT ON COLUMN public.r_projects_task_source.project_id  IS '项目ID；必填，所属项目';
COMMENT ON COLUMN public.r_projects_task_source.source_name IS '任务来源；必填，委托方或需求提出方单位名称，最长200字，支持选择已有单位或新增自定义单位';
COMMENT ON COLUMN public.r_projects_task_source.sort_order  IS '排序号；非必填，按录入顺序升序，默认0';

COMMENT ON TABLE  public.r_projects_attachment IS '项目附件明细（多文件子表）';
COMMENT ON COLUMN public.r_projects_attachment.project_id     IS '项目ID；必填，所属项目';
COMMENT ON COLUMN public.r_projects_attachment.project_number IS '项目编号；必填，保存时的项目编号快照，用于附件与项目编号关联留痕';
COMMENT ON COLUMN public.r_projects_attachment.file_name      IS '文件名；非必填，最长255字';
COMMENT ON COLUMN public.r_projects_attachment.file_url       IS '文件访问地址；必填，文件上传后返回的访问地址，最长1000字';
COMMENT ON COLUMN public.r_projects_attachment.file_size      IS '文件大小（字节）；非必填';
COMMENT ON COLUMN public.r_projects_attachment.sort_order     IS '排序号；非必填，按上传顺序升序，默认0';

COMMENT ON COLUMN public.b_projects.creation_date            IS '日期；必填，单据或立项记录的填报日期，默认当天可修改，用于检索与归集口径';
COMMENT ON COLUMN public.b_projects.project_name             IS '项目名称；必填，项目全称，用于立项与合同对应，最长200字';
COMMENT ON COLUMN public.b_projects.project_number           IS '项目编号；必填，全系统唯一，作为财经侧项目对照键，最长100字';
COMMENT ON COLUMN public.b_projects.business_type            IS '业务类型；必填，按公司业务分类归口（领域与属性组合）；枚举：1-航天技术应用-民品';
COMMENT ON COLUMN public.b_projects.project_type_attr        IS '项目类型属性；必填，项目性质分类，与项目类型（开拓项目/立项项目）为不同维度；枚举：1-其他，2-研发，3-技改';
COMMENT ON COLUMN public.b_projects.establishment_basis      IS '立项依据；必填，项目立项所依据的合同、批复或任务书，最长500字，可关联附件';
COMMENT ON COLUMN public.b_projects.undertaking_unit         IS '承研单位；必填，实际承担研制任务的单位，最长200字';
COMMENT ON COLUMN public.b_projects.project_leader_id        IS '项目负责人；必填，项目第一责任人，创建项目时绑定，用于审批节点解析、看板与数据范围';
COMMENT ON COLUMN public.b_projects.funding_channel          IS '经费渠道；必填，经费的出资方向或渠道，最长100字，可与任务来源并存';
COMMENT ON COLUMN public.b_projects.budget_estimate          IS '经费概算（万元）；必填，项目立项批准的预算总额，≥0，精度2位小数';
COMMENT ON COLUMN public.b_projects.estimated_total_cost     IS '预计总成本（万元）；必填，测算的项目总成本，≥0，精度2位小数';
COMMENT ON COLUMN public.b_projects.reserved_cost            IS '预留费用（万元）；必填，概算与成本的差额，作为风险及机动预留，默认按经费概算-预计总成本计算，允许人工修正';
COMMENT ON COLUMN public.b_projects.reserved_cost_calc       IS '预留费用（万元）系统计算值；系统写入，不参与人工修正，与修正值并存留痕';
COMMENT ON COLUMN public.b_projects.dev_start_date           IS '研制开始时间；必填，研制工作正式启动日期，须小于等于研制结束时间';
COMMENT ON COLUMN public.b_projects.dev_end_date             IS '研制结束时间；必填，研制工作计划完成日期，须大于等于研制开始时间';
COMMENT ON COLUMN public.b_projects.dev_duration_days        IS '时长（天）；必填，研制周期自然天数，默认按研制结束时间-研制开始时间计算（含首尾两日），允许人工修正';
COMMENT ON COLUMN public.b_projects.dev_duration_days_calc   IS '时长（天）系统计算值；系统写入，不参与人工修正，与修正值并存留痕';
COMMENT ON COLUMN public.b_projects.deliverables             IS '交付物；必填，需向委托方交付的成果或服务，最长500字';
COMMENT ON COLUMN public.b_projects.start_time               IS '项目启动时间；非必填，项目实际开工或执行启动日期，默认取研制开始时间';
COMMENT ON COLUMN public.b_projects.project_category         IS '项目类别；必填，合同或业务性质分类；枚举：1-技术服务，2-产品销售';
COMMENT ON COLUMN public.b_projects.schedule_plan            IS '进度安排；非必填，关键交付节点与质量保障约定，最长1000字';
COMMENT ON COLUMN public.b_projects.other_notes              IS '其他需要说明的事项；非必填，特殊约定、风险提示等补充说明，最长1000字';
COMMENT ON COLUMN public.b_projects.project_type             IS '项目类型；必填，决定是否可编制项目预算与默认立项审批链终审人；枚举：1-开拓项目，2-立项项目';

COMMIT;


-- =============================================================================
-- 可选：项目编号唯一约束（代码已做前后端双校验，此处为库级兜底）
-- =============================================================================
-- CREATE UNIQUE INDEX IF NOT EXISTS uk_projects_project_number
--     ON public.b_projects (project_number)
--     WHERE del_flag = 0;


-- =============================================================================
-- 回滚参考
-- =============================================================================
-- DROP TABLE IF EXISTS public.r_projects_task_source;
-- DROP TABLE IF EXISTS public.r_projects_attachment;
-- ALTER TABLE public.b_projects
--     DROP COLUMN IF EXISTS project_type,
--     DROP COLUMN IF EXISTS business_type,
--     DROP COLUMN IF EXISTS project_type_attr,
--     DROP COLUMN IF EXISTS project_category,
--     DROP COLUMN IF EXISTS undertaking_unit,
--     DROP COLUMN IF EXISTS budget_estimate,
--     DROP COLUMN IF EXISTS estimated_total_cost,
--     DROP COLUMN IF EXISTS reserved_cost,
--     DROP COLUMN IF EXISTS reserved_cost_calc,
--     DROP COLUMN IF EXISTS dev_start_date,
--     DROP COLUMN IF EXISTS dev_end_date,
--     DROP COLUMN IF EXISTS dev_duration_days,
--     DROP COLUMN IF EXISTS dev_duration_days_calc,
--     DROP COLUMN IF EXISTS schedule_plan;
-- ALTER TABLE public.b_projects ADD COLUMN project_attributes text;
-- ALTER TABLE public.b_projects RENAME COLUMN funding_channel TO funding_source;
-- 原型号类别列（varchar）可按备份表恢复
-- ALTER TABLE public.b_projects ADD COLUMN project_category varchar(20);
-- UPDATE public.b_projects p SET project_category = b.project_category
--     FROM public.b_projects_category_bak_20261110 b WHERE b.id = p.id;
-- ALTER TABLE public.b_projects
--     ADD COLUMN project_abbreviation varchar(100),
--     ADD COLUMN creator_user_id      varchar(100),
--     ADD COLUMN customer_name        varchar(50),
--     ADD COLUMN development_cycle    varchar(100),
--     ADD COLUMN project_background   text;


-- =============================================================================
-- 增补（2026-11-12）：字典字段 integer → varchar
-- -----------------------------------------------------------------------------
-- 背景：业务类型（business_type）、项目类型属性（project_type_attr）、
--       项目类别（project_category）改为字典维护，后端以 String 接收，存 d_custom_dict.value；
--       项目类型（project_type：开拓/立项）仍为业务枚举，保持 integer 不动。
-- 说明：本段为在原脚本之后追加的增量脚本，可单独执行；重复执行无副作用。
--       注意：不要整篇重跑本文件 —— 上方 ① 中「旧 project_category 非 integer 即备份删除」
--       的判定会把本段改造后的 varchar 列连同数据一并删除。
-- =============================================================================
BEGIN;

ALTER TABLE public.b_projects
    ALTER COLUMN business_type     TYPE varchar(100) USING business_type::text,
    ALTER COLUMN project_type_attr TYPE varchar(100) USING project_type_attr::text,
    ALTER COLUMN project_category  TYPE varchar(100) USING project_category::text;

COMMENT ON COLUMN public.b_projects.business_type     IS '业务类型；必填，按公司业务分类归口（领域与属性组合）；存字典值 d_custom_dict.value';
COMMENT ON COLUMN public.b_projects.project_type_attr IS '项目类型属性；必填，项目性质分类，与项目类型（开拓项目/立项项目）为不同维度；存字典值 d_custom_dict.value';
COMMENT ON COLUMN public.b_projects.project_category  IS '项目类别；必填，合同或业务性质分类；存字典值 d_custom_dict.value';

COMMIT;

-- -----------------------------------------------------------------------------
-- 存量码值转换：仅当字典 d_custom_dict.value 与旧码值（1/2/3）不一致时才需要，按实际字典值执行
-- -----------------------------------------------------------------------------
-- UPDATE public.b_projects SET business_type     = '航天技术应用-民品' WHERE business_type     = '1';
-- UPDATE public.b_projects SET project_type_attr = '其他'             WHERE project_type_attr = '1';
-- UPDATE public.b_projects SET project_type_attr = '研发'             WHERE project_type_attr = '2';
-- UPDATE public.b_projects SET project_type_attr = '技改'             WHERE project_type_attr = '3';
-- UPDATE public.b_projects SET project_category  = '技术服务'         WHERE project_category  = '1';
-- UPDATE public.b_projects SET project_category  = '产品销售'         WHERE project_category  = '2';

-- -----------------------------------------------------------------------------
-- 增补回滚参考：需列中数据均为数字字符串时才可回退
-- -----------------------------------------------------------------------------
-- ALTER TABLE public.b_projects
--     ALTER COLUMN business_type     TYPE integer USING business_type::integer,
--     ALTER COLUMN project_type_attr TYPE integer USING project_type_attr::integer,
--     ALTER COLUMN project_category  TYPE integer USING project_category::integer;


-- =============================================================================
-- 增补（2026-11-13）：合同性质（b_contracts.contract_nature）长度放宽
-- -----------------------------------------------------------------------------
-- 背景：ContractNatureEnum 通过 @EnumValue 以字符串落库，取值为
--       RECEIVABLE（10 字符）/ EXPENDITURE（11 字符）；原列定义为 varchar(10)，
--       导致「项目付款合同」插入时报错：对于可变字符类型来说，值太长了(10)。
-- 说明：本段为增量脚本，可单独执行；重复执行无副作用。
-- =============================================================================
BEGIN;

ALTER TABLE public.b_contracts
    ALTER COLUMN contract_nature TYPE varchar(30) USING contract_nature::text;

COMMENT ON COLUMN public.b_contracts.contract_nature
    IS '项目合同类型；固定两类：项目收款合同、项目付款合同';

COMMIT;

-- -----------------------------------------------------------------------------
-- 增补回滚参考
-- -----------------------------------------------------------------------------
-- ALTER TABLE public.b_contracts
--     ALTER COLUMN contract_nature TYPE varchar(10) USING contract_nature::text;


-- =============================================================================
-- 增补（2026-11-19）：删除项目类别（b_projects.project_category）
-- -----------------------------------------------------------------------------
-- 背景：项目类别字段整体下线，前端不再录入、展示与筛选；
--       实体 BProjects.projectCategory 及 ProjectCreateDTO / ProjectPageQueryDTO /
--       ProjectVO / ProjectPageVO、BProjectsMapper.listPage 查询条件已同步移除。
-- 说明：本段为增量脚本，可单独执行；重复执行无副作用。
--       如需保留存量数据，请先备份：CREATE TABLE b_projects_category_bak AS
--       SELECT id, project_category FROM public.b_projects;
-- =============================================================================
BEGIN;

ALTER TABLE public.b_projects
    DROP COLUMN IF EXISTS project_category;

COMMIT;

-- -----------------------------------------------------------------------------
-- 增补回滚参考（仅恢复列结构，历史数据需从备份表回填）
-- -----------------------------------------------------------------------------
-- ALTER TABLE public.b_projects ADD COLUMN IF NOT EXISTS project_category varchar(100);

