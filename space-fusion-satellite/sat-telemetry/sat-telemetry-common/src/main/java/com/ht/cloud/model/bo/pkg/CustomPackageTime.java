package com.ht.cloud.model.bo.pkg;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomPackageTime {

    /**
     * 秒值下标
     */
    private Integer secOffset;

    /**
     * 秒值长度
     */
    private Integer secLength;

    /**
     * 毫秒值下标，为-1时，取0
     */
    private Integer msOffset;

    /**
     * 毫秒值长度
     */
    private Integer msLength;

    /**
     * 毫秒值系数
     */
    private Double msRatio = 1.0;


}
