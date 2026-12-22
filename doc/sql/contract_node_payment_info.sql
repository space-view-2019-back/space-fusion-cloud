-- =============================================================================
-- 合同节点：收/支信息列扩容（varchar(255) → text）
-- =============================================================================
-- 需求背景：
--   合同节点收/支信息 payment_info 以 JSON 数组形式存储每一笔已确认的收/付款记录，
--   元素为 {amount, date}。登记收款（市场部）/请款确认（负责人）后，
--   Service 层会把该节点**全部**已确认单据重新序列化回写。
--   单笔约 39 字符，节点收款笔数达到 7 笔时 JSON 长度即超过 255，
--   导致 PostgreSQL 抛 "值太长了(255)"，整批保存回滚。
--   同一张表的 attachment_info / history_info 此前已按 text 处理，本次补齐 payment_info。
--
-- 影响范围：
--   1. 表 public.r_contracts_subject_nodes ←→ 合同节点主表
--      payment_info：character varying(255) → text
--   2. 写入方：
--      com.sf.biz.service.impl.BContractNodeReceiptServiceImpl  （收款侧）
--      com.sf.biz.service.impl.BContractNodePaymentServiceImpl  （付款侧）
--
-- 说明：
--   - 仅放宽列宽，不改列名、不改数据格式，既有数据无需迁移。
--   - varchar → text 属于安全放宽，PostgreSQL 不会因类型变更丢失约束或索引。
--   - 同表 ding_count 仍为 varchar(255)，存放钉钉统计 JSON，若后续统计项增多需另行评估。
-- =============================================================================

BEGIN;

ALTER TABLE public.r_contracts_subject_nodes
    ALTER COLUMN payment_info TYPE text;

COMMENT ON COLUMN public.r_contracts_subject_nodes.payment_info IS '节点收/支信息JSON数组；元素含 amount/date；每次收/付款确认后按该节点全部已确认单据重写';

COMMIT;
