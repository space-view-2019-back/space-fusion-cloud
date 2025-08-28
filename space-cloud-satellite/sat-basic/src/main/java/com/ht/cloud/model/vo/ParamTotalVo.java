package com.ht.cloud.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ParamTotalVo {

    /**
     * 正常
     */
    private Integer normalCount;

    /**
     * 警告
     */
    private Integer warningCount;

    /**
     * 异常
     */
    private Integer exceptionCount;

    /**
     * 错误
     */
    private Integer errorCount;

}
