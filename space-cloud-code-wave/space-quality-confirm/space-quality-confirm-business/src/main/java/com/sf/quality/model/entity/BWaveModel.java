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
 * 型号主表，存储卫星等型号信息
 * </p>
 *
 * @author Wh
 * @since 2025-10-24
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_wave_model")
public class BWaveModel implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 型号编码，唯一标识
     */
    private String modelCode;

    /**
     * 型号名称
     */
    private String modelName;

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
