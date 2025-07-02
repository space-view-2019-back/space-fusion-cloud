package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;

import com.sf.core.model.enums.DataAuthEnum;
import lombok.*;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-06-27
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@TableName("r_data_auth")
public class RDataAuth implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 雪花ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 数据类型
     */
    private DataAuthEnum dataType;

    /**
     * 数据ID
     */
    private Long refId;

    /**
     * 授权ID
     */
    private Long assignId;

    /**
     * 是否为用户
     */
    private boolean userFlag;

    public RDataAuth(DataAuthEnum dataType, Long refId, Long assignId, boolean userFlag) {
        this.dataType = dataType;
        this.refId = refId;
        this.assignId = assignId;
        this.userFlag = userFlag;
    }
}
