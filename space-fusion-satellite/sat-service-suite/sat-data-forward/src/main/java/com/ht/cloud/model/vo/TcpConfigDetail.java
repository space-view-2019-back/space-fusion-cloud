package com.ht.cloud.model.vo;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TcpConfigDetail {
    /**
     * 名称
     */
    private String name;

    /**
     * DFH卫星标识（3字节）
     */
    private String satCode;

    /**
     * 地面站指定的卫星（小端）
     */
    private String catalogNumber;

    /**
     * 是否推送延迟
     */
    private boolean pushDelay;
}
