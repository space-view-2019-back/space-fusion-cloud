-- ============================================================
-- ERP 采购申请单
-- 数据库：PostgreSQL
-- 数据来源：ERP 列表接口 get_obj_view_list / object_key:bill_purchaseing_apply
-- 字段：取接口返回的表头字段（header_ 前缀）；明细字段不入库
-- ============================================================

CREATE TABLE IF NOT EXISTS erp_bill_purchaseing_apply
(
    id                       BIGINT         NOT NULL,          -- 主键ID（ERP数据ID，同data_id）
    bill_date                BIGINT,                          -- 单据日期（Unix时间戳/秒）
    bill_no                  VARCHAR(64),                     -- 单据编号
    number_rule_type_name    VARCHAR(64),                     -- 单据类型
    bill_status_name         VARCHAR(64),                     -- 单据状态
    bill_status              VARCHAR(16),                     -- 状态码（Y=已审核，S=审核中）
    purchase_status_name     VARCHAR(64),                     -- 采购状态
    close_status_name        VARCHAR(64),                     -- 关闭状态
    builder_name             VARCHAR(64),                     -- 制单人
    applier_name             VARCHAR(64),                     -- 申请人
    apply_dpet_name          VARCHAR(128),                    -- 申请部门
    currency_key             VARCHAR(32),                     -- 币别
    print_count              INTEGER,                         -- 打印次数
    purchase_qty             NUMERIC(18, 4),                  -- 已采购数量合计
    bill_qty                 NUMERIC(18, 4),                  -- 申请数量合计
    ud_97306_project_name    VARCHAR(128),                    -- 项目名称
    ud_97306_account_name    VARCHAR(256),                    -- 辅助核算科目
    ud_97306_tongyongwuzi    VARCHAR(64),                     -- 通用物资（物资/外协外购）
    ud_97306_yewuleixing     VARCHAR(64),                     -- 业务类型
    ud_97306_lingxingcaigou  VARCHAR(32),                     -- 零星采购
    ud_97306_yanfawuzi       VARCHAR(32),                     -- 研发物资
    data_id                  BIGINT,                          -- 数据ID
    detail_view_key          VARCHAR(64),                     -- 详情视图key
    object_key               VARCHAR(64),                     -- 对象key
    add_view_key             VARCHAR(64),                     -- 新增视图key
    created_at               TIMESTAMP(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP, -- 首次入库时间
    updated_at               TIMESTAMP(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP, -- 最近更新时间
    CONSTRAINT pk_erp_bill_purchaseing_apply PRIMARY KEY (id)
);

COMMENT ON TABLE erp_bill_purchaseing_apply IS 'ERP采购申请单（列表接口表头数据）';

COMMENT ON COLUMN erp_bill_purchaseing_apply.id IS '主键ID（ERP数据ID，同data_id）';
COMMENT ON COLUMN erp_bill_purchaseing_apply.bill_date IS '单据日期（Unix时间戳/秒）';
COMMENT ON COLUMN erp_bill_purchaseing_apply.bill_no IS '单据编号';
COMMENT ON COLUMN erp_bill_purchaseing_apply.number_rule_type_name IS '单据类型';
COMMENT ON COLUMN erp_bill_purchaseing_apply.bill_status_name IS '单据状态';
COMMENT ON COLUMN erp_bill_purchaseing_apply.bill_status IS '状态码（Y=已审核，S=审核中）';
COMMENT ON COLUMN erp_bill_purchaseing_apply.purchase_status_name IS '采购状态';
COMMENT ON COLUMN erp_bill_purchaseing_apply.close_status_name IS '关闭状态';
COMMENT ON COLUMN erp_bill_purchaseing_apply.builder_name IS '制单人';
COMMENT ON COLUMN erp_bill_purchaseing_apply.applier_name IS '申请人';
COMMENT ON COLUMN erp_bill_purchaseing_apply.apply_dpet_name IS '申请部门';
COMMENT ON COLUMN erp_bill_purchaseing_apply.currency_key IS '币别';
COMMENT ON COLUMN erp_bill_purchaseing_apply.print_count IS '打印次数';
COMMENT ON COLUMN erp_bill_purchaseing_apply.purchase_qty IS '已采购数量合计';
COMMENT ON COLUMN erp_bill_purchaseing_apply.bill_qty IS '申请数量合计';
COMMENT ON COLUMN erp_bill_purchaseing_apply.ud_97306_project_name IS '项目名称';
COMMENT ON COLUMN erp_bill_purchaseing_apply.ud_97306_account_name IS '辅助核算科目';
COMMENT ON COLUMN erp_bill_purchaseing_apply.ud_97306_tongyongwuzi IS '通用物资（物资/外协外购）';
COMMENT ON COLUMN erp_bill_purchaseing_apply.ud_97306_yewuleixing IS '业务类型';
COMMENT ON COLUMN erp_bill_purchaseing_apply.ud_97306_lingxingcaigou IS '零星采购';
COMMENT ON COLUMN erp_bill_purchaseing_apply.ud_97306_yanfawuzi IS '研发物资';
COMMENT ON COLUMN erp_bill_purchaseing_apply.data_id IS '数据ID';
COMMENT ON COLUMN erp_bill_purchaseing_apply.detail_view_key IS '详情视图key';
COMMENT ON COLUMN erp_bill_purchaseing_apply.object_key IS '对象key';
COMMENT ON COLUMN erp_bill_purchaseing_apply.add_view_key IS '新增视图key';
COMMENT ON COLUMN erp_bill_purchaseing_apply.created_at IS '首次入库时间';
COMMENT ON COLUMN erp_bill_purchaseing_apply.updated_at IS '最近更新时间';

-- 按单据编号检索
CREATE INDEX IF NOT EXISTS idx_erp_bill_purchaseing_apply_bill_no
    ON erp_bill_purchaseing_apply (bill_no);

-- 按单据日期检索
CREATE INDEX IF NOT EXISTS idx_erp_bill_purchaseing_apply_bill_date
    ON erp_bill_purchaseing_apply (bill_date);
