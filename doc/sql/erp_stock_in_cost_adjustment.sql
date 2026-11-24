-- ============================================================
-- ERP 入库成本调整单
-- 数据库：PostgreSQL
-- 数据来源：ERP 列表接口 get_obj_view_list / object_key:stock_in_cost_adjustment
-- 字段：取接口返回字段；字段注释：取页面列说明
-- ============================================================

CREATE TABLE IF NOT EXISTS erp_stock_in_cost_adjustment
(
    id                    BIGINT         NOT NULL,             -- 主键ID（ERP数据ID，同data_id）
    bill_no               VARCHAR(64),                        -- 单据编码
    bill_amount           NUMERIC(18, 4),                     -- 调整金额
    bill_date             BIGINT,                             -- 调整时间（Unix时间戳/秒）
    bill_status_name      VARCHAR(64),                        -- 单据状态
    voucher_status_name   VARCHAR(64),                        -- 记账状态
    builder_name          VARCHAR(64),                        -- 制单人
    builder_id            BIGINT,                             -- 制单人ID
    stock_name            VARCHAR(128),                       -- 入库仓库
    source_bill_no        VARCHAR(64),                        -- 来源单据编码
    ud_97306_project_name VARCHAR(128),                       -- 项目名称
    ud_97306_xiangmu_id   VARCHAR(128),                       -- 项目核算编码
    ud_97306_account_name VARCHAR(256),                       -- 辅助核算科目
    note                  TEXT,                               -- 备注
    print_count           INTEGER,                            -- 打印次数
    bill_status           VARCHAR(16),                        -- 状态码
    company_id            BIGINT,                             -- 公司ID
    data_id               BIGINT,                             -- 数据ID
    add_view_key          VARCHAR(64),                        -- 新增视图key
    view_key              VARCHAR(64),                        -- 列表视图key
    source_object_key     VARCHAR(64),                        -- 来源对象
    source_rule_key       VARCHAR(64),                        -- 来源规则
    detail_view_key       VARCHAR(64),                        -- 详情视图key
    object_key            VARCHAR(64),                        -- 对象key
    created_at            TIMESTAMP(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP, -- 首次入库时间
    updated_at            TIMESTAMP(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP, -- 最近更新时间
    CONSTRAINT pk_erp_stock_in_cost_adjustment PRIMARY KEY (id)
);

COMMENT ON TABLE erp_stock_in_cost_adjustment IS 'ERP入库成本调整单（列表接口数据）';

COMMENT ON COLUMN erp_stock_in_cost_adjustment.id IS '主键ID（ERP数据ID，同data_id）';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.bill_no IS '单据编码';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.bill_amount IS '调整金额';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.bill_date IS '调整时间（Unix时间戳/秒）';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.bill_status_name IS '单据状态';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.voucher_status_name IS '记账状态';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.builder_name IS '制单人';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.builder_id IS '制单人ID';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.stock_name IS '入库仓库';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.source_bill_no IS '来源单据编码';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.ud_97306_project_name IS '项目名称';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.ud_97306_xiangmu_id IS '项目核算编码';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.ud_97306_account_name IS '辅助核算科目';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.note IS '备注';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.print_count IS '打印次数';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.bill_status IS '状态码';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.company_id IS '公司ID';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.data_id IS '数据ID';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.add_view_key IS '新增视图key';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.view_key IS '列表视图key';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.source_object_key IS '来源对象';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.source_rule_key IS '来源规则';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.detail_view_key IS '详情视图key';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.object_key IS '对象key';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.created_at IS '首次入库时间';
COMMENT ON COLUMN erp_stock_in_cost_adjustment.updated_at IS '最近更新时间';

-- 按单据编码检索
CREATE INDEX IF NOT EXISTS idx_erp_stock_in_cost_adjustment_bill_no
    ON erp_stock_in_cost_adjustment (bill_no);

-- 按调整时间检索
CREATE INDEX IF NOT EXISTS idx_erp_stock_in_cost_adjustment_bill_date
    ON erp_stock_in_cost_adjustment (bill_date);
