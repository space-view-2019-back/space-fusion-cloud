package com.wfms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2024-02-27
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class RWorkTypeConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    protected Long id;

    /**
     * 工作类型ID
     */
    private Long workId;

    /**
     * 用户ID
     */
    private Long userId;

    public RWorkTypeConfig(Long workId, Long userId) {
        this.workId = workId;
        this.userId = userId;
    }
}
