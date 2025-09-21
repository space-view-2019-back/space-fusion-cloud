package com.sf.process.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.sf.process.model.enums.ProcessBusTypeEnum;
import com.sf.process.model.enums.ProcessApprovalStatusEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 业务流程主表
 * </p>
 *
 * @author Wh
 * @since 2025-09-10
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_process_approval_record")
public class BProcessApprovalRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 业务类型 0 - 低代码业务
     */
    private ProcessBusTypeEnum busType;

    /**
     * 用户原始json
     */
    private String refInfo;

    /**
     * 关联的Flowable流程实例ID。流程启动后由Flowable生成并回填。初始可为空。
     */
    private String processInstanceId;

    /**
     * 审批状态，根据Flowable流程状态更新
     */
    private ProcessApprovalStatusEnum status;

    /**
     * 具体业务的主键id
     */
    private Long refId;

    /**
     * 创建人用户ID
     */
    private Long createBy;

    /**
     * 记录创建时间
     */
    private LocalDateTime createAt;

    /**
     * 记录最后更新时间
     */
    private LocalDateTime updateAt;

    /**
     * 最后更新人用户ID
     */
    private Long updateBy;
}
