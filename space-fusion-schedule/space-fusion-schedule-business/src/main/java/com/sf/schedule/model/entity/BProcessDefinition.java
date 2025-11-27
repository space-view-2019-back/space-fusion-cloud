package com.sf.schedule.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 流程定义表，存储流程的基本定义信息
 * </p>
 *
 * @author Wh
 * @since 2025-09-12
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_process_definition")
public class BProcessDefinition implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID，唯一标识每个流程定义
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 业务ID，关联具体业务实体的ID
     */
    private Long busId;

    /**
     * 业务类型，标识业务实体的类型
     */
    private Integer busType;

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

    /**
     * 是否激活，标识流程定义是否可用
     */
    private Boolean isActive;
}
