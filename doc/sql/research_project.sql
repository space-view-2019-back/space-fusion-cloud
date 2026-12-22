-- =============================================================================
-- 库：space-fusion-biz-ops-new
-- 变更：在研项目合并进项目主表 b_projects（原 b_research_project 表迁移后删除）
-- 依据：需求确认（2026-12-17）——「在研项目」与「项目」是同一个项目，以项目代号为同一性判据；
--       在研项目 = 项目记录 + 合同/成本/利润扩展字段；project_type=2（签约转化）即在研。
--
-- 说明：
--   1. 本脚本自包含、可重复执行；
--   2. 金额单位统一为「万元」，精度 numeric(18,2)；
--   3. 迁移顺序：b_projects 加列 → 旧在研表孤儿行补建主记录 → 扩展字段回填 → 删除旧表；
--   4. 旧表不存在时（首次执行或已清理）迁移语句自动跳过，不报错。
-- =============================================================================

BEGIN;

-- -----------------------------------------------------------------------------
-- ① b_projects 增加在研扩展字段（可空；非在研项目为 NULL）
-- -----------------------------------------------------------------------------
ALTER TABLE public.b_projects
    ADD COLUMN IF NOT EXISTS contract_amount numeric(18, 2),
    ADD COLUMN IF NOT EXISTS signed_contract boolean,
    ADD COLUMN IF NOT EXISTS delivery_date date,
    ADD COLUMN IF NOT EXISTS direct_cost_limit numeric(18, 2),
    ADD COLUMN IF NOT EXISTS labor_cost_limit numeric(18, 2),
    ADD COLUMN IF NOT EXISTS indirect_allocation_limit numeric(18, 2),
    ADD COLUMN IF NOT EXISTS target_profit numeric(18, 2);

COMMENT ON COLUMN public.b_projects.contract_amount           IS '合同总额（万元）；在研项目填写';
COMMENT ON COLUMN public.b_projects.signed_contract           IS '是否签署合同；true-是，false-否；在研项目填写';
COMMENT ON COLUMN public.b_projects.delivery_date             IS '交付时间；在研项目填写';
COMMENT ON COLUMN public.b_projects.direct_cost_limit         IS '直接成本支出上限额（万元）；为空表示不设上限';
COMMENT ON COLUMN public.b_projects.labor_cost_limit          IS '人工支出上限额（万元）；为空表示不设上限';
COMMENT ON COLUMN public.b_projects.indirect_allocation_limit IS '间接分摊支出上限额（万元）；为空表示不设上限';
COMMENT ON COLUMN public.b_projects.target_profit             IS '目标利润（万元）';

-- -----------------------------------------------------------------------------
-- ② 旧在研表数据迁移（仅当 b_research_project 存在时执行）
--    2.1 孤儿行补建主记录：在研表有数据、但项目主表无同代号记录时，
--        用旧行冗余字段补建 b_projects 记录（项目类型=2 签约转化，项目状态=1 推进中）
--    2.2 扩展字段回填：主记录已存在时，以旧在研行的在研字段为准回填
-- -----------------------------------------------------------------------------
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.tables
               WHERE table_schema = 'public' AND table_name = 'b_research_project') THEN

        -- 2.1 孤儿行补建主记录
        EXECUTE $sql$
            INSERT INTO public.b_projects (
                id, project_name, project_number, project_category, undertaking_unit,
                responsible_dept_id, project_leader_id, project_type, project_status,
                contract_amount, signed_contract, delivery_date, direct_cost_limit,
                labor_cost_limit, indirect_allocation_limit, target_profit,
                created_at, created_by, updated_at, updated_by, del_flag)
            SELECT base.max_id + ROW_NUMBER() OVER (ORDER BY brp.id),
                   brp.project_name,
                   brp.project_number,
                   brp.project_code_rule,
                   brp.undertaking_unit,
                   brp.responsible_dept_id,
                   brp.project_leader_id,
                   2,
                   1,
                   brp.contract_amount,
                   brp.signed_contract,
                   brp.delivery_date,
                   brp.direct_cost_limit,
                   brp.labor_cost_limit,
                   brp.indirect_allocation_limit,
                   brp.target_profit,
                   brp.created_at,
                   brp.created_by,
                   brp.updated_at,
                   brp.updated_by,
                   0
            FROM public.b_research_project brp
            CROSS JOIN (SELECT COALESCE(MAX(id), 0) AS max_id FROM public.b_projects) base
            WHERE brp.del_flag = 0
              AND NOT EXISTS (SELECT 1 FROM public.b_projects bp
                              WHERE bp.project_number = brp.project_number);
        $sql$;

        -- 2.2 扩展字段回填
        EXECUTE $sql$
            UPDATE public.b_projects bp
            SET contract_amount           = brp.contract_amount,
                signed_contract           = brp.signed_contract,
                delivery_date             = brp.delivery_date,
                direct_cost_limit         = brp.direct_cost_limit,
                labor_cost_limit          = brp.labor_cost_limit,
                indirect_allocation_limit = brp.indirect_allocation_limit,
                target_profit             = brp.target_profit
            FROM public.b_research_project brp
            WHERE bp.project_number = brp.project_number
              AND brp.del_flag = 0
              AND bp.del_flag = 0;
        $sql$;

        -- 2.3 删除旧表
        EXECUTE 'DROP TABLE IF EXISTS public.b_research_project';
    END IF;
END $$;

COMMIT;

-- =============================================================================
-- 回滚参考（需人工确认后执行）：
--   CREATE TABLE public.b_research_project (
--       id bigint NOT NULL, project_name varchar(200) NOT NULL,
--       undertaking_unit varchar(200) NOT NULL, project_number varchar(100),
--       project_code_rule smallint, responsible_dept_id bigint, project_leader_id bigint,
--       contract_amount numeric(18,2), signed_contract boolean, delivery_date date,
--       direct_cost_limit numeric(18,2), labor_cost_limit numeric(18,2),
--       indirect_allocation_limit numeric(18,2), target_profit numeric(18,2),
--       created_at timestamp, created_by bigint, updated_at timestamp, updated_by bigint,
--       del_flag integer DEFAULT 0,
--       CONSTRAINT pk_b_research_project PRIMARY KEY (id));
--   INSERT INTO public.b_research_project
--       SELECT id, project_name, undertaking_unit, project_number, project_category,
--              responsible_dept_id, project_leader_id, contract_amount, signed_contract,
--              delivery_date, direct_cost_limit, labor_cost_limit,
--              indirect_allocation_limit, target_profit,
--              created_at, created_by, updated_at, updated_by, del_flag
--       FROM public.b_projects WHERE project_type = 2;
--   ALTER TABLE public.b_projects
--       DROP COLUMN IF EXISTS contract_amount, DROP COLUMN IF EXISTS signed_contract,
--       DROP COLUMN IF EXISTS delivery_date, DROP COLUMN IF EXISTS direct_cost_limit,
--       DROP COLUMN IF EXISTS labor_cost_limit, DROP COLUMN IF EXISTS indirect_allocation_limit,
--       DROP COLUMN IF EXISTS target_profit;
-- =============================================================================
