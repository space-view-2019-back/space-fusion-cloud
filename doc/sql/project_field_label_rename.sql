-- =============================================================================
-- 项目分类字段中文名互换（V0.8）—— 仅更新列注释，不动列名与数据
-- 依据：需求确认（2026-12-21）
--
-- 背景：
--   两个分类维度的中文名此前搞反了，V0.8 统一纠正为：
--     project_category  中文名「项目类型」：1-型号 2-单机产品销售 3-协外 4-预先研究 5-自主研发
--     product_category  中文名「项目分类」：1-整星/平台 2-单机产品/软件 3-地面设备/服务
--   列名、取值范围、历史数据全部不变；本脚本只改列注释。
--
-- 说明：
--   1. 本脚本自包含、可重复执行；
--   2. **列不存在则跳过**（不报错）：product_category 需先执行
--      doc/sql/project_product_category.sql 建列后才会有注释；
--   3. 用动态 EXECUTE 执行 COMMENT，不会在语句预解析阶段就因列不存在而失败；
--   4. 执行后可在 pgAdmin 里查列注释确认：
--      SELECT column_name, col_description(('public.b_projects')::regclass::oid,
--                                         ordinal_position) AS comment
--      FROM information_schema.columns
--      WHERE table_schema = 'public' AND table_name = 'b_projects';
--   5. 若上一次执行曾报错导致事务处于 aborted 状态（25P02），先执行 ROLLBACK;
--      或新开查询页再运行本脚本。
-- =============================================================================

BEGIN;

-- -----------------------------------------------------------------------------
-- ① 列注释同步（列不存在则跳过）
-- -----------------------------------------------------------------------------
DO $$
DECLARE
    v_cmt text;
BEGIN
    -- 项目类型（原「项目分类」列）
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'project_category') THEN
        v_cmt := '项目类型；必填，枚举：1-型号 2-单机产品销售 3-协外 4-预先研究 5-自主研发；决定项目代号的生成规则';
        EXECUTE format('COMMENT ON COLUMN public.b_projects.project_category IS %s', quote_literal(v_cmt));
    END IF;

    -- 项目分类（原「产品分类」列）
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'product_category') THEN
        v_cmt := '项目分类；必填（新建时），枚举：1-整星/平台 2-单机产品/软件 3-地面设备/服务；标记项目所属产品线；历史数据为空';
        EXECUTE format('COMMENT ON COLUMN public.b_projects.product_category IS %s', quote_literal(v_cmt));
    END IF;

    -- 项目状态类型（市场开拓 / 在研）
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'project_type') THEN
        v_cmt := '项目状态类型；1-市场开拓 2-签约转化（签约转化即在研项目）';
        EXECUTE format('COMMENT ON COLUMN public.b_projects.project_type IS %s', quote_literal(v_cmt));
    END IF;
END $$;

-- -----------------------------------------------------------------------------
-- ② 表注释同步
-- -----------------------------------------------------------------------------
DO $$
DECLARE
    v_cmt text := '项目信息主表（V0.8：项目名称/项目类型/项目分类/用户/项目代号/项目负责人/用户初步诉求）';
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.tables
               WHERE table_schema = 'public' AND table_name = 'b_projects') THEN
        EXECUTE format('COMMENT ON TABLE public.b_projects IS %s', quote_literal(v_cmt));
    END IF;
END $$;

COMMIT;

-- =============================================================================
-- 回滚参考（恢复为旧注释）：
--   COMMENT ON COLUMN public.b_projects.project_category IS '项目分类；必填，枚举：1-型号 2-单机产品销售 3-协外 4-预先研究 5-自主研发；决定项目代号的生成规则';
--   COMMENT ON COLUMN public.b_projects.product_category IS '产品分类；必填（新建时），枚举：1-整星/平台 2-单机产品/软件 3-地面设备/服务；历史数据为空';
--   COMMENT ON COLUMN public.b_projects.project_type IS '项目类型：1-开拓项目 2-签约转化（签约转化即在研项目）';
-- =============================================================================
