-- =============================================================================
-- 库：space-fusion-biz-ops-new
-- 变更：在研项目（并入项目主表 b_projects）新增 5 个非必填金额字段
--       已收款、到期未收款、直接成本支出、人工支出、间接分摊支出
-- 依据：需求确认（2026-12-22）——在研项目除「上限额」外还需登记实际发生额与回款额。
--
-- 说明：
--   1. 本脚本自包含、可重复执行；
--   2. 金额单位统一为「万元」，精度 numeric(18,2)；
--   3. 全部字段可空：为空表示未填写（非在研项目恒为 NULL）；
--   4. 与既有「上限额」字段（direct_cost_limit / labor_cost_limit /
--      indirect_allocation_limit）一一对应但语义不同：上限额是计划值，本脚本
--      新增的 *_amount 是实际发生值。
-- =============================================================================

BEGIN;

-- -----------------------------------------------------------------------------
-- ① b_projects 增加在研实际发生额 / 回款额字段（可空）
-- -----------------------------------------------------------------------------
ALTER TABLE public.b_projects
    ADD COLUMN IF NOT EXISTS received_amount numeric(18, 2),
    ADD COLUMN IF NOT EXISTS due_unreceived_amount numeric(18, 2),
    ADD COLUMN IF NOT EXISTS direct_cost_amount numeric(18, 2),
    ADD COLUMN IF NOT EXISTS labor_cost_amount numeric(18, 2),
    ADD COLUMN IF NOT EXISTS indirect_allocation_amount numeric(18, 2);

COMMENT ON COLUMN public.b_projects.received_amount             IS '已收款（万元）；在研项目填写；为空表示未填写';
COMMENT ON COLUMN public.b_projects.due_unreceived_amount       IS '到期未收款（万元）；在研项目填写；为空表示未填写';
COMMENT ON COLUMN public.b_projects.direct_cost_amount          IS '直接成本支出（万元）；在研项目填写；实际发生额，为空表示未填写';
COMMENT ON COLUMN public.b_projects.labor_cost_amount           IS '人工支出（万元）；在研项目填写；实际发生额，为空表示未填写';
COMMENT ON COLUMN public.b_projects.indirect_allocation_amount IS '间接分摊支出（万元）；在研项目填写；实际发生额，为空表示未填写';

COMMIT;

-- =============================================================================
-- 回滚参考（需人工确认后执行）：
--   ALTER TABLE public.b_projects
--       DROP COLUMN IF EXISTS received_amount,
--       DROP COLUMN IF EXISTS due_unreceived_amount,
--       DROP COLUMN IF EXISTS direct_cost_amount,
--       DROP COLUMN IF EXISTS labor_cost_amount,
--       DROP COLUMN IF EXISTS indirect_allocation_amount;
-- =============================================================================
