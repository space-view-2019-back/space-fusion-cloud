-- =============================================================================
-- 库：space-fusion-biz-ops-new（PostgreSQL）
-- 对象：public.d_custom_dict   补齐「发票类型」字典（label = InvoiceType）
--
-- 背景：
--   1. d_custom_dict 中不存在 label = 'InvoiceType' 的字典记录，
--      导致前端「发票类型」下拉为空（getDictOptions 返回 []）：
--        · 合同详情「合同经费拨款请示」弹窗（/appropriationRequest/*）
--        · 收付款管理「发起节点付款」弹窗（/contract/node/payment/initiate）
--      两个入口的 invoice_type 均为数据库 NOT NULL 约束，无法提交。
--   2. 该字典是付款侧（进项发票）专用：收款侧不需要，收款单表
--      b_contract_node_receipt 无 invoice_type / tax_rate 列。
--
-- 说明：
--   1. value 为 JSON 数组，type = 'select'；
--      选项除 label / value 外可带 taxRate（%），前端选中发票类型时自动回填税率
--      （前端逻辑见 apps/bizOps/src/views/contract/AppropriationRequestDialog.vue
--        与 apps/bizOps/src/views/paymentsReceipts/NodePaymentInitiateDialog.vue）。
--   2. 税率取值为常见进项税率初值，实际税率请按公司税务口径在「字典管理」中调整。
--   3. 幂等：已存在 InvoiceType 时不重复插入。
-- =============================================================================

BEGIN;

INSERT INTO public.d_custom_dict (id, name, label, type, value)
SELECT
    2122216880000000001,
    '发票类型',
    'InvoiceType',
    'select',
    '[
        {"label":"增值税专用发票","value":"1","taxRate":13},
        {"label":"增值税普通发票","value":"2","taxRate":6},
        {"label":"服务业发票","value":"3","taxRate":6},
        {"label":"建筑工程发票","value":"4","taxRate":9},
        {"label":"其他","value":"5","taxRate":0}
    ]'
WHERE NOT EXISTS (
    SELECT 1 FROM public.d_custom_dict WHERE label = 'InvoiceType'
);

COMMIT;

-- -----------------------------------------------------------------------------
-- 校验：执行后应返回 1 行 InvoiceType
-- -----------------------------------------------------------------------------
-- SELECT id, name, label, type, value FROM public.d_custom_dict WHERE label = 'InvoiceType';
