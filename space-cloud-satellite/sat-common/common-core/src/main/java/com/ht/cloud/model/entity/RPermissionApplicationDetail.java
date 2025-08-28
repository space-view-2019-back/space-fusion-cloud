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
 * @author wh
 * @since 2022-06-10
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class RPermissionApplicationDetail implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 权限申请表id，对应b_permission_application
     */
    private Long permissionApplicationId;

    /**
     * 申请资源id
     */
    private Long resourceId;

    /**
     * 审批状态，true-通过 false-拒绝
     */
    private Boolean status;

    /**
     * 卫星id
     */
    private Long satelliteId;

    /**
     * 是否为自定义参数
     */
    private boolean customized;
}
