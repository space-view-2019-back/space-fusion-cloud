package com.ht.cloud.model.dto.formation;

import cn.hutool.core.date.LocalDateTimeUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


@Data
@NoArgsConstructor
public class SatelliteGnssData {

    /**
     * 微厘时初始历元 | 输入 | SatT0 | UTC
     * 记录 GNSS 测量的时间戳
     */
    protected LocalDateTime time;

    /**
     * GNSS测量位置x | 输入 | rx | 单位: m
     */
    protected double rx;

    /**
     * GNSS测量位置y | 输入 | ry | 单位: m
     */
    protected double ry;

    /**
     * GNSS测量位置z | 输入 | rz | 单位: m
     */
    protected double rz;

    /**
     * GNSS测量速度x | 输入 | vx | 单位: m/s
     */
    protected double vx;

    /**
     * GNSS测量速度y | 输入 | vy | 单位: m/s
     */
    protected double vy;

    /**
     * GNSS测量速度z | 输入 | vz | 单位: m/s
     */
    protected double vz;

    // 构造函数
    public SatelliteGnssData(LocalDateTime time, double rx, double ry, double rz, double vx, double vy, double vz) {
        this.time = time;
        this.rx = rx;
        this.ry = ry;
        this.rz = rz;
        this.vx = vx;
        this.vy = vy;
        this.vz = vz;
    }

    // 按照您要求的特定格式输出文本行
    public String toCustomFormat() {
        return String.format("%-24s %-14.3f %-14.3f %-14.3f %-12.6f %-12.6f %-12.6f",
                getTimeFmt(), rx, ry, rz, vx, vy, vz);
    }


    public String getTimeFmt() {
        return LocalDateTimeUtil.format(time, "yyyy-MM-dd HH:mm:ss.SSSS");
    }
}
