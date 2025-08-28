package com.ht.cloud.model.vo.provider;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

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

public class BProviderFrameConfig {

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

}
