-- 创建流程配置表
CREATE TABLE IF NOT EXISTS b_process_config (
    id BIGINT PRIMARY KEY,             -- 主键ID
    bus_id BIGINT,                     -- 业务ID
    bus_type INT4,                     -- 业务类型 0-低代码业务
    process_json TEXT,                 -- 原始流程配置JSON
    converted_xml TEXT,                -- 转换后的BPMN XML
    create_by BIGINT,                  -- 创建人ID
    create_at TIMESTAMP,               -- 创建时间
    update_at TIMESTAMP,               -- 更新时间
    update_by BIGINT                   -- 更新人ID
);

-- 添加表注释
COMMENT ON TABLE b_process_config IS '流程配置表';

-- 添加字段注释
COMMENT ON COLUMN b_process_config.id IS '主键ID';
COMMENT ON COLUMN b_process_config.bus_id IS '业务ID';
COMMENT ON COLUMN b_process_config.bus_type IS '业务类型 0-低代码业务';
COMMENT ON COLUMN b_process_config.process_json IS '流程配置JSON，存储流程节点和规则等';
COMMENT ON COLUMN b_process_config.converted_xml IS '转换后的BPMN XML';
COMMENT ON COLUMN b_process_config.create_by IS '创建人用户ID';
COMMENT ON COLUMN b_process_config.create_at IS '记录创建时间';
COMMENT ON COLUMN b_process_config.update_at IS '记录最后更新时间';
COMMENT ON COLUMN b_process_config.update_by IS '最后更新人用户ID';

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_b_process_config_bus_id ON b_process_config(bus_id);
CREATE INDEX IF NOT EXISTS idx_b_process_config_bus_type ON b_process_config(bus_type);
CREATE INDEX IF NOT EXISTS idx_b_process_config_create_at ON b_process_config(create_at);
CREATE INDEX IF NOT EXISTS idx_b_process_config_create_by ON b_process_config(create_by); 