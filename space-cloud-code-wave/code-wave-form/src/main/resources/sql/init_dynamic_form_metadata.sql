-- 动态表单元数据表
-- 用于存储动态表单的设计配置和元信息

CREATE TABLE IF NOT EXISTS dynamic_form_metadata (
    id VARCHAR(32) PRIMARY KEY COMMENT '主键ID',
    form_name VARCHAR(255) NOT NULL COMMENT '表单名称',
    form_config TEXT NOT NULL COMMENT '表单配置JSON，存储控件配置信息',
    main_table_name VARCHAR(255) NOT NULL COMMENT '动态生成的主表名称',
    form_description TEXT COMMENT '表单描述',
    form_status INTEGER DEFAULT 0 COMMENT '表单状态：0-草稿, 1-已发布, 2-已禁用',
    create_by VARCHAR(32) COMMENT '创建人ID',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(32) COMMENT '更新人ID',
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
    del_flag INTEGER DEFAULT 0 COMMENT '删除标记：0-正常, 1-已删除'
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_dynamic_form_metadata_form_name ON dynamic_form_metadata(form_name);
CREATE INDEX IF NOT EXISTS idx_dynamic_form_metadata_main_table_name ON dynamic_form_metadata(main_table_name);
CREATE INDEX IF NOT EXISTS idx_dynamic_form_metadata_form_status ON dynamic_form_metadata(form_status);
CREATE INDEX IF NOT EXISTS idx_dynamic_form_metadata_del_flag ON dynamic_form_metadata(del_flag);
CREATE INDEX IF NOT EXISTS idx_dynamic_form_metadata_create_time ON dynamic_form_metadata(create_time);

-- 添加唯一约束
CREATE UNIQUE INDEX IF NOT EXISTS uk_dynamic_form_metadata_form_name 
ON dynamic_form_metadata(form_name) WHERE del_flag = 0;

CREATE UNIQUE INDEX IF NOT EXISTS uk_dynamic_form_metadata_main_table_name 
ON dynamic_form_metadata(main_table_name) WHERE del_flag = 0;

-- 表注释
COMMENT ON TABLE dynamic_form_metadata IS '动态表单元数据表，存储表单设计配置信息'; 