package com.ht.cloud.model.dto.gps;

import lombok.Data;

/**
 * 位置附加信息项（JT/T 808 表19、表20）
 * 
 * 附加信息是动态长度的，每个附加信息项由ID+长度+内容组成
 * 不适合用固定偏移量注解，需要循环解析
 * 
 * @author GPS解析系统
 */
@Data
public class AdditionalInfo {
    
    /**
     * 附加信息ID (BYTE)
     * 取值范围: 1~255
     * 
     * 常见ID：
     * - 0x01: 里程
     * - 0x02: 油量
     * - 0x30: 网络信号强度
     * - 0x31: GNSS定位卫星数
     * - 0xEB: BSJ扩展数据
     */
    private int id;
    
    /**
     * 附加信息长度 (BYTE)
     * 表示附加信息内容的字节数
     */
    private int length;
    
    /**
     * 附加信息内容 (BYTE[n])
     * 具体内容根据ID不同而不同，参见表20
     */
    private byte[] content;
    
    /**
     * 描述信息（解析后的说明）
     * 例如："里程: 123.4 km"
     */
    private String description;
    
    /**
     * 解析后的值（如果适用）
     * 例如：里程值 123.4
     */
    private Object parsedValue;
}

