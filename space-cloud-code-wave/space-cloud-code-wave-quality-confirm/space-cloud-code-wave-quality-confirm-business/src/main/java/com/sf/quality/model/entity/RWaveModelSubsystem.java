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
 * 型号分系统关联表，记录型号包含的分系统
 * </p>
 *
 * @author Wh
 * @since 2025-10-24
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("r_wave_model_subsystem")
public class RWaveModelSubsystem implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 型号ID，关联b_wave_model.id
     */
    private Long modelId;

    /**
     * 分系统ID，关联b_wave_subsystem.id
     */
    private Long subsystemId;

    /**
     * 创建时间
     */
    private LocalDateTime createAt;

    /**
     * 更新时间
     */
    private LocalDateTime updateAt;

    /**
     * 创建人ID
     */
    private Long createBy;

    /**
     * 更新人ID
     */
    private Long updateBy;

    /**
     * 删除标志
     */
    private Boolean delFlag;
}
