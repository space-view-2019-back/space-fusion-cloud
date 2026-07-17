package com.ht.cloud.model.dto.orekitCalc;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 查询指定时刻 J2000 坐标系太阳方向矢量的请求DTO
 * <p>
 * time 为卫星星上时间（UTC+8），由 sat-space-dynamics 的 Orekit 计算返回
 * 地球到太阳在 EME2000（J2000）坐标系下的归一化单位方向矢量。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SunVectorJ2000DTO {

    /**
     * 卫星星上时间（UTC+8）
     */
    private LocalDateTime time;
}
