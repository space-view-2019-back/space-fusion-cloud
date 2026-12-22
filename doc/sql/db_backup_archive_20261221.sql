-- =============================================================================
-- 存量备份散表归档（把 public 下 <表名>_bak_<yyyyMMdd> 的数据统一并入备份表）
-- -----------------------------------------------------------------------------
-- 背景：
--   历史迁移脚本在业务 schema 中留下了 8 张 _bak_YYYYMMDD 表，数据分散、污染 schema。
--   本脚本把它们统一归档进 db_backup_common.sql 建的备份表，然后删除散表。
--
-- 前置：先执行 doc/sql/db_backup_common.sql
--
-- 幂等：可重复执行。归档过的散表已不存在，本脚本自动跳过；备份数据不会重复写入。
--
-- ⚠ 第 ④ 步会 DROP 散表，属于不可逆操作。
--   确认归档数据无误后再放开执行（默认注释状态）。
-- =============================================================================

BEGIN;

-- -----------------------------------------------------------------------------
-- ① 归档所有 _bak_<yyyyMMdd> 散表
--    批次号：legacy_<日期>（沿用原备份表的日期，便于溯源）
--    归档表名：去掉 _bak_<日期> 后缀的原表名
-- -----------------------------------------------------------------------------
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

-- -----------------------------------------------------------------------------
-- ② 校验：归档行数与散表行数是否一致
-- -----------------------------------------------------------------------------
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

-- =============================================================================
-- 归档结果核对（在 ③ 删除散表之前务必确认）
-- =============================================================================
-- SELECT * FROM public.v_bak_snapshot_list WHERE bak_id LIKE 'legacy_%' ORDER BY bak_id, table_name;
--
-- 抽查某张备份表的数据：
-- SELECT row_data FROM public.bak_table_data
--  WHERE bak_id = 'legacy_20261217' AND table_name = 'b_projects' LIMIT 5;
--
-- =============================================================================
-- ③ 删除散表（不可逆，确认 ② 校验通过后放开执行）
-- =============================================================================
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
--
-- =============================================================================
-- ④ 回滚参考
--    备份数据未删除，回填时先按 bak_table_schema.schema_snapshot 恢复列结构，
--    再执行回填 SQL：
--      SELECT public.bak_gen_restore_sql('legacy_20261217', 'b_projects');
--    整批次清空：
--      SELECT public.bak_purge('legacy_20261217');
-- =============================================================================
