package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author chenpeihua
 * @since 2025-03-26
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("d_custom_dict")
public class DCustomDict implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 字典名称
     */
    private String name;

    /**
     * 字典标签
     */
    private String label;

    /**
     * 字典值
     */
    private String value;

}
