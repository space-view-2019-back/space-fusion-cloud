package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author wang
 * @since 2023-03-28
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class RParamConditionPermission implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long paramConditionId;

    private Long permissionId;

    public RParamConditionPermission(Long paramConditionId, Long permissionId) {
        this.paramConditionId = paramConditionId;
        this.permissionId = permissionId;
    }
}
