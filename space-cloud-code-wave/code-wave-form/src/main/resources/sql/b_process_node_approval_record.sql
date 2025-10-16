-- 流程节点审批记录表
-- 用于记录每个BPMN节点的审批状态（同意/拒绝）
CREATE TABLE b_process_node_approval_record (
    id BIGSERIAL PRIMARY KEY,
    process_instance_id VARCHAR(64) NOT NULL,
    bpmn_node_id VARCHAR(128) NOT NULL,
    ding_talk_node_id VARCHAR(64),
    node_name VARCHAR(255) NOT NULL,
    node_type VARCHAR(50) NOT NULL,
    approval_status VARCHAR(20) NOT NULL,
    approver_id VARCHAR(64),
    approver_name VARCHAR(100),
    approval_time TIMESTAMP,
    approval_comment TEXT,
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    create_by VARCHAR(64),
    update_by VARCHAR(64),
    deleted INTEGER NOT NULL DEFAULT 0
);

-- 创建唯一索引（确保同一流程实例的同一节点只有一条有效记录）
CREATE UNIQUE INDEX uk_process_node ON b_process_node_approval_record (process_instance_id, bpmn_node_id, deleted) WHERE deleted = 0;

-- 创建其他索引
CREATE INDEX idx_process_instance ON b_process_node_approval_record (process_instance_id);
CREATE INDEX idx_bpmn_node ON b_process_node_approval_record (bpmn_node_id);
CREATE INDEX idx_approval_status ON b_process_node_approval_record (approval_status);
CREATE INDEX idx_approval_time ON b_process_node_approval_record (approval_time);

-- 添加表注释
COMMENT ON TABLE b_process_node_approval_record IS '流程节点审批记录表';
COMMENT ON COLUMN b_process_node_approval_record.id IS '主键ID';
COMMENT ON COLUMN b_process_node_approval_record.process_instance_id IS '流程实例ID';
COMMENT ON COLUMN b_process_node_approval_record.bpmn_node_id IS 'BPMN节点ID';
COMMENT ON COLUMN b_process_node_approval_record.ding_talk_node_id IS '钉钉节点ID';
COMMENT ON COLUMN b_process_node_approval_record.node_name IS '节点名称';
COMMENT ON COLUMN b_process_node_approval_record.node_type IS '节点类型(USER_TASK, SERVICE_TASK等)';
COMMENT ON COLUMN b_process_node_approval_record.approval_status IS '审批状态(APPROVED, REJECTED, PENDING)';
COMMENT ON COLUMN b_process_node_approval_record.approver_id IS '审批人ID';
COMMENT ON COLUMN b_process_node_approval_record.approver_name IS '审批人姓名';
COMMENT ON COLUMN b_process_node_approval_record.approval_time IS '审批时间';
COMMENT ON COLUMN b_process_node_approval_record.approval_comment IS '审批意见';
COMMENT ON COLUMN b_process_node_approval_record.create_time IS '创建时间';
COMMENT ON COLUMN b_process_node_approval_record.update_time IS '更新时间';
COMMENT ON COLUMN b_process_node_approval_record.create_by IS '创建人';
COMMENT ON COLUMN b_process_node_approval_record.update_by IS '更新人';
COMMENT ON COLUMN b_process_node_approval_record.deleted IS '是否删除(0:未删除,1:已删除)';
