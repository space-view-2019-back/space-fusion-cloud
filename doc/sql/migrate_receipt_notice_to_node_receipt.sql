-- =============================================================================
-- 库：space-fusion-biz-ops-new（PostgreSQL）
-- 作用：把旧表 b_receipt_notice（到款通知单）的历史数据迁移到统一单据表
--       b_contract_node_receipt（节点收款单）
-- 依据：收款侧统一收款单据改造（市场部登记 / 负责人请款+确认，两入口合一）
--
-- 说明：
--   1. 迁移前请先执行 doc/sql/contract_node_receipt.sql 建表。
--   2. 迁移口径：
--        source_type     = 'MARKET'          —— 旧「到款通知单」入口属于市场部直接登记
--        confirm_status  = 'CONFIRMED'       —— 旧单据登记即已到款，视同已确认
--        confirm_user_id = created_by        —— 确认人取原登记人
--        confirm_time    = created_at        —— 确认时间取原登记时间
--   3. 脚本幂等：以 NOT EXISTS 判断是否已迁移，可重复执行。
--   4. 迁移后旧表 b_receipt_notice 保留为历史归档，不再有读写；
--      如需彻底下线，在确认无回滚需求后再单独 DROP，本脚本不做删除。
-- =============================================================================

BEGIN;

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

COMMIT;
