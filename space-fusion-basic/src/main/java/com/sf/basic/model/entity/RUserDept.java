package com.sf.basic.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;

import lombok.*;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-08-14
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("r_user_dept")
public class RUserDept implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 雪花ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 雪花ID
     */
    private Long deptId;

    private Boolean custom;

    public RUserDept(Long userId, Long deptId) {
        this.userId = userId;
        this.deptId = deptId;
        this.custom = false;
    }

    public RUserDept(Long userId, Long deptId, Boolean custom) {
        this.userId = userId;
        this.deptId = deptId;
        this.custom = custom;
    }

}
