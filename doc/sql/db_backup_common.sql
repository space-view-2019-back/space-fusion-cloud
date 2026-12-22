-- =============================================================================
-- 数据库备份统一设施（所有结构变更脚本共用，禁止再出现 <表名>_bak_<日期> 这类散表）
-- -----------------------------------------------------------------------------
-- 设计目标：
--   1. 备份数据集中存放 —— 全部落在 bak_snapshot_header / bak_table_schema /
--      bak_table_data 三张固定表里，不再在业务 schema 中新建 _bak_YYYYMMDD 表；
--   2. 结构与数据分离 —— 删列前把列结构（类型/默认值/注释）写入 bak_table_schema，
--      把行数据（整行 JSONB）写入 bak_table_data，缺一不可；
--   3. 幂等 —— 同一 bak_id + table_name 只备份一次，脚本可重复执行；
--   4. 可回滚 —— bak_gen_restore_sql() 生成回填 SQL，人工确认后执行。
--
-- 表说明：
--   bak_snapshot_header  备份批次头：一次结构变更 = 一个 bak_id
--   bak_table_schema    每个表的列结构快照（JSONB）
--   bak_table_data      每个表的行数据快照（每行一条 JSONB）
--
-- 用法（迁移脚本中，删列/删表/改类型之前调用）：
--   SELECT public.bak_snapshot('20261217_project_market_model', 'b_projects');
--   SELECT public.bak_snapshot('20261217_project_market_model', 'r_projects_task_source');
--
-- 查询：
--   -- 查看所有备份批次
--   SELECT * FROM public.bak_snapshot_header ORDER BY bak_date DESC;
--   -- 查看某批次备份了哪些表、各多少行
--   SELECT table_name, row_count FROM public.bak_table_schema WHERE bak_id = '...';
--   -- 查看某表某批次的备份数据
--   SELECT row_data FROM public.bak_table_data
--   WHERE bak_id = '...' AND table_name = 'b_projects';
--   -- 生成回填 SQL（人工执行）
--   SELECT public.bak_gen_restore_sql('20261217_project_market_model', 'b_projects');
--   -- 删除某批次
--   SELECT public.bak_purge('20261217_project_market_model');
--
-- 适用：PostgreSQL 9.4+（依赖 jsonb / to_jsonb / jsonb_agg）
-- =============================================================================

BEGIN;

-- -----------------------------------------------------------------------------
-- ① 备份批次头
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.bak_snapshot_header
(
    bak_id      varchar(64)  NOT NULL,           -- 批次号，建议 <日期>_<脚本标识>
    script_name varchar(200),                   -- 来源迁移脚本名
    bak_date    date          NOT NULL DEFAULT current_date,
    remark      text,                           -- 变更内容说明
    created_at  timestamp     NOT NULL DEFAULT now(),
    CONSTRAINT pk_bak_snapshot_header PRIMARY KEY (bak_id)
);

COMMENT ON TABLE  public.bak_snapshot_header IS '备份批次头；一次结构变更对应一个 bak_id';
COMMENT ON COLUMN public.bak_snapshot_header.bak_id      IS '批次号；建议 <yyyyMMdd>_<脚本标识>，主键';
COMMENT ON COLUMN public.bak_snapshot_header.script_name IS '来源迁移脚本名';
COMMENT ON COLUMN public.bak_snapshot_header.bak_date    IS '备份日期；默认执行当天';
COMMENT ON COLUMN public.bak_snapshot_header.remark      IS '变更内容说明';
COMMENT ON COLUMN public.bak_snapshot_header.created_at  IS '创建时间';

-- -----------------------------------------------------------------------------
-- ② 列结构快照
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.bak_table_schema
(
    id              bigserial   NOT NULL,
    bak_id          varchar(64) NOT NULL,
    table_name      varchar(100) NOT NULL,
    schema_snapshot jsonb       NOT NULL,        -- 列定义数组
    row_count       bigint,                       -- 对应数据行数
    created_at      timestamp   NOT NULL DEFAULT now(),
    CONSTRAINT pk_bak_table_schema PRIMARY KEY (id),
    CONSTRAINT uk_bak_table_schema UNIQUE (bak_id, table_name)
);

CREATE INDEX IF NOT EXISTS idx_bak_table_schema_bak
    ON public.bak_table_schema (bak_id);

COMMENT ON TABLE  public.bak_table_schema IS '备份的列结构快照；JSONB 数组，每项含列名/类型/默认值/注释';
COMMENT ON COLUMN public.bak_table_schema.schema_snapshot IS '列定义数组；name/type/len/numeric_precision/numeric_scale/nullable/default/comment';
COMMENT ON COLUMN public.bak_table_schema.row_count       IS '该表备份的数据行数';

-- -----------------------------------------------------------------------------
-- ③ 行数据快照
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.bak_table_data
(
    id         bigserial      NOT NULL,
    bak_id     varchar(64)    NOT NULL,
    table_name varchar(100)   NOT NULL,
    row_data   jsonb          NOT NULL,           -- 整行 to_jsonb 结果
    created_at timestamp      NOT NULL DEFAULT now(),
    CONSTRAINT pk_bak_table_data PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS idx_bak_table_data_bak
    ON public.bak_table_data (bak_id, table_name);

COMMENT ON TABLE  public.bak_table_data IS '备份的行数据；每行一条 JSONB，键为原列名';
COMMENT ON COLUMN public.bak_table_data.row_data IS '整行 JSONB；用 to_jsonb(表别名) 生成';

COMMIT;

-- =============================================================================
-- 快照函数
-- =============================================================================
CREATE OR REPLACE FUNCTION public.bak_snapshot(
    p_bak_id     text,
    p_table_name text,
    p_where      text DEFAULT NULL,
    p_store_name text DEFAULT NULL      -- 归档时写入的表名，缺省与 p_table_name 相同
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

-- 回填 SQL 生成函数
--   前提：目标表的列结构已按 bak_table_schema.schema_snapshot 恢复
--   用法：SELECT public.bak_gen_restore_sql('批次号', '表名');
--
--   细节：
--     ① 值经 jsonb_populate_record 按目标表类型转换；
--     ② 备份之后新增的列（备份 JSONB 中没有）自动取目标表的列默认值，
--        避免 NOT NULL 列回填时因缺值失败；
--     ③ 序列默认值（nextval）不参与合并，避免推进序列。
-- =============================================================================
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

    -- 备份时已存在的列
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

-- =============================================================================
-- 批次清理函数
-- =============================================================================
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

-- =============================================================================
-- 清单视图
-- =============================================================================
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

-- =============================================================================
-- 通用辅助：安全设置列注释（列不存在时跳过，不报错）
--   迁移脚本中列可能被前序脚本删掉，直接 COMMENT ON COLUMN 会中断整个事务。
--   用法：SELECT public.set_comment('b_projects', 'funding_channel', '经费渠道');
-- =============================================================================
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

