package com.sf.basic.model.entity;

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
 * 用户角色关联表
 * </p>
 *
 * @author Wh
 * @since 2025-09-16
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("r_user_role")
public class RUserRole implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-雪花算法
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户ID，对应s_user表
     */
    private Long userId;

    /**
     * 角色ID，对应d_role表
     */
    private Long roleId;

    /**
     * 钉钉用户ID
     */
    private String dingUserId;

    /**
     * 钉钉角色ID
     */
    private String dingRoleId;

    /**
     * 分配时间
     */
    private LocalDateTime assignedAt;

    /**
     * 分配人
     */
    private Long assignedBy;

    /**
     * 同步时间
     */
    private LocalDateTime syncTime;

    /**
     * 状态 0-禁用 1-启用
     */
    private Integer status;
}
