-- =============================================================================
-- 库：space-fusion-biz-ops-new（PostgreSQL）
-- 对象：public.b_appropriation_request   合同经费拨款请示 → 就地升级为「节点付款单」
-- 依据：需求 V0.41 §4.5.1.4.3 / F-CTR-17，收款侧统一单据模式（b_contract_node_receipt）对齐
--
-- 说明：
--   1. 本表就地升级为「付款侧统一付款单据」，与收款侧 b_contract_node_receipt 结构对称：
--        ① source_type = 'MARKET'         —— 登记即已确认（原「拨款请示」入口语义，保存即完成节点）
--        ② source_type = 'LEADER_REQUEST' —— 负责人发起付款（上传付款凭证）→ 管理人员确认付款
--   2. 「已付款金额」口径：仅统计 confirm_status = 'CONFIRMED' 的单据；
--      节点的累计已付款金额同样按已确认单据合计，两个入口混用不会互相覆盖。
--   3. 原有字段 appropriation_amount（本次拨款金额）、invoice_type（发票类型）、
--      tax_rate（税率）、appropriation_description（拨款描述）全部保留，语义与字段名不变，
--      以避免破坏既有代码与历史数据；新增付款日期与收款单位字段承载「付款」语义。
--   4. 合同性质约束：仅允许 contract_nature = 'EXPENDITURE'（项目付款合同），由 Service 层校验。
--   5. 存量数据迁移：新增列带默认值，存量单据视为「登记即已确认」（source_type=MARKET，
--      confirm_status=CONFIRMED），并按节点 payment_date 回填付款日期。
--   6. 本期不关联审批流程，故未包含流程/审批状态字段；确认付款直接生效。
-- =============================================================================

BEGIN;

-- -----------------------------------------------------------------------------
-- ① 扩展列：付款侧统一单据所需字段
-- -----------------------------------------------------------------------------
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

-- -----------------------------------------------------------------------------
-- ② 存量数据迁移
--    存量单据统一视为「登记即已确认」，并按节点 payment_date 回填付款日期
-- -----------------------------------------------------------------------------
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

-- -----------------------------------------------------------------------------
-- ③ 索引
-- -----------------------------------------------------------------------------
CREATE INDEX IF NOT EXISTS idx_b_appropriation_request_node_status
    ON public.b_appropriation_request (contract_node_id, confirm_status);
CREATE INDEX IF NOT EXISTS idx_b_appropriation_request_source_date
    ON public.b_appropriation_request (source_type, payment_date DESC);

COMMIT;
