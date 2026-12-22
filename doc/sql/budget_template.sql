-- =============================================================================
-- 项目预算模板化改造
--   1. 新增「项目预算模板」表 b_budget_template（模板名称自由维护）
--   2. b_budget_config.budget_type   → b_budget_config.budget_template_id
--   3. b_budget_scheme.budget_type   → b_budget_scheme.budget_template_id
--
-- 数据映射（关键，顺序不能反）：
--   原 budget_type = 0（项目）  →  budget_template_id = 1（默认模板「项目全流程预算」）
--   原 budget_type = 1（部门）  →  budget_template_id = -1（历史部门数据，已废弃）
--   注意：-1 不是真实模板，只作为「历史部门数据」的标记，任何按模板查询的界面都
--        不会出现；一期不做部门预算，若不需要留痕可直接 DELETE。
--   顺序必须先处理 1 → -1，再处理 0 → 1；反过来会把全部数据都改成 -1。
--
-- 说明：直接重构，不做历史数据兼容；本脚本假设旧列 budget_type 仍然存在。
--      模板 ID 约定默认模板为 1（不要用 0，0 是科目树根节点 parent_id）。
--
-- 备份方式（2026-12-21 统一改造）：
--   备份不再新建 public.b_budget_*_bak_YYYYMMDD 散表，改为调用统一快照函数，
--   数据集中落在 bak_snapshot_header / bak_table_schema / bak_table_data 三张表。
--   前置：先执行 doc/sql/db_backup_common.sql
-- 作者：Wh  日期：2026-11-16
-- =============================================================================

-- -----------------------------------------------------------------------------
-- ① 项目预算模板表
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.b_budget_template
(
    id         bigint      NOT NULL,
    name       varchar(50) NOT NULL,
    remark     varchar(200),
    sort       integer     DEFAULT 0,
    created_at timestamp,
    created_by bigint,
    updated_at timestamp,
    updated_by bigint,
    del_flag   integer     DEFAULT 0,
    CONSTRAINT pk_b_budget_template PRIMARY KEY (id)
);

COMMENT ON TABLE public.b_budget_template IS '项目预算模板；预算科目树（b_budget_config）按模板归属，一棵科目树属于一个模板';

SELECT public.set_comment('b_budget_template', 'id', '主键ID（雪花算法）；默认模板约定为 1');
SELECT public.set_comment('b_budget_template', 'name', '模板名称；必填，唯一，最长50字');
SELECT public.set_comment('b_budget_template', 'remark', '模板说明；非必填，最长200字');
SELECT public.set_comment('b_budget_template', 'sort', '排序；升序');
SELECT public.set_comment('b_budget_template', 'created_at', '添加时间');
SELECT public.set_comment('b_budget_template', 'created_by', '添加人ID');
SELECT public.set_comment('b_budget_template', 'updated_at', '修改时间');
SELECT public.set_comment('b_budget_template', 'updated_by', '修改人ID');
SELECT public.set_comment('b_budget_template', 'del_flag', '删除标识：0-正常，1-删除');

CREATE UNIQUE INDEX IF NOT EXISTS uk_b_budget_template_name
    ON public.b_budget_template (name);

-- -----------------------------------------------------------------------------
-- ② 默认模板（原有项目科目树全部归入该模板）
-- -----------------------------------------------------------------------------
INSERT INTO public.b_budget_template (id, name, remark, sort, created_at, del_flag)
VALUES (1, '项目全流程预算', '默认项目预算模板（承接原 budget_type = 0 的科目树）', 1, now(), 0)
ON CONFLICT (id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- ③ b_budget_config：budget_type(smallint 0项目/1部门) → budget_template_id(bigint)
--    整段用 rename 守卫，重复执行不会再次改动数据
-- -----------------------------------------------------------------------------
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_budget_config'
                 AND column_name = 'budget_type')
       AND NOT EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_budget_config'
                 AND column_name = 'budget_template_id') THEN

        -- 改名前整表快照（统一备份表，不建散表）
        PERFORM public.bak_snapshot('20261116_budget_template', 'b_budget_config');

        ALTER TABLE public.b_budget_config RENAME COLUMN budget_type TO budget_template_id;
    END IF;
END $$;

-- 类型统一为 bigint（与 b_budget_template.id 对齐）
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_budget_config'
                 AND column_name = 'budget_template_id'
                 AND data_type <> 'bigint') THEN
        ALTER TABLE public.b_budget_config
            ALTER COLUMN budget_template_id TYPE bigint USING budget_template_id::bigint;
    END IF;
END $$;

ALTER TABLE public.b_budget_config
    ALTER COLUMN budget_template_id SET NOT NULL;

SELECT public.set_comment('b_budget_config', 'budget_template_id', '项目预算模板ID（b_budget_template.id），科目树按模板隔离；-1 为历史部门科目树（一期不做部门预算，已废弃）');

CREATE INDEX IF NOT EXISTS idx_b_budget_config_template
    ON public.b_budget_config (budget_template_id, parent_id, sort);

-- -----------------------------------------------------------------------------
-- ④ b_budget_scheme：budget_type → budget_template_id（同一套映射规则）
--    部门预算单据保留历史，置 -1 并逻辑删除
-- -----------------------------------------------------------------------------
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_budget_scheme'
                 AND column_name = 'budget_type')
       AND NOT EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_budget_scheme'
                 AND column_name = 'budget_template_id') THEN

        -- 改名前整表快照（统一备份表，不建散表）
        PERFORM public.bak_snapshot('20261116_budget_template', 'b_budget_scheme');

        ALTER TABLE public.b_budget_scheme RENAME COLUMN budget_type TO budget_template_id;
    END IF;
END $$;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_budget_scheme'
                 AND column_name = 'budget_template_id'
                 AND data_type <> 'bigint') THEN
        ALTER TABLE public.b_budget_scheme
            ALTER COLUMN budget_template_id TYPE bigint USING budget_template_id::bigint;
    END IF;
END $$;

SELECT public.set_comment('b_budget_scheme', 'budget_template_id', '项目预算模板ID（b_budget_template.id）；预算编制时选择，科目行由模板带出；-1 为历史部门预算单据');

CREATE INDEX IF NOT EXISTS idx_b_budget_scheme_template
    ON public.b_budget_scheme (budget_template_id);

-- -----------------------------------------------------------------------------
-- ⑤ 存量数据迁移（幂等，可单独执行这一段）
--     原 budget_type = 0（项目）→ budget_template_id = 1（默认模板）
--     原 budget_type = 1（部门）→ budget_template_id = -1（历史部门数据，已废弃）
--
--  守卫：仅当表中仍存在旧值 0 时才迁移。
--       已迁移过的库不存在 0，重复执行会被整体跳过，
--       不会把已经迁好的 1 再次打成 -1。
--  顺序：必须先 1 → -1，再 0 → 1，顺序反了会把整棵树都打成 -1。
-- -----------------------------------------------------------------------------
-- 纯 SQL 实现（不使用 DO 块，避免部分客户端无法解析 $$）
-- 幂等靠「EXISTS 旧值 0」守卫：迁完表里就没有 0，重复执行命中 0 行

-- 兜底快照（④ 段已快照过则自动跳过，不重复写入）
SELECT public.bak_snapshot('20261116_budget_template', 'b_budget_config');
SELECT public.bak_snapshot('20261116_budget_template', 'b_budget_scheme');

-- ① 科目树：原部门（1）→ -1，先执行，靠 EXISTS 防止重复执行误伤
UPDATE public.b_budget_config
SET budget_template_id = -1
WHERE budget_template_id = 1
  AND EXISTS (SELECT 1 FROM public.b_budget_config WHERE budget_template_id = 0);

-- ① 科目树：原项目（0）→ 默认模板 1
UPDATE public.b_budget_config
SET budget_template_id = 1
WHERE budget_template_id = 0;

-- ② 预算单据：原部门预算 → -1 并逻辑删除（保留历史）
UPDATE public.b_budget_scheme
SET budget_template_id = -1, del_flag = 1
WHERE budget_template_id = 1
  AND EXISTS (SELECT 1 FROM public.b_budget_scheme WHERE budget_template_id = 0);

-- ② 预算单据：原项目预算 → 默认模板 1
UPDATE public.b_budget_scheme
SET budget_template_id = 1
WHERE budget_template_id = 0;

-- -----------------------------------------------------------------------------
-- ⑥ 执行后校验（期望：1 = 迁移后的项目树，-1 = 历史部门树，不应再有 0 / NULL）
-- -----------------------------------------------------------------------------
-- SELECT budget_template_id, count(*) FROM public.b_budget_config GROUP BY budget_template_id ORDER BY 1;
-- SELECT budget_template_id, del_flag, count(*) FROM public.b_budget_scheme GROUP BY budget_template_id, del_flag ORDER BY 1;
