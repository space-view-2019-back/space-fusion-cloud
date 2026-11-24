-- 自定义字典增加字典值类型字段
-- type: 1-文本类型(txt) 2-下拉列表(select) 3-对象类(json)
-- 说明：历史数据统一按文本类型(1)回填

ALTER TABLE d_custom_dict ADD COLUMN IF NOT EXISTS type smallint DEFAULT 1;

COMMENT ON COLUMN d_custom_dict.type IS '字典值类型：1-文本类型 2-下拉列表 3-对象类';

UPDATE d_custom_dict SET type = 1 WHERE type IS NULL;

-- 字典标签全局唯一
CREATE UNIQUE INDEX IF NOT EXISTS uk_d_custom_dict_label ON d_custom_dict (label);
