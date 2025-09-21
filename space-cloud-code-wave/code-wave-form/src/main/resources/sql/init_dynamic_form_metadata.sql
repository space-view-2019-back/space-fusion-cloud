-- 动态表单元数据表
-- 用于存储动态表单的设计配置和元信息

CREATE TABLE IF NOT EXISTS dynamic_form_metadata (
     id BIGINT PRIMARY KEY,
     form_name VARCHAR(255) NOT NULL,
    form_config TEXT NOT NULL,
    main_table_name VARCHAR(255) NOT NULL,
    sub_table_names TEXT,
    form_description TEXT,
    form_status INTEGER DEFAULT 0,
    create_by VARCHAR(32),
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_by VARCHAR(32),
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    del_flag INTEGER DEFAULT 0
    );

-- 单独添加列注释
COMMENT ON COLUMN dynamic_form_metadata.id IS '主键ID';
COMMENT ON COLUMN dynamic_form_metadata.form_name IS '表单名称';
COMMENT ON COLUMN dynamic_form_metadata.form_config IS '表单配置JSON，存储控件配置信息';
COMMENT ON COLUMN dynamic_form_metadata.main_table_name IS '动态生成的主表名称';
COMMENT ON COLUMN dynamic_form_metadata.sub_table_names IS '子表名称列表（JSON数组格式）';
COMMENT ON COLUMN dynamic_form_metadata.form_description IS '表单描述';
COMMENT ON COLUMN dynamic_form_metadata.form_status IS '表单状态：0-草稿, 1-已发布, 2-已禁用';
COMMENT ON COLUMN dynamic_form_metadata.create_by IS '创建人ID';
COMMENT ON COLUMN dynamic_form_metadata.create_time IS '创建时间';
COMMENT ON COLUMN dynamic_form_metadata.update_by IS '更新人ID';
COMMENT ON COLUMN dynamic_form_metadata.update_time IS '更新时间';
COMMENT ON COLUMN dynamic_form_metadata.del_flag IS '删除标记：0-正常, 1-已删除';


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