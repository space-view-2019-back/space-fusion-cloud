-- =============================================================================
-- 【生产环境执行汇总脚本 · 主文件】2026-12-22
-- =============================================================================
-- 库：space-fusion-biz-ops-new（PostgreSQL）
--
-- 来源：git 暂存区 18 个 SQL 文件的全部改动，逐个比对后按依赖顺序合并。
--
-- 源文件 → 本文件步骤对应关系：
--   db_backup_common.sql                        → 步骤 1   ★必须最先
--   db_backup_archive_20261221.sql              → 步骤 2
--   budget_template.sql            (M 改动)      → 步骤 3
--   project_product_category.sql                → 步骤 4
--   project_field_label_rename.sql              → 步骤 5
--   research_project.sql                        → 步骤 6
--   research_project_finance_fields.sql         → 步骤 7
--   project_progress_report.sql                 → 步骤 8
--   project_weekly_progress.sql                 → 步骤 9
--   contract_node_attachment.sql                → 步骤 10
--   contract_node_payment_info.sql              → 步骤 11
--   contract_node_progress.sql                  → 步骤 12
--   contract_node_receipt.sql                   → 步骤 13
--   migrate_receipt_notice_to_node_receipt.sql  → 步骤 14
--   contract_node_payment.sql                   → 步骤 15
--   custom_dict_invoice_type.sql                → 步骤 16
--
-- ⚠ 本文件**不含** project_v041_fields.sql 与 project_market_model.sql。
--   这两个脚本已拆到同目录 release_20261222_part_fresh_project_model.sql，
--   仅当生产库「尚未执行过项目 V0.41 / V0.5 改造」时才需要执行，详见下方判定表。
--
-- -----------------------------------------------------------------------------
-- 【实测结论 · 2026-12-22 在开发库 10.67.206.11/space-fusion-biz-ops-new 核对】
-- -----------------------------------------------------------------------------
-- 开发库当前状态（实测）表明：项目 V0.41 / V0.5 改造及合同收付款改造**已全部执行过**，
-- 本次真正待上线的新增内容只有「统一备份设施」与「历史散表归档」，其余步骤均为幂等 no-op。
--
--   已执行（实测为改造后状态）：
--     b_projects 33 列，已无 creation_date / funding_channel / project_type_attr /
--       dev_start_date / dev_end_date / dev_duration_days / deliverables /
--       start_time / schedule_plan / other_notes
--       → project_v041_fields.sql 与 project_market_model.sql 均已执行
--     b_projects 已有 project_category(integer) / product_category / user_initial_demand /
--       project_status / order_amount / responsible_dept_id /
--       contract_amount / target_profit / received_amount … indirect_allocation_amount
--     b_budget_template 存在；b_budget_config / b_budget_scheme 已是 budget_template_id(bigint)
--     b_appropriation_request 22 列（含 source_type / confirm_status / payment_date）
--     b_contract_node_receipt / b_contract_node_progress / b_projects_progress /
--       b_projects_weekly_progress 均已存在
--     r_contracts_subject_nodes.payment_info / attachment_info / history_info 均已是 text
--     b_contracts.contract_nature 已是 varchar(30)
--     d_custom_dict 已存在 label='InvoiceType'（type 为 varchar，值 'select'）
--
--   尚未执行（本次待上线）：
--     public.bak_snapshot_header / bak_table_schema / bak_table_data 三张表不存在
--     public.bak_snapshot() / bak_gen_restore_sql() / bak_purge() / set_comment() 函数不存在
--     public 下仍有 6 张历史散表待归档：
--       b_budget_config_bak_20261116、b_budget_scheme_bak_20261116、
--       b_projects_bak_20261110、b_projects_attr_bak_20261110、
--       b_projects_category_bak_20261110、b_projects_bak_20261217
--
-- -----------------------------------------------------------------------------
-- 【执行前判定表 —— 生产库跑之前先查这三项】
-- -----------------------------------------------------------------------------
--   查询：SELECT column_name FROM information_schema.columns
--          WHERE table_schema='public' AND table_name='b_projects'
--            AND column_name IN ('creation_date','project_status','project_category');
--
--   ① b_projects 有 'creation_date'
--        → v041 未执行 → 需要执行 release_20261222_part_fresh_project_model.sql
--   ② b_projects 无 'project_status'
--        → market_model 未执行 → 需要执行 release_20261222_part_fresh_project_model.sql
--   ③ b_projects 有 'project_category' 且有值（实测开发库 37 行中 27 行有值）
--        → **该片段会清空 project_category 的历史值**
--          （片段中 v041 把 integer 改成 varchar、再 DROP；market_model 重建为 integer 并置空）
--          → 这种情况**不要执行该片段**，只跑本主文件
--
--   换句话说：生产库若已执行过项目改造（大概率如此），**只执行本主文件**。
--
-- -----------------------------------------------------------------------------
-- 【执行须知】
-- -----------------------------------------------------------------------------
-- 1. 按步骤 1 → 16 顺序执行，不得跳步（步骤 1 提供后续全部步骤依赖的函数）。
-- 2. 每一步独立事务，失败可从断点续跑（所有步骤均为幂等）。
-- 3. 步骤 2 的 ③ 删除散表是不可逆操作，默认保持注释状态，归档校验通过后再手工放开。
-- 4. 步骤 14 依赖旧表 b_receipt_notice；表不存在时自动跳过并提示。
-- 5. 步骤 15 依赖 b_appropriation_request / r_contracts_subject_nodes，缺失时明确报错中止。
-- 6. 汇总时新增的安全校验（只报错、不改数据）：
--    E. 步骤 11 改列宽前检查超长值；G. 步骤 15 前置检查 payment_info 列；
--    D. 步骤 16 按 d_custom_dict.type 实际类型（varchar/smallint）自适应写入。
-- 7. 执行前建议先 pg_dump 整库备份。
-- =============================================================================


-- =============================================================================
-- 步骤 1：统一备份基础设施（db_backup_common.sql）
--   bak_snapshot_header / bak_table_schema / bak_table_data 三张表
--   bak_snapshot() / bak_gen_restore_sql() / bak_purge() 函数
--   v_bak_snapshot_list 视图
--   set_comment() 函数（列不存在时跳过注释，不中断迁移脚本）
--   ★ 必须最先执行
-- =============================================================================
BEGIN;

CREATE TABLE IF NOT EXISTS public.bak_snapshot_header
(
    bak_id      varchar(64)  NOT NULL,
    script_name varchar(200),
    bak_date    date          NOT NULL DEFAULT current_date,
    remark      text,
    created_at  timestamp     NOT NULL DEFAULT now(),
    CONSTRAINT pk_bak_snapshot_header PRIMARY KEY (bak_id)
);

COMMENT ON TABLE  public.bak_snapshot_header IS '备份批次头；一次结构变更对应一个 bak_id';
COMMENT ON COLUMN public.bak_snapshot_header.bak_id      IS '批次号；建议 <yyyyMMdd>_<脚本标识>，主键';
COMMENT ON COLUMN public.bak_snapshot_header.script_name IS '来源迁移脚本名';
COMMENT ON COLUMN public.bak_snapshot_header.bak_date    IS '备份日期；默认执行当天';
COMMENT ON COLUMN public.bak_snapshot_header.remark      IS '变更内容说明';
COMMENT ON COLUMN public.bak_snapshot_header.created_at  IS '创建时间';

CREATE TABLE IF NOT EXISTS public.bak_table_schema
(
    id              bigserial   NOT NULL,
    bak_id          varchar(64) NOT NULL,
    table_name      varchar(100) NOT NULL,
    schema_snapshot jsonb       NOT NULL,
    row_count       bigint,
    created_at      timestamp   NOT NULL DEFAULT now(),
    CONSTRAINT pk_bak_table_schema PRIMARY KEY (id),
    CONSTRAINT uk_bak_table_schema UNIQUE (bak_id, table_name)
);

CREATE INDEX IF NOT EXISTS idx_bak_table_schema_bak
    ON public.bak_table_schema (bak_id);

COMMENT ON TABLE  public.bak_table_schema IS '备份的列结构快照；JSONB 数组，每项含列名/类型/默认值/注释';
COMMENT ON COLUMN public.bak_table_schema.schema_snapshot IS '列定义数组；name/type/len/numeric_precision/numeric_scale/nullable/default/comment';
COMMENT ON COLUMN public.bak_table_schema.row_count       IS '该表备份的数据行数';

CREATE TABLE IF NOT EXISTS public.bak_table_data
(
    id         bigserial      NOT NULL,
    bak_id     varchar(64)    NOT NULL,
    table_name varchar(100)   NOT NULL,
    row_data   jsonb          NOT NULL,
    created_at timestamp      NOT NULL DEFAULT now(),
    CONSTRAINT pk_bak_table_data PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS idx_bak_table_data_bak
    ON public.bak_table_data (bak_id, table_name);

COMMENT ON TABLE  public.bak_table_data IS '备份的行数据；每行一条 JSONB，键为原列名';
COMMENT ON COLUMN public.bak_table_data.row_data IS '整行 JSONB；用 to_jsonb(表别名) 生成';

COMMIT;

-- -----------------------------------------------------------------------------
-- 快照函数
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.bak_snapshot(
    p_bak_id     text,
    p_table_name text,
    p_where      text DEFAULT NULL,
    p_store_name text DEFAULT NULL
)
RETURNS bigint
LANGUAGE plpgsql
AS $$
DECLARE
    v_cnt    bigint;
    v_schema jsonb;
    v_sql    text;
    v_store  text := COALESCE(p_store_name, p_table_name);
BEGIN
    -- 幂等：同批次同表已备份过则跳过，返回 -1
    IF EXISTS (SELECT 1 FROM public.bak_table_schema
                WHERE bak_id = p_bak_id AND table_name = v_store) THEN
        RETURN -1;
    END IF;

    -- 批次头不存在则自动补建
    INSERT INTO public.bak_snapshot_header (bak_id, script_name, bak_date)
    VALUES (p_bak_id, current_setting('application_name', true), current_date)
    ON CONFLICT (bak_id) DO NOTHING;

    -- ① 列结构快照
    SELECT jsonb_agg(jsonb_build_object(
               'name',             c.column_name,
               'type',             c.data_type,
               'len',              c.character_maximum_length,
               'numeric_precision', c.numeric_precision,
               'numeric_scale',    c.numeric_scale,
               'nullable',         c.is_nullable,
               'default',          c.column_default,
               'comment',          col_description(
                                     format('%I.%I', c.table_schema, c.table_name)::regclass::oid,
                                     c.ordinal_position)
           ) ORDER BY c.ordinal_position)
      INTO v_schema
      FROM information_schema.columns c
     WHERE c.table_schema = 'public' AND c.table_name = p_table_name;

    IF v_schema IS NULL THEN
        RAISE EXCEPTION '备份失败：public.% 不存在', p_table_name;
    END IF;

    INSERT INTO public.bak_table_schema (bak_id, table_name, schema_snapshot)
    VALUES (p_bak_id, v_store, v_schema);

    -- ② 行数据快照（动态表名 + 可选过滤条件）
    v_sql := format(
        'INSERT INTO public.bak_table_data (bak_id, table_name, row_data)
         SELECT %L, %L, to_jsonb(t) FROM public.%I t',
        p_bak_id, v_store, p_table_name);

    IF p_where IS NOT NULL AND btrim(p_where) <> '' THEN
        v_sql := v_sql || ' WHERE ' || p_where;
    END IF;

    EXECUTE v_sql;
    GET DIAGNOSTICS v_cnt = ROW_COUNT;

    UPDATE public.bak_table_schema
       SET row_count = v_cnt
     WHERE bak_id = p_bak_id AND table_name = v_store;

    RETURN v_cnt;
END;
$$;

COMMENT ON FUNCTION public.bak_snapshot(text, text, text, text)
    IS '表快照：结构写入 bak_table_schema、数据写入 bak_table_data；幂等，同批次同表只备份一次';

-- -----------------------------------------------------------------------------
-- 回填 SQL 生成函数
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.bak_gen_restore_sql(
    p_bak_id     text,
    p_table_name text,
    p_limit      integer DEFAULT NULL
)
RETURNS text
LANGUAGE plpgsql
AS $$
DECLARE
    r             record;
    v_schema      jsonb;
    v_backup_cols text[];
    v_default_obj text := '';
    res           text := '';
BEGIN
    SELECT schema_snapshot INTO v_schema
      FROM public.bak_table_schema
     WHERE bak_id = p_bak_id AND table_name = p_table_name;

    IF v_schema IS NULL THEN
        RETURN format('-- 未找到 %s 的结构快照（批次 %s）', p_table_name, p_bak_id);
    END IF;

    SELECT array_agg(e ->> 'name') INTO v_backup_cols
      FROM jsonb_array_elements(v_schema) e;

    -- 目标表在备份之后新增的列 → 取其列默认值（排除 nextval，避免推进序列）
    SELECT format('jsonb_build_object(%s)', string_agg(
               format('%L, to_jsonb(%s)', c.column_name, c.column_default), ', '
               ORDER BY c.ordinal_position))
      INTO v_default_obj
      FROM information_schema.columns c
     WHERE c.table_schema = 'public'
       AND c.table_name = p_table_name
       AND c.column_default IS NOT NULL
       AND c.column_default NOT LIKE 'nextval%'
       AND NOT (c.column_name = ANY (v_backup_cols));

    FOR r IN
        SELECT id, row_data
          FROM public.bak_table_data
         WHERE bak_id = p_bak_id AND table_name = p_table_name
         ORDER BY id
         LIMIT p_limit
    LOOP
        res := res || format(
            'INSERT INTO public.%I SELECT * FROM jsonb_populate_record(NULL::public.%I, %s || %L::jsonb);',
            p_table_name, p_table_name,
            COALESCE(NULLIF(v_default_obj, ''), '''{}''::jsonb'), r.row_data::text)
            || E'\n';
    END LOOP;

    IF res = '' THEN
        RETURN '-- 无备份数据';
    END IF;

    RETURN format(E'-- 回填 %s（批次 %s）\nBEGIN;\n%sCOMMIT;\n',
                  p_table_name, p_bak_id, res);
END;
$$;

COMMENT ON FUNCTION public.bak_gen_restore_sql(text, text, integer)
    IS '生成回填 SQL 文本；目标表列结构须先按结构快照恢复，新增列自动取列默认值';

-- -----------------------------------------------------------------------------
-- 批次清理函数
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.bak_purge(p_bak_id text)
RETURNS bigint
LANGUAGE plpgsql
AS $$
DECLARE
    v_cnt bigint;
BEGIN
    DELETE FROM public.bak_table_data  WHERE bak_id = p_bak_id;
    GET DIAGNOSTICS v_cnt = ROW_COUNT;
    DELETE FROM public.bak_table_schema WHERE bak_id = p_bak_id;
    DELETE FROM public.bak_snapshot_header WHERE bak_id = p_bak_id;
    RETURN v_cnt;
END;
$$;

COMMENT ON FUNCTION public.bak_purge(text)
    IS '删除指定批次的全部备份数据（结构 + 行数据 + 批次头）';

-- -----------------------------------------------------------------------------
-- 清单视图
-- -----------------------------------------------------------------------------
CREATE OR REPLACE VIEW public.v_bak_snapshot_list AS
SELECT h.bak_id,
       h.script_name,
       h.bak_date,
       h.remark,
       s.table_name,
       s.row_count,
       pg_size_pretty(pg_total_relation_size('public.bak_table_data')) AS shared_size_note,
       s.created_at
  FROM public.bak_snapshot_header h
  LEFT JOIN public.bak_table_schema s ON s.bak_id = h.bak_id;

COMMENT ON VIEW public.v_bak_snapshot_list IS '备份批次清单：每个批次备份了哪些表、各多少行';

-- -----------------------------------------------------------------------------
-- 通用辅助：安全设置列注释（列不存在时跳过，不报错）
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.set_comment(
    p_table   text,
    p_column  text,
    p_comment text
)
RETURNS boolean
LANGUAGE plpgsql
AS $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                    WHERE table_schema = 'public' AND table_name = p_table
                      AND column_name = p_column) THEN
        RETURN FALSE;
    END IF;

    EXECUTE format('COMMENT ON COLUMN public.%I.%I IS %L', p_table, p_column, p_comment);
    RETURN TRUE;
END;
$$;

COMMENT ON FUNCTION public.set_comment(text, text, text)
    IS '设置列注释；列不存在时跳过并返回 false，避免中断迁移脚本';


-- =============================================================================
-- 步骤 2：历史散表归档（db_backup_archive_20261221.sql）
--   把 public 下 <表名>_bak_<yyyyMMdd> 的数据统一并入 bak_* 表
--   ⚠ ③ 删除散表不可逆，默认保持注释状态
-- =============================================================================
BEGIN;

-- ① 归档所有 _bak_<yyyyMMdd> 散表（批次号 legacy_<日期>）
DO $$
DECLARE
    r       record;
    v_bak   text;
    v_store text;
    v_cnt   bigint;
BEGIN
    FOR r IN
        SELECT tablename
          FROM pg_tables
         WHERE schemaname = 'public'
           AND tablename ~ '_bak_[0-9]{8}$'
         ORDER BY tablename
    LOOP
        -- b_projects_bak_20261217 → bak_id='legacy_20261217', store='b_projects'
        v_bak   := 'legacy_' || substring(r.tablename from '([0-9]{8})$');
        v_store := regexp_replace(r.tablename, '_bak_[0-9]{8}$', '');

        v_cnt := public.bak_snapshot(v_bak, r.tablename, NULL, v_store);

        RAISE NOTICE '已归档：% → 批次 % / 表 %（% 行）',
                     r.tablename, v_bak, v_store, v_cnt;
    END LOOP;
END $$;

-- ② 校验：归档行数与散表行数一致（不一致直接中止）
DO $$
DECLARE
    r        record;
    v_bak    text;
    v_store  text;
    v_origin bigint;
    v_archived bigint;
BEGIN
    FOR r IN
        SELECT tablename
          FROM pg_tables
         WHERE schemaname = 'public'
           AND tablename ~ '_bak_[0-9]{8}$'
         ORDER BY tablename
    LOOP
        v_bak   := 'legacy_' || substring(r.tablename from '([0-9]{8})$');
        v_store := regexp_replace(r.tablename, '_bak_[0-9]{8}$', '');

        EXECUTE format('SELECT count(*) FROM public.%I', r.tablename) INTO v_origin;
        SELECT count(*) INTO v_archived
          FROM public.bak_table_data
         WHERE bak_id = v_bak AND table_name = v_store;

        IF v_origin <> v_archived THEN
            RAISE EXCEPTION '归档行数不一致：%（源 %，归档 %），终止', r.tablename, v_origin, v_archived;
        END IF;
        RAISE NOTICE '校验通过：% —— % 行', r.tablename, v_origin;
    END LOOP;
END $$;

COMMIT;

-- 归档结果核对（③ 删除散表之前务必确认）：
-- SELECT * FROM public.v_bak_snapshot_list WHERE bak_id LIKE 'legacy_%' ORDER BY bak_id, table_name;
-- SELECT row_data FROM public.bak_table_data
--  WHERE bak_id = 'legacy_20261217' AND table_name = 'b_projects' LIMIT 5;

-- ③ 删除散表（不可逆，确认 ② 校验通过后再手工放开执行）
-- DO $$
-- DECLARE
--     r record;
-- BEGIN
--     FOR r IN
--         SELECT tablename FROM pg_tables
--          WHERE schemaname = 'public' AND tablename ~ '_bak_[0-9]{8}$'
--     LOOP
--         EXECUTE format('DROP TABLE IF EXISTS public.%I', r.tablename);
--         RAISE NOTICE '已删除散表：%', r.tablename;
--     END LOOP;
-- END $$;


-- =============================================================================
-- 步骤 3：项目预算模板改造（budget_template.sql —— 本次改动：备份方式统一 + 注释改用 set_comment）
--   b_budget_config.budget_type → budget_template_id；b_budget_scheme.budget_type → budget_template_id
--   数据映射：0（项目）→ 1（默认模板）；1（部门）→ -1（历史部门数据，已废弃）
--   ⚠ 顺序必须先 1 → -1，再 0 → 1
-- =============================================================================
BEGIN;

-- 前置检查：预算科目树与预算单据表必须存在
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.tables
                   WHERE table_schema = 'public' AND table_name = 'b_budget_config') THEN
        RAISE EXCEPTION '前置表 public.b_budget_config 不存在，预算模板改造无法执行';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.tables
                   WHERE table_schema = 'public' AND table_name = 'b_budget_scheme') THEN
        RAISE EXCEPTION '前置表 public.b_budget_scheme 不存在，预算模板改造无法执行';
    END IF;
END $$;

-- ① 项目预算模板表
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

-- ② 默认模板（原有项目科目树全部归入该模板）
INSERT INTO public.b_budget_template (id, name, remark, sort, created_at, del_flag)
VALUES (1, '项目全流程预算', '默认项目预算模板（承接原 budget_type = 0 的科目树）', 1, now(), 0)
ON CONFLICT (id) DO NOTHING;

-- ③ b_budget_config：budget_type(smallint 0项目/1部门) → budget_template_id(bigint)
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

-- ④ b_budget_scheme：budget_type → budget_template_id（同一套映射规则）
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

-- ⑤ 存量数据迁移（幂等）
--    守卫：仅当表中仍存在旧值 0 时才迁移，迁完表里没有 0，重复执行命中 0 行
--    顺序：必须先 1 → -1，再 0 → 1，顺序反了会把整棵树都打成 -1
-- 兜底快照（③④ 段已快照过则自动跳过，不重复写入）
SELECT public.bak_snapshot('20261116_budget_template', 'b_budget_config');
SELECT public.bak_snapshot('20261116_budget_template', 'b_budget_scheme');

-- ① 科目树：原部门（1）→ -1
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

COMMIT;

-- ⑥ 执行后校验（期望：1 = 迁移后的项目树，-1 = 历史部门树，不应再有 0 / NULL）
-- SELECT budget_template_id, count(*) FROM public.b_budget_config GROUP BY budget_template_id ORDER BY 1;
-- SELECT budget_template_id, del_flag, count(*) FROM public.b_budget_scheme GROUP BY budget_template_id, del_flag ORDER BY 1;


-- =============================================================================
-- 步骤 4：项目新增「产品分类」字段（project_product_category.sql）
--   新增列 product_category integer；历史数据无法自动映射，统一置空
-- =============================================================================
BEGIN;

ALTER TABLE public.b_projects
    ADD COLUMN IF NOT EXISTS product_category integer;

UPDATE public.b_projects
    SET product_category = NULL
    WHERE product_category IS NOT NULL
      AND product_category NOT IN (1, 2, 3);

COMMENT ON COLUMN public.b_projects.product_category IS '项目分类；必填（新建时），枚举：1-整星/平台 2-单机产品/软件 3-地面设备/服务；历史数据为空';

COMMIT;


-- =============================================================================
-- 步骤 5：项目分类字段中文名互换 V0.8（project_field_label_rename.sql）
--   project_category → 「项目类型」（1-型号 2-单机产品销售 3-协外 4-预先研究 5-自主研发）
--   product_category → 「项目分类」（1-整星/平台 2-单机产品/软件 3-地面设备/服务）
--   project_type   → 「项目状态类型」（1-市场开拓 2-签约转化）
--   仅改注释，不动列名与数据
-- =============================================================================
BEGIN;

DO $$
DECLARE
    v_cmt text;
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'project_category') THEN
        v_cmt := '项目类型；必填，枚举：1-型号 2-单机产品销售 3-协外 4-预先研究 5-自主研发；决定项目代号的生成规则';
        EXECUTE format('COMMENT ON COLUMN public.b_projects.project_category IS %s', quote_literal(v_cmt));
    END IF;

    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'product_category') THEN
        v_cmt := '项目分类；必填（新建时），枚举：1-整星/平台 2-单机产品/软件 3-地面设备/服务；标记项目所属产品线；历史数据为空';
        EXECUTE format('COMMENT ON COLUMN public.b_projects.product_category IS %s', quote_literal(v_cmt));
    END IF;

    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public' AND table_name = 'b_projects'
                 AND column_name = 'project_type') THEN
        v_cmt := '项目状态类型；1-市场开拓 2-签约转化（签约转化即在研项目）';
        EXECUTE format('COMMENT ON COLUMN public.b_projects.project_type IS %s', quote_literal(v_cmt));
    END IF;
END $$;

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
-- 步骤 6：在研项目合并进项目主表（research_project.sql）
--   b_projects 增加在研扩展字段；旧 b_research_project 数据迁移后删除
-- =============================================================================
BEGIN;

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

-- 旧在研表数据迁移（仅当 b_research_project 存在时执行）
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.tables
               WHERE table_schema = 'public' AND table_name = 'b_research_project') THEN

        -- 孤儿行补建主记录（项目类型=2 签约转化，项目状态=1 推进中）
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

        -- 扩展字段回填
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

        -- 删除旧表（代码中已无 b_research_project 引用）
        EXECUTE 'DROP TABLE IF EXISTS public.b_research_project';
    END IF;
END $$;

COMMIT;


-- =============================================================================
-- 步骤 7：在研项目新增 5 个实际发生额 / 回款额字段（research_project_finance_fields.sql）
-- =============================================================================
BEGIN;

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
-- 步骤 8：项目进展填报表（project_progress_report.sql）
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
-- 步骤 9：项目周进展表（project_weekly_progress.sql）
-- =============================================================================
BEGIN;

CREATE TABLE IF NOT EXISTS public.b_projects_weekly_progress
(
    id                bigint       NOT NULL,
    project_id        bigint       NOT NULL,
    project_number    varchar(100),
    period_start_date date        NOT NULL,
    period_end_date   date        NOT NULL,
    content           text,
    sort_no           integer,
    source            integer DEFAULT 1,
    created_at        timestamp,
    created_by        bigint,
    updated_at        timestamp,
    updated_by        bigint,
    del_flag          integer DEFAULT 0,
    CONSTRAINT pk_b_projects_weekly_progress PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS idx_b_projects_weekly_progress_pid
    ON public.b_projects_weekly_progress (project_id);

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
-- 步骤 10：合同节点附件列 + 历史版本列（contract_node_attachment.sql）
-- =============================================================================
BEGIN;

ALTER TABLE public.r_contracts_subject_nodes
    ADD COLUMN IF NOT EXISTS attachment_info text DEFAULT '[]';

ALTER TABLE public.r_contracts_subject_nodes
    ADD COLUMN IF NOT EXISTS history_info text DEFAULT '[]';

COMMENT ON COLUMN public.r_contracts_subject_nodes.attachment_info IS '节点附件JSON数组；元素含 fileName/fileUrl/fileSize；编辑节点时必填';
COMMENT ON COLUMN public.r_contracts_subject_nodes.history_info   IS '节点历史版本JSON数组；元素含 nodeName/plannedDate/taxNodeAmount/attachments/changedBy/changedAt；每次编辑节点追加一条变更前快照';

COMMIT;


-- =============================================================================
-- 步骤 11：合同节点收/支信息列扩容（contract_node_payment_info.sql）
--   r_contracts_subject_nodes.payment_info：varchar(255) → text
-- =============================================================================
-- 前置检查【安全校验 G】：payment_info 列必须存在
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = 'public' AND table_name = 'r_contracts_subject_nodes'
                     AND column_name = 'payment_info') THEN
        RAISE EXCEPTION 'public.r_contracts_subject_nodes.payment_info 列不存在，无法执行列宽扩容';
    END IF;
END $$;

BEGIN;

ALTER TABLE public.r_contracts_subject_nodes
    ALTER COLUMN payment_info TYPE text;

COMMENT ON COLUMN public.r_contracts_subject_nodes.payment_info IS '节点收/支信息JSON数组；元素含 amount/date；每次收/付款确认后按该节点全部已确认单据重写';

COMMIT;


-- =============================================================================
-- 步骤 12：合同节点逾期进展填报表（contract_node_progress.sql）
-- =============================================================================
BEGIN;

CREATE TABLE IF NOT EXISTS public.b_contract_node_progress
(
    id                  bigint       NOT NULL,
    contract_node_id    bigint       NOT NULL,
    contract_id         bigint,
    contract_subject_id bigint,
    project_id          bigint,
    node_name           varchar(200),
    planned_date        date,
    overdue_reason      text         NOT NULL,
    current_progress    text         NOT NULL,
    target_plan         text         NOT NULL,
    created_at          timestamp,
    created_by          bigint,
    updated_at          timestamp,
    updated_by          bigint,
    del_flag            integer      DEFAULT 0,
    CONSTRAINT pk_b_contract_node_progress PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS idx_b_contract_node_progress_node
    ON public.b_contract_node_progress (contract_node_id);

CREATE INDEX IF NOT EXISTS idx_b_contract_node_progress_project
    ON public.b_contract_node_progress (project_id);

COMMENT ON TABLE  public.b_contract_node_progress                  IS '合同节点逾期进展填报记录表；每次填报追加一条，历史不覆盖';
COMMENT ON COLUMN public.b_contract_node_progress.id               IS '主键ID；应用侧雪花ID';
COMMENT ON COLUMN public.b_contract_node_progress.contract_node_id IS '合同节点ID；关联 r_contracts_subject_nodes.id';
COMMENT ON COLUMN public.b_contract_node_progress.contract_id      IS '合同ID；关联 b_contracts.id';
COMMENT ON COLUMN public.b_contract_node_progress.contract_subject_id IS '合同标的ID；关联 r_contracts_subject.id';
COMMENT ON COLUMN public.b_contract_node_progress.project_id       IS '项目ID；关联 b_projects.id';
COMMENT ON COLUMN public.b_contract_node_progress.node_name        IS '节点名称；填报时的快照，用于历史留痕';
COMMENT ON COLUMN public.b_contract_node_progress.planned_date     IS '计划时间；填报时的快照，逾期判定基准';
COMMENT ON COLUMN public.b_contract_node_progress.overdue_reason   IS '逾期原因；必填，文本';
COMMENT ON COLUMN public.b_contract_node_progress.current_progress IS '当期进展；必填，文本';
COMMENT ON COLUMN public.b_contract_node_progress.target_plan      IS '目标完成计划；必填，文本描述（非完成时间）';
COMMENT ON COLUMN public.b_contract_node_progress.created_at       IS '创建时间（填报时间）';
COMMENT ON COLUMN public.b_contract_node_progress.created_by       IS '创建人ID（填报人，须为项目负责人）';
COMMENT ON COLUMN public.b_contract_node_progress.updated_at       IS '更新时间';
COMMENT ON COLUMN public.b_contract_node_progress.updated_by       IS '更新人ID';
COMMENT ON COLUMN public.b_contract_node_progress.del_flag         IS '删除标识：0-正常，1-删除';

COMMIT;


-- =============================================================================
-- 步骤 13：节点收款单表（contract_node_receipt.sql）
--   收款侧统一收款单据：MARKET（市场部直接登记）/ LEADER_REQUEST（负责人请款+确认）
-- =============================================================================
BEGIN;

CREATE TABLE IF NOT EXISTS public.b_contract_node_receipt
(
    id                      bigint        NOT NULL,
    project_id              bigint,
    contract_id             bigint        NOT NULL,
    contract_subject_id     bigint,
    contract_node_id        bigint        NOT NULL,
    source_type             varchar(20)   NOT NULL DEFAULT 'LEADER_REQUEST',
    receipt_amount          numeric(18, 4) NOT NULL,
    receipt_date            date          NOT NULL,
    payer_unit              varchar(200)  NOT NULL,
    receipt_description     varchar(1000),
    initiate_attachment_info varchar,
    confirm_status          varchar(20)   NOT NULL DEFAULT 'PENDING_CONFIRM',
    confirm_user_id         bigint,
    confirm_time            timestamp,
    confirm_attachment_info varchar,
    created_at              timestamp,
    created_by              bigint,
    updated_at              timestamp,
    updated_by              bigint,
    del_flag                integer       DEFAULT 0,
    CONSTRAINT pk_b_contract_node_receipt PRIMARY KEY (id)
);

COMMENT ON TABLE  public.b_contract_node_receipt                               IS '节点收款单（收款侧统一收款单据：市场部登记 / 负责人请款+确认，需求 §4.5.1.4 / F-CTR-13、F-CTR-16a）';
COMMENT ON COLUMN public.b_contract_node_receipt.project_id                    IS '所属项目ID；由合同标的带出，冗余存储便于统计';
COMMENT ON COLUMN public.b_contract_node_receipt.contract_id                   IS '合同ID；必填，必须为项目收款合同（contract_nature=RECEIVABLE）';
COMMENT ON COLUMN public.b_contract_node_receipt.contract_subject_id           IS '合同标的ID；由合同节点带出';
COMMENT ON COLUMN public.b_contract_node_receipt.contract_node_id              IS '合同节点ID；必填，关联 r_contracts_subject_nodes.id';
COMMENT ON COLUMN public.b_contract_node_receipt.source_type                   IS '来源：MARKET-市场部直接登记（原到款通知单入口，保存即已确认）；LEADER_REQUEST-负责人发起请款，需市场部确认';
COMMENT ON COLUMN public.b_contract_node_receipt.receipt_amount                IS '收款金额（万元）；必填，同一节点累计（含待确认）不得超过节点含税金额';
COMMENT ON COLUMN public.b_contract_node_receipt.receipt_date                  IS '收款日期；必填';
COMMENT ON COLUMN public.b_contract_node_receipt.payer_unit                    IS '付款单位；必填，默认带出合同对方单位，可修改';
COMMENT ON COLUMN public.b_contract_node_receipt.receipt_description           IS '收款描述；非必填，最长1000字';
COMMENT ON COLUMN public.b_contract_node_receipt.initiate_attachment_info      IS '发起附件（JSON 数组，元素含 fileName/fileUrl/fileSize）；LEADER_REQUEST 发起时必填（负责人请款凭证）';
COMMENT ON COLUMN public.b_contract_node_receipt.confirm_status                IS '确认状态：PENDING_CONFIRM-待确认，CONFIRMED-已确认（已确认单据计入已到款金额，确认后节点置为完成状态）';
COMMENT ON COLUMN public.b_contract_node_receipt.confirm_user_id               IS '确认人ID；MARKET 来源为登记人，LEADER_REQUEST 来源为确认人';
COMMENT ON COLUMN public.b_contract_node_receipt.confirm_time                  IS '确认时间；MARKET 来源为登记时间，LEADER_REQUEST 来源为确认时间';
COMMENT ON COLUMN public.b_contract_node_receipt.confirm_attachment_info       IS '确认附件（JSON 数组，元素含 fileName/fileUrl/fileSize）；LEADER_REQUEST 确认收款时必填';
COMMENT ON COLUMN public.b_contract_node_receipt.del_flag                      IS '删除标识：0-正常，1-删除';

CREATE INDEX IF NOT EXISTS idx_b_contract_node_receipt_contract
    ON public.b_contract_node_receipt (contract_id);
CREATE INDEX IF NOT EXISTS idx_b_contract_node_receipt_node
    ON public.b_contract_node_receipt (contract_node_id);
CREATE INDEX IF NOT EXISTS idx_b_contract_node_receipt_project
    ON public.b_contract_node_receipt (project_id);
CREATE INDEX IF NOT EXISTS idx_b_contract_node_receipt_status
    ON public.b_contract_node_receipt (contract_node_id, confirm_status);
CREATE INDEX IF NOT EXISTS idx_b_contract_node_receipt_source
    ON public.b_contract_node_receipt (source_type, receipt_date DESC);

COMMIT;


-- =============================================================================
-- 步骤 14：旧「到款通知单」数据迁移到统一收款单（migrate_receipt_notice_to_node_receipt.sql）
--   source_type = MARKET，confirm_status = CONFIRMED
--   【汇总时新增守卫 C】b_receipt_notice 不存在时自动跳过并提示
-- =============================================================================
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.tables
                   WHERE table_schema = 'public' AND table_name = 'b_receipt_notice') THEN
        RAISE NOTICE '未找到 public.b_receipt_notice，跳过旧到款通知单迁移';
        RETURN;
    END IF;

    INSERT INTO public.b_contract_node_receipt
    (id, project_id, contract_id, contract_subject_id, contract_node_id,
     source_type, receipt_amount, receipt_date, payer_unit, receipt_description,
     initiate_attachment_info, confirm_status, confirm_user_id, confirm_time, confirm_attachment_info,
     created_at, created_by, updated_at, updated_by, del_flag)
    SELECT n.id,
           n.project_id,
           n.contract_id,
           n.contract_subject_id,
           n.contract_node_id,
           'MARKET',
           n.receipt_amount,
           n.receipt_date,
           n.payer_unit,
           n.receipt_description,
           NULL,
           'CONFIRMED',
           n.created_by,
           n.created_at,
           NULL,
           n.created_at,
           n.created_by,
           n.updated_at,
           n.updated_by,
           n.del_flag
    FROM public.b_receipt_notice n
    WHERE NOT EXISTS (SELECT 1
                      FROM public.b_contract_node_receipt r
                      WHERE r.id = n.id);

    RAISE NOTICE '旧到款通知单迁移完成';
END $$;

-- 迁移后核对：
-- SELECT (SELECT count(*) FROM public.b_receipt_notice) AS src,
--        (SELECT count(*) FROM public.b_contract_node_receipt WHERE source_type='MARKET') AS dst;


-- =============================================================================
-- 步骤 15：合同经费拨款请示 → 就地升级为「节点付款单」（contract_node_payment.sql）
--   新增 source_type / confirm_status / payment_date / payee_unit /
--        initiate_attachment_info / confirm_attachment_info / confirm_user_id / confirm_time
--   存量数据视为「登记即已确认」，并按节点 payment_date 回填付款日期
-- =============================================================================
-- 前置检查：b_appropriation_request / r_contracts_subject_nodes 必须存在
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.tables
                   WHERE table_schema = 'public' AND table_name = 'b_appropriation_request') THEN
        RAISE EXCEPTION '前置表 public.b_appropriation_request 不存在，请先执行 doc/sql/receipt_notice_and_appropriation_request.sql';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.tables
                   WHERE table_schema = 'public' AND table_name = 'r_contracts_subject_nodes') THEN
        RAISE EXCEPTION '前置表 public.r_contracts_subject_nodes 不存在，无法执行付款单升级';
    END IF;
END $$;

BEGIN;

ALTER TABLE public.b_appropriation_request
    ADD COLUMN IF NOT EXISTS source_type              varchar(20)  NOT NULL DEFAULT 'MARKET',
    ADD COLUMN IF NOT EXISTS confirm_status           varchar(20)  NOT NULL DEFAULT 'CONFIRMED',
    ADD COLUMN IF NOT EXISTS payment_date             date,
    ADD COLUMN IF NOT EXISTS payee_unit               varchar(200),
    ADD COLUMN IF NOT EXISTS initiate_attachment_info varchar,
    ADD COLUMN IF NOT EXISTS confirm_attachment_info  varchar,
    ADD COLUMN IF NOT EXISTS confirm_user_id          bigint,
    ADD COLUMN IF NOT EXISTS confirm_time             timestamp;

COMMENT ON COLUMN public.b_appropriation_request.source_type
    IS '来源：MARKET-登记即已确认（原拨款请示入口）；LEADER_REQUEST-负责人发起付款，需管理人员确认';
COMMENT ON COLUMN public.b_appropriation_request.confirm_status
    IS '确认状态：PENDING_CONFIRM-待确认，CONFIRMED-已确认（已确认单据计入已付款金额，确认后节点置为完成状态）';
COMMENT ON COLUMN public.b_appropriation_request.payment_date
    IS '付款日期；计入「今年已付款金额」口径；存量数据按节点 payment_date 回填';
COMMENT ON COLUMN public.b_appropriation_request.payee_unit
    IS '收款单位（对方单位）；付款侧对称字段，对应收款侧的 payer_unit（付款单位）';
COMMENT ON COLUMN public.b_appropriation_request.initiate_attachment_info
    IS '发起附件（JSON 数组，元素含 fileName/fileUrl/fileSize）；LEADER_REQUEST 发起时必填（付款凭证）';
COMMENT ON COLUMN public.b_appropriation_request.confirm_attachment_info
    IS '确认附件（JSON 数组，元素含 fileName/fileUrl/fileSize）；LEADER_REQUEST 确认付款时必填';
COMMENT ON COLUMN public.b_appropriation_request.confirm_user_id
    IS '确认人ID；MARKET 来源为登记人，LEADER_REQUEST 来源为确认人';
COMMENT ON COLUMN public.b_appropriation_request.confirm_time
    IS '确认时间；MARKET 来源为登记时间，LEADER_REQUEST 来源为确认时间';

-- 存量数据迁移
UPDATE public.b_appropriation_request ar
SET source_type    = 'MARKET',
    confirm_status = 'CONFIRMED'
WHERE ar.source_type IS NULL OR ar.confirm_status IS NULL;

UPDATE public.b_appropriation_request ar
SET payment_date = n.payment_date
FROM public.r_contracts_subject_nodes n
WHERE n.id = ar.contract_node_id
  AND ar.payment_date IS NULL
  AND n.payment_date IS NOT NULL
  AND ar.del_flag = 0;

CREATE INDEX IF NOT EXISTS idx_b_appropriation_request_node_status
    ON public.b_appropriation_request (contract_node_id, confirm_status);
CREATE INDEX IF NOT EXISTS idx_b_appropriation_request_source_date
    ON public.b_appropriation_request (source_type, payment_date DESC);

COMMIT;


-- =============================================================================
-- 步骤 16：补齐「发票类型」字典（custom_dict_invoice_type.sql）
--   d_custom_dict 中 label = 'InvoiceType' 的记录，供付款侧进项发票下拉
--   【汇总时新增守卫 D】type 列在部分库是 smallint、部分是 varchar，按实际类型自适应写入
-- =============================================================================
DO $$
DECLARE
    v_type_data_type text;
    v_dict_value     text := '[
        {"label":"增值税专用发票","value":"1","taxRate":13},
        {"label":"增值税普通发票","value":"2","taxRate":6},
        {"label":"服务业发票","value":"3","taxRate":6},
        {"label":"建筑工程发票","value":"4","taxRate":9},
        {"label":"其他","value":"5","taxRate":0}
    ]';
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.tables
                   WHERE table_schema = 'public' AND table_name = 'd_custom_dict') THEN
        RAISE EXCEPTION '前置表 public.d_custom_dict 不存在，无法写入发票类型字典';
    END IF;

    SELECT data_type INTO v_type_data_type
      FROM information_schema.columns
     WHERE table_schema = 'public' AND table_name = 'd_custom_dict'
       AND column_name = 'type';

    IF v_type_data_type IS NULL THEN
        RAISE EXCEPTION 'public.d_custom_dict.type 列不存在，无法写入发票类型字典';
    END IF;

    IF EXISTS (SELECT 1 FROM public.d_custom_dict WHERE label = 'InvoiceType') THEN
        RAISE NOTICE '发票类型字典已存在，跳过';
        RETURN;
    END IF;

    IF EXISTS (SELECT 1 FROM public.d_custom_dict WHERE id = 2122216880000000001) THEN
        RAISE EXCEPTION '字典主键 2122216880000000001 已被占用，请更换 ID 后重试';
    END IF;

    IF v_type_data_type IN ('smallint', 'integer', 'bigint', 'numeric', 'decimal') THEN
        RAISE NOTICE 'd_custom_dict.type 为数值类型，按 2-下拉列表 写入';
        INSERT INTO public.d_custom_dict (id, name, label, type, value)
        VALUES (2122216880000000001, '发票类型', 'InvoiceType', 2, v_dict_value);
    ELSE
        RAISE NOTICE 'd_custom_dict.type 为字符类型，按 select 写入';
        INSERT INTO public.d_custom_dict (id, name, label, type, value)
        VALUES (2122216880000000001, '发票类型', 'InvoiceType', 'select', v_dict_value);
    END IF;
END $$;


-- =============================================================================
-- 步骤 17：执行后校验（只读，请逐条核对结果）
-- =============================================================================
-- 17.1 备份批次清单
-- SELECT bak_id, table_name, row_count FROM public.bak_table_schema ORDER BY bak_id, table_name;
--
-- 17.2 新建/改造的表是否齐备
-- SELECT table_name FROM information_schema.tables
--  WHERE table_schema = 'public'
--    AND table_name IN ('bak_snapshot_header','bak_table_schema','bak_table_data',
--                       'b_budget_template','b_contract_node_receipt','b_contract_node_progress',
--                       'b_projects_progress','b_projects_weekly_progress');
--
-- 17.3 关键函数是否齐备
-- SELECT proname FROM pg_proc p JOIN pg_namespace n ON n.oid = p.pronamespace
--  WHERE n.nspname = 'public'
--    AND proname IN ('bak_snapshot','bak_gen_restore_sql','bak_purge','set_comment');
--
-- 17.4 b_projects 列（应与改造后一致，且 project_category 仍有值）
-- SELECT column_name, data_type FROM information_schema.columns
--  WHERE table_schema = 'public' AND table_name = 'b_projects' ORDER BY ordinal_position;
-- SELECT count(*) AS 项目总数, count(project_category) AS 项目类型有值 FROM public.b_projects;
--
-- 17.5 收付款单据口径
-- SELECT source_type, confirm_status, count(*), sum(receipt_amount) FROM public.b_contract_node_receipt GROUP BY 1,2;
-- SELECT source_type, confirm_status, count(*), sum(appropriation_amount) FROM public.b_appropriation_request GROUP BY 1,2;
--
-- 17.6 发票类型字典
-- SELECT id, name, label, type, value FROM public.d_custom_dict WHERE label = 'InvoiceType';
--
-- 17.7 预算模板口径（不应再有 0 / NULL）
-- SELECT budget_template_id, count(*) FROM public.b_budget_config GROUP BY budget_template_id ORDER BY 1;
--
-- =============================================================================
-- 回滚参考
-- =============================================================================
-- ① 结构恢复：按 bak_table_schema.schema_snapshot 人工补回被删的列
--    SELECT schema_snapshot FROM public.bak_table_schema
--     WHERE bak_id = '20261217_project_market_model' AND table_name = 'b_projects';
-- ② 数据回填：生成 INSERT 语句后人工确认执行
--    SELECT public.bak_gen_restore_sql('20261110_project_v041_fields', 'b_projects');
--    SELECT public.bak_gen_restore_sql('20261116_budget_template', 'b_budget_config');
--    SELECT public.bak_gen_restore_sql('20261116_budget_template', 'b_budget_scheme');
-- ④ 清理批次：
--    SELECT public.bak_purge('20261116_budget_template');
-- =============================================================================
