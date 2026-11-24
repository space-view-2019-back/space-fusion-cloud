-- ============================================================
-- ERP 采购入库单
-- 数据库：PostgreSQL
-- 数据来源：ERP 列表接口 get_obj_view_list / object_key:bill_stock_in_purchase
-- 字段：取接口返回字段；字段注释：取页面列
-- ============================================================

CREATE TABLE IF NOT EXISTS erp_bill_stock_in_purchase
(
    id                       BIGINT         NOT NULL,          -- 主键ID（ERP数据ID，同data_id）
    bill_date                BIGINT,                          -- 单据日期（Unix时间戳/秒）
    bill_no                  VARCHAR(64),                     -- 单据编号
    builder_name             VARCHAR(64),                     -- 制单人
    purchaser_name           VARCHAR(64),                     -- 采购员
    bill_status_name         VARCHAR(64),                     -- 单据状态
    voucher_status_name      VARCHAR(64),                     -- 记账状态
    supplier_name            VARCHAR(256),                    -- 供货单位
    ud_97306_project_name    VARCHAR(128),                    -- 项目名称
    ud_97306_xiangmu_id      VARCHAR(128),                    -- 项目核算编码
    ud_97306_account_name    VARCHAR(256),                    -- 辅助核算科目
    stock_name               VARCHAR(128),                    -- 入库仓库
    bill_qty                 NUMERIC(18, 4),                  -- 总数量
    ud_97306_hongchong       VARCHAR(32),                     -- 红蓝单标识
    currency_name            VARCHAR(32),                     -- 币别
    no_confirm_amount        NUMERIC(18, 4),                  -- 未核销金额
    confirm_amount           NUMERIC(18, 4),                  -- 核销金额
    source_bill_no           VARCHAR(64),                     -- 关联单据
    note                     TEXT,                            -- 备注
    print_count              INTEGER,                         -- 打印次数
    ud_97306_account_number  VARCHAR(64),                     -- 辅助核算科目编码
    ud_97306_account_id      BIGINT,                          -- 辅助核算科目id
    ud_97306_project_id      BIGINT,                          -- 项目id
    ud_97306_hetongnum       VARCHAR(64),                     -- 合同编号（接口字段ud_97306_hetongNum）
    data_id                  BIGINT,                          -- 数据ID
    detail_view_key          VARCHAR(64),                     -- 详情视图key
    object_key               VARCHAR(64),                     -- 对象key
    created_at               TIMESTAMP(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP, -- 首次入库时间
    updated_at               TIMESTAMP(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP, -- 最近更新时间
    CONSTRAINT pk_erp_bill_stock_in_purchase PRIMARY KEY (id)
);

COMMENT ON TABLE erp_bill_stock_in_purchase IS 'ERP采购入库单（列表接口数据）';

COMMENT ON COLUMN erp_bill_stock_in_purchase.id IS '主键ID（ERP数据ID，同data_id）';
COMMENT ON COLUMN erp_bill_stock_in_purchase.bill_date IS '单据日期（Unix时间戳/秒）';
COMMENT ON COLUMN erp_bill_stock_in_purchase.bill_no IS '单据编号';
COMMENT ON COLUMN erp_bill_stock_in_purchase.builder_name IS '制单人';
COMMENT ON COLUMN erp_bill_stock_in_purchase.purchaser_name IS '采购员';
COMMENT ON COLUMN erp_bill_stock_in_purchase.bill_status_name IS '单据状态';
COMMENT ON COLUMN erp_bill_stock_in_purchase.voucher_status_name IS '记账状态';
COMMENT ON COLUMN erp_bill_stock_in_purchase.supplier_name IS '供货单位';
COMMENT ON COLUMN erp_bill_stock_in_purchase.ud_97306_project_name IS '项目名称';
COMMENT ON COLUMN erp_bill_stock_in_purchase.ud_97306_xiangmu_id IS '项目核算编码';
COMMENT ON COLUMN erp_bill_stock_in_purchase.ud_97306_account_name IS '辅助核算科目';
COMMENT ON COLUMN erp_bill_stock_in_purchase.stock_name IS '入库仓库';
COMMENT ON COLUMN erp_bill_stock_in_purchase.bill_qty IS '总数量';
COMMENT ON COLUMN erp_bill_stock_in_purchase.ud_97306_hongchong IS '红蓝单标识';
COMMENT ON COLUMN erp_bill_stock_in_purchase.currency_name IS '币别';
COMMENT ON COLUMN erp_bill_stock_in_purchase.no_confirm_amount IS '未核销金额';
COMMENT ON COLUMN erp_bill_stock_in_purchase.confirm_amount IS '核销金额';
COMMENT ON COLUMN erp_bill_stock_in_purchase.source_bill_no IS '关联单据';
COMMENT ON COLUMN erp_bill_stock_in_purchase.note IS '备注';
COMMENT ON COLUMN erp_bill_stock_in_purchase.print_count IS '打印次数';
COMMENT ON COLUMN erp_bill_stock_in_purchase.ud_97306_account_number IS '辅助核算科目编码';
COMMENT ON COLUMN erp_bill_stock_in_purchase.ud_97306_account_id IS '辅助核算科目id';
COMMENT ON COLUMN erp_bill_stock_in_purchase.ud_97306_project_id IS '项目id';
COMMENT ON COLUMN erp_bill_stock_in_purchase.ud_97306_hetongnum IS '合同编号（接口字段ud_97306_hetongNum）';
COMMENT ON COLUMN erp_bill_stock_in_purchase.data_id IS '数据ID';
COMMENT ON COLUMN erp_bill_stock_in_purchase.detail_view_key IS '详情视图key';
COMMENT ON COLUMN erp_bill_stock_in_purchase.object_key IS '对象key';
COMMENT ON COLUMN erp_bill_stock_in_purchase.created_at IS '首次入库时间';
COMMENT ON COLUMN erp_bill_stock_in_purchase.updated_at IS '最近更新时间';

-- 按单据编号检索
CREATE INDEX IF NOT EXISTS idx_erp_bill_stock_in_purchase_bill_no
    ON erp_bill_stock_in_purchase (bill_no);

-- 按单据日期检索
CREATE INDEX IF NOT EXISTS idx_erp_bill_stock_in_purchase_bill_date
    ON erp_bill_stock_in_purchase (bill_date);

-- 按关联单据检索
CREATE INDEX IF NOT EXISTS idx_erp_bill_stock_in_purchase_source_bill_no
    ON erp_bill_stock_in_purchase (source_bill_no);
