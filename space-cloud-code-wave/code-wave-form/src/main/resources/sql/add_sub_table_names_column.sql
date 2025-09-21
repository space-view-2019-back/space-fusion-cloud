-- 为dynamic_form_metadata表添加sub_table_names字段
-- 用于存储子表名称列表（JSON数组格式）

-- 添加字段
ALTER TABLE dynamic_form_metadata 
ADD COLUMN IF NOT EXISTS sub_table_names TEXT;

-- 添加字段注释
COMMENT ON COLUMN dynamic_form_metadata.sub_table_names IS '子表名称列表（JSON数组格式）';

-- 为现有数据设置默认值（空数组）
UPDATE dynamic_form_metadata 
SET sub_table_names = '[]' 
WHERE sub_table_names IS NULL;

-- 创建索引（可选，用于子表名称查询优化）
CREATE INDEX IF NOT EXISTS idx_dynamic_form_metadata_sub_table_names 
ON dynamic_form_metadata USING GIN ((sub_table_names::jsonb));
