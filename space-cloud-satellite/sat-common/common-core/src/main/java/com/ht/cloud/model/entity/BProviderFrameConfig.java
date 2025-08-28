package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.*;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2021-05-24
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BProviderFrameConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 供应商id
     */
    private Long providerId;

    /**
     * 字段名称
     */
    private String name;

    /**
     * 字段偏移量
     */
    private Integer codeOffset;

    /**
     * 字段长度
     */
    private Integer codeLength;

    /**
     * 处理方式类型
     */
    private Integer handleType;

    /**
     * 处理方式内容
     */
    private String handleDetail;

    /**
     * 排序
     */
    private Integer sort;

}
