-- =============================================================================
-- 项目预算按「项目预算完成分析表」改造：年度化 + 导入 + 结构化明细 + 分析表
--   1. b_budget_template 增加 project_type（1 开拓项目 / 2 立项项目）
--   2. b_budget_config   增加 code / allow_detail / match_alias
--   3. b_budget_scheme   增加 budget_year / data_scope，并按「项目+年度」唯一
--   4. 新增 b_budget_scheme_item   预算明细（一级科目 + 动态明细，落结构化数据）
--   5. 新增 b_budget_import_batch  导入批次（多次导入的版本留痕）
--   6. 新增 b_budget_detail_dict   常用明细字典（导入自动积累，供下拉/自动补全）
--   7. 预置「开拓项目预算模板」「立项项目预算模板」两套科目树
--
-- 说明：
--   * 预研项目 = 开拓项目（ProjectTypeEnum.DEVELOPMENT = 1）
--   * 型号项目 = 立项项目（ProjectTypeEnum.ESTABLISHED = 2）
--   * 模板只维护一级科目；二级明细（材料费-星敏感器等）不入模板，
--     由 allow_detail = 1 的一级科目承载，作为填报数据落在 b_budget_scheme_item。
--   * 部门费 / 归口费用 不导入，不建模板。
--
-- 作者：Wh  日期：2026-11-18
-- =============================================================================

-- -----------------------------------------------------------------------------
-- ① 模板：适用项目类型
-- -----------------------------------------------------------------------------
ALTER TABLE public.b_budget_template
    ADD COLUMN IF NOT EXISTS project_type smallint;

COMMENT ON COLUMN public.b_budget_template.project_type IS '适用项目类型：1-开拓项目（预研），2-立项项目（型号），NULL-通用';

-- -----------------------------------------------------------------------------
-- ② 科目：导入匹配编码 / 是否允许动态明细 / 别名
-- -----------------------------------------------------------------------------
ALTER TABLE public.b_budget_config
    ADD COLUMN IF NOT EXISTS code varchar(64);

ALTER TABLE public.b_budget_config
    ADD COLUMN IF NOT EXISTS allow_detail smallint DEFAULT 0;

ALTER TABLE public.b_budget_config
    ADD COLUMN IF NOT EXISTS match_alias varchar(300);

COMMENT ON COLUMN public.b_budget_config.code IS '科目编码（模板内唯一），导入优先按编码匹配';
COMMENT ON COLUMN public.b_budget_config.allow_detail IS '是否允许挂动态明细：1-允许（明细不入模板，落 b_budget_scheme_item），0-不允许';
COMMENT ON COLUMN public.b_budget_config.match_alias IS '导入匹配别名，多个用 | 分隔（如：发运运杂费|发运运杂费用）';

CREATE UNIQUE INDEX IF NOT EXISTS uk_b_budget_config_code
    ON public.b_budget_config (budget_template_id, code)
    WHERE code IS NOT NULL;

-- 可选（推荐）：b_budget_config 是历史表，可能没有 id 上的主键，
-- 导致 ON CONFLICT (id) 不可用，也让 MyBatis-Plus 的按 id 更新存在风险。
-- 如提示存在重复 id，先清理重复数据再执行。
-- CREATE UNIQUE INDEX IF NOT EXISTS uk_b_budget_config_id ON public.b_budget_config (id);

-- -----------------------------------------------------------------------------
-- ③ 预算单据：年度 + 口径
-- -----------------------------------------------------------------------------
ALTER TABLE public.b_budget_scheme
    ADD COLUMN IF NOT EXISTS budget_year smallint;

ALTER TABLE public.b_budget_scheme
    ADD COLUMN IF NOT EXISTS data_scope smallint DEFAULT 1;

COMMENT ON COLUMN public.b_budget_scheme.budget_year IS '预算年度；一年一个项目一张预算单';
COMMENT ON COLUMN public.b_budget_scheme.data_scope IS '数据口径：1-项目预算，2-部门/归口预算（本期不导入，预留）';

-- 存量单据归到创建年度（没有 created_at 的退回当前年度）
UPDATE public.b_budget_scheme
SET budget_year = COALESCE(EXTRACT(YEAR FROM created_at)::smallint,
                           EXTRACT(YEAR FROM now())::smallint)
WHERE budget_year IS NULL;

UPDATE public.b_budget_scheme
SET data_scope = 1
WHERE data_scope IS NULL;

-- 同一项目同一年度多张有效单据时，只保留最新一张（其余逻辑删除，数据仍在表里）
WITH ranked AS (SELECT id,
                       row_number() OVER (PARTITION BY project_id, budget_year, data_scope
                           ORDER BY created_at DESC NULLS LAST, id DESC) AS rn
                FROM public.b_budget_scheme
                WHERE del_flag = 0)
UPDATE public.b_budget_scheme s
SET del_flag = 1
FROM ranked r
WHERE s.id = r.id
  AND r.rn > 1;

-- 同一项目同一年度只允许一张有效预算单
CREATE UNIQUE INDEX IF NOT EXISTS uk_b_budget_scheme_project_year
    ON public.b_budget_scheme (project_id, budget_year, data_scope)
    WHERE del_flag = 0;

CREATE INDEX IF NOT EXISTS idx_b_budget_scheme_year
    ON public.b_budget_scheme (budget_year, data_scope);

-- -----------------------------------------------------------------------------
-- ④ 预算明细（一级科目 + 动态明细）
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.b_budget_scheme_item
(
    id                 bigint  NOT NULL,
    scheme_id          bigint  NOT NULL,
    project_id         bigint  NOT NULL,
    budget_year        smallint NOT NULL,
    budget_template_id bigint,
    config_id          bigint,
    config_path        varchar(500),
    detail_name        varchar(200),
    level              smallint DEFAULT 2,
    amount             numeric(20, 2),
    exec_amount        numeric(20, 2),
    source             smallint DEFAULT 1,
    import_batch_id    bigint,
    sort               integer  DEFAULT 0,
    created_at         timestamp,
    created_by         bigint,
    updated_at         timestamp,
    updated_by         bigint,
    del_flag           integer  DEFAULT 0,
    CONSTRAINT pk_b_budget_scheme_item PRIMARY KEY (id)
);

COMMENT ON TABLE public.b_budget_scheme_item IS '项目预算明细：一个项目×年度×一级科目（+动态明细）一行；导入与手工修改共用';
COMMENT ON COLUMN public.b_budget_scheme_item.config_id IS '命中的模板科目（一级科目）ID，NULL 表示未匹配（仅历史数据）';
COMMENT ON COLUMN public.b_budget_scheme_item.config_path IS '科目路径快照，如「材料费」「材料费/星敏感器」';
COMMENT ON COLUMN public.b_budget_scheme_item.detail_name IS '动态明细名，如「星敏感器」；为空表示直接挂在一级科目上';
COMMENT ON COLUMN public.b_budget_scheme_item.amount IS '本年预算数';
COMMENT ON COLUMN public.b_budget_scheme_item.exec_amount IS '完成数（已执行），一期只取导入 Excel 的静态快照';
COMMENT ON COLUMN public.b_budget_scheme_item.source IS '数据来源：1-Excel导入，2-手工填报';
COMMENT ON COLUMN public.b_budget_scheme_item.import_batch_id IS '最近一次写入的导入批次ID';

CREATE INDEX IF NOT EXISTS idx_b_budget_item_scheme
    ON public.b_budget_scheme_item (scheme_id, config_id);

CREATE INDEX IF NOT EXISTS idx_b_budget_item_year
    ON public.b_budget_scheme_item (budget_year, project_id);

-- -----------------------------------------------------------------------------
-- ⑤ 导入批次（多次导入的版本留痕）
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.b_budget_import_batch
(
    id             bigint NOT NULL,
    budget_year    smallint NOT NULL,
    version_no     integer  DEFAULT 1,
    budget_template_id bigint,
    dept_name      varchar(100),
    file_name      varchar(255),
    file_md5       varchar(64),
    import_mode    smallint DEFAULT 1,
    status         smallint DEFAULT 1,
    total_rows     integer  DEFAULT 0,
    matched_rows   integer  DEFAULT 0,
    skipped_rows   integer  DEFAULT 0,
    project_count  integer  DEFAULT 0,
    diff_json      text,
    error_json     text,
    created_at     timestamp,
    created_by     bigint,
    updated_at     timestamp,
    updated_by     bigint,
    del_flag       integer  DEFAULT 0,
    CONSTRAINT pk_b_budget_import_batch PRIMARY KEY (id)
);

COMMENT ON TABLE public.b_budget_import_batch IS '预算导入批次：每次导入一条，同年 version_no 递增；用于导入历史、重复文件提示与差异追踪';
COMMENT ON COLUMN public.b_budget_import_batch.import_mode IS '导入模式：1-整单覆盖，2-仅覆盖 Excel 中出现的科目';
COMMENT ON COLUMN public.b_budget_import_batch.status IS '状态：1-成功，2-部分成功（存在未匹配项目），3-失败';
COMMENT ON COLUMN public.b_budget_import_batch.diff_json IS '差异摘要JSON：新增/变更/删除行数';
COMMENT ON COLUMN public.b_budget_import_batch.error_json IS '未匹配项目/科目与警告明细JSON';

CREATE INDEX IF NOT EXISTS idx_b_budget_import_batch_year
    ON public.b_budget_import_batch (budget_year, created_at);

-- -----------------------------------------------------------------------------
-- ⑥ 常用明细字典
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.b_budget_detail_dict
(
    id           bigint NOT NULL,
    budget_template_id bigint,
    config_id    bigint,
    detail_name  varchar(200) NOT NULL,
    use_count    integer DEFAULT 0,
    last_used_at timestamp,
    created_at   timestamp,
    created_by   bigint,
    updated_at   timestamp,
    updated_by   bigint,
    del_flag     integer DEFAULT 0,
    CONSTRAINT pk_b_budget_detail_dict PRIMARY KEY (id)
);

COMMENT ON TABLE public.b_budget_detail_dict IS '常用明细字典：导入/手工填写过的明细名自动积累，供下拉与自动补全';

CREATE UNIQUE INDEX IF NOT EXISTS uk_b_budget_detail_dict
    ON public.b_budget_detail_dict (budget_template_id, config_id, detail_name)
    WHERE del_flag = 0;

-- -----------------------------------------------------------------------------
-- ⑦ 预置模板：开拓项目（预研）/ 立项项目（型号）
--    一级科目相同，差异只在 project_type；明细一律由 allow_detail 承载
-- -----------------------------------------------------------------------------
-- 注意：b_budget_config 是历史表，可能没有 id 上的主键/唯一约束，
--      因此这里统一用 INSERT ... WHERE NOT EXISTS 保证可重复执行，
--      不依赖 ON CONFLICT（否则会报「没有匹配 ON CONFLICT 说明的唯一或排除约束」）。

INSERT INTO public.b_budget_template (id, name, remark, sort, project_type, created_at, del_flag)
SELECT v.id, v.name, v.remark, v.sort, v.project_type, v.created_at, v.del_flag
FROM (VALUES (2::bigint, '开拓项目预算模板', '预研项目口径：一级科目 + 动态明细；明细不入模板',
              2, 1::smallint, now(), 0)) AS v(id, name, remark, sort, project_type, created_at, del_flag)
WHERE NOT EXISTS (SELECT 1 FROM public.b_budget_template t WHERE t.id = v.id);

INSERT INTO public.b_budget_template (id, name, remark, sort, project_type, created_at, del_flag)
SELECT v.id, v.name, v.remark, v.sort, v.project_type, v.created_at, v.del_flag
FROM (VALUES (3::bigint, '立项项目预算模板', '型号项目口径：一级科目 + 动态明细；明细不入模板',
              3, 2::smallint, now(), 0)) AS v(id, name, remark, sort, project_type, created_at, del_flag)
WHERE NOT EXISTS (SELECT 1 FROM public.b_budget_template t WHERE t.id = v.id);

-- 开拓项目模板科目（模板2）
INSERT INTO public.b_budget_config (id, budget_template_id, config_type, parent_id, name, sort, level, code, allow_detail, match_alias)
SELECT v.id, v.budget_template_id, v.config_type, v.parent_id, v.name, v.sort, v.level, v.code, v.allow_detail, v.match_alias
FROM (VALUES
    (2001::bigint, 2::bigint, 0::smallint, 0::bigint, '材料费',     1,  1::smallint, 'KF01', 1::smallint, NULL::varchar),
    (2002, 2, 0, 0, '外协费',     2,  1, 'KF02', 1, '外协加工费'),
    (2003, 2, 0, 0, '专用费',     3,  1, 'KF03', 1, NULL),
    (2004, 2, 0, 0, '差旅费',     4,  1, 'KF04', 0, NULL),
    (2005, 2, 0, 0, '会议费',     5,  1, 'KF05', 0, NULL),
    (2006, 2, 0, 0, '评审费',     6,  1, 'KF06', 0, '鉴定费'),
    (2007, 2, 0, 0, '专家咨询费', 7,  1, 'KF07', 0, '咨询费'),
    (2008, 2, 0, 0, '发运运杂',   8,  1, 'KF08', 0, '发运运杂费|运杂费|发运运费'),
    (2009, 2, 0, 0, '组织协调费', 9,  1, 'KF09', 0, '组织协调费用'),
    (2010, 2, 0, 0, '试验费',     10, 1, 'KF10', 0, NULL),
    (2011, 2, 0, 0, '不可预见费', 11, 1, 'KF11', 0, NULL),
    (2012, 2, 0, 0, '其他费用',   12, 1, 'KF12', 0, '其他')
) AS v(id, budget_template_id, config_type, parent_id, name, sort, level, code, allow_detail, match_alias)
WHERE NOT EXISTS (SELECT 1 FROM public.b_budget_config c WHERE c.id = v.id);

-- 立项项目模板科目（模板3）
INSERT INTO public.b_budget_config (id, budget_template_id, config_type, parent_id, name, sort, level, code, allow_detail, match_alias)
SELECT v.id, v.budget_template_id, v.config_type, v.parent_id, v.name, v.sort, v.level, v.code, v.allow_detail, v.match_alias
FROM (VALUES
    (3001::bigint, 3::bigint, 0::smallint, 0::bigint, '材料费',     1,  1::smallint, 'LX01', 1::smallint, NULL::varchar),
    (3002, 3, 0, 0, '外协费',     2,  1, 'LX02', 1, '外协加工费'),
    (3003, 3, 0, 0, '专用费',     3,  1, 'LX03', 1, NULL),
    (3004, 3, 0, 0, '差旅费',     4,  1, 'LX04', 0, NULL),
    (3005, 3, 0, 0, '会议费',     5,  1, 'LX05', 0, NULL),
    (3006, 3, 0, 0, '评审费',     6,  1, 'LX06', 0, '鉴定费'),
    (3007, 3, 0, 0, '专家咨询费', 7,  1, 'LX07', 0, '咨询费'),
    (3008, 3, 0, 0, '发运运杂',   8,  1, 'LX08', 0, '发运运杂费|运杂费|发运运费'),
    (3009, 3, 0, 0, '组织协调费', 9,  1, 'LX09', 0, '组织协调费用'),
    (3010, 3, 0, 0, '试验费',     10, 1, 'LX10', 0, NULL),
    (3011, 3, 0, 0, '不可预见费', 11, 1, 'LX11', 0, NULL),
    (3012, 3, 0, 0, '其他费用',   12, 1, 'LX12', 0, '其他')
) AS v(id, budget_template_id, config_type, parent_id, name, sort, level, code, allow_detail, match_alias)
WHERE NOT EXISTS (SELECT 1 FROM public.b_budget_config c WHERE c.id = v.id);

-- 已初始化过的环境补齐科目别名（上面 INSERT 只补不存在的行，改不到历史数据）
UPDATE public.b_budget_config
SET match_alias = '发运运杂费|运杂费|发运运费'
WHERE name = '发运运杂'
  AND (match_alias IS NULL OR match_alias NOT LIKE '%发运运费%');

-- -----------------------------------------------------------------------------
-- ⑧ 执行后校验
-- -----------------------------------------------------------------------------
-- SELECT id, name, project_type FROM public.b_budget_template ORDER BY sort;
-- SELECT budget_template_id, count(*) FROM public.b_budget_config GROUP BY budget_template_id ORDER BY 1;
-- SELECT project_id, budget_year, count(*) FROM public.b_budget_scheme WHERE del_flag = 0 GROUP BY 1, 2 HAVING count(*) > 1;
