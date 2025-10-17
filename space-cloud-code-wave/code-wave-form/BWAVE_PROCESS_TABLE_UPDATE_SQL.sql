-- 更新 b_wave_process_node 表，添加 apply_type 字段
-- 用于标识审批方式：0-与签, 1-或签, 2-抄送节点, 3-依次审批

-- 添加 apply_type 字段
ALTER TABLE b_wave_process_node ADD COLUMN apply_type int4;

-- 添加字段注释
COMMENT ON COLUMN b_wave_process_node.apply_type IS '审批方式类型：0-与签, 1-或签, 2-抄送节点, 3-依次审批';

-- 为 apply_type 字段创建索引（可选）
CREATE INDEX idx_b_wave_process_node_apply_type ON b_wave_process_node(apply_type);

-- 为 apply_type 和 sequence 组合创建索引（用于查询同一序号的节点）
CREATE INDEX idx_b_wave_process_node_sequence_apply_type ON b_wave_process_node(process_id, sequence, apply_type);
