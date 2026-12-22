-- =============================================================================
-- 合同节点：附件列 + 历史版本列
-- =============================================================================
-- 需求背景：
--   合同节点信息精简为「节点名称 / 计划时间 / 节点金额（含税，万元）/ 附件」，
--   附件新增时可选、编辑时必填；
--   编辑节点时把「变更前」的节点信息作为一条历史版本追加到节点行上。
--
-- 影响范围：
--   1. 表 public.r_contracts_subject_nodes  ←→  合同节点主表
--      新增列 attachment_info：节点附件（JSON 数组，元素含 fileName/fileUrl/fileSize）
--      新增列 history_info  ：节点历史版本（JSON 数组，元素为 ContractNodeHistoryBO）
--   2. 实体 com.sf.biz.model.entity.RContractsSubjectNodes#attachmentInfo / #historyInfo
--      出参回显：com.sf.biz.model.vo.contract.ContractVO.ContractSubjectNodeVO#attachments / #history
--
-- 说明：
--   - 两列均为新增普通业务列，不影响既有数据；历史数据默认空数组。
--   - 数据库层不建外键约束，一致性由 Service 层保证。
-- =============================================================================

BEGIN;

ALTER TABLE public.r_contracts_subject_nodes
    ADD COLUMN IF NOT EXISTS attachment_info text DEFAULT '[]';

ALTER TABLE public.r_contracts_subject_nodes
    ADD COLUMN IF NOT EXISTS history_info text DEFAULT '[]';

COMMENT ON COLUMN public.r_contracts_subject_nodes.attachment_info IS '节点附件JSON数组；元素含 fileName/fileUrl/fileSize；编辑节点时必填';
COMMENT ON COLUMN public.r_contracts_subject_nodes.history_info   IS '节点历史版本JSON数组；元素含 nodeName/plannedDate/taxNodeAmount/attachments/changedBy/changedAt；每次编辑节点追加一条变更前快照';

COMMIT;
