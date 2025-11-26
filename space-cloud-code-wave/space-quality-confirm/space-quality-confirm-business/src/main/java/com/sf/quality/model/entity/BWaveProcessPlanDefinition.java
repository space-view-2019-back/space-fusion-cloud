package com.sf.quality.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-10-28
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_wave_process_plan_definition")
public class BWaveProcessPlanDefinition implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 流程策划名称
     */
    private String name;

    /**
     * 描述（可选）
     */
    private String description;

    private LocalDateTime createAt;

    private Long createBy;

    private LocalDateTime updateAt;

    private Long updateBy;

    /**
     * 型号id
     */
    private Long modelId;
}
