package com.ht.cloud.model.entity;

import com.sf.core.utils.StrUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author wang
 * @since 2023-03-13
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BInstructionGroup implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    private Long id;

    /**
     * 代号
     */
    private String code;

    /**
     * 名称
     */
    private String name;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 描述
     */
    private String description;

    /**
     * 创建人
     */
    private Long createUserId;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新人
     */
    private Long updateUserId;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    public String showCode() {
        if (StrUtil.isEmpty(name)) {
            return code;
        }
        return code + "_" + name;
    }
}
