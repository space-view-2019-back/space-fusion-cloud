package com.ht.cloud.model.dto.formation;

import cn.hutool.core.annotation.Alias;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.core.utils.ExcelUtils;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.time.LocalDateTime;
import java.util.List;


@Data
@NoArgsConstructor
public class SatelliteGnssData {

    /**
     * 微厘时初始历元 | 输入 | SatT0 | 北京时间
     * 记录 GNSS 测量的时间戳
     */
    @Alias("Time (LCLG)")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    protected LocalDateTime time;

    /**
     * GNSS测量位置x | 输入 | rx | 单位: m
     */
    @Alias("x (m)")
    protected double rx;

    /**
     * GNSS测量位置y | 输入 | ry | 单位: m
     */
    @Alias("y (m)")
    protected double ry;

    /**
     * GNSS测量位置z | 输入 | rz | 单位: m
     */
    @Alias("z (m)")
    protected double rz;

    /**
     * GNSS测量速度x | 输入 | vx | 单位: m/s
     */
    @Alias("vx (m/sec)")
    protected double vx;

    /**
     * GNSS测量速度y | 输入 | vy | 单位: m/s
     */
    @Alias("vy (m/sec)")
    protected double vy;

    /**
     * GNSS测量速度z | 输入 | vz | 单位: m/s
     */
    @Alias("vz (m/sec)")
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

    public SatelliteGnssData(LocalDateTime time) {
        this.time = time;
    }

    // 按照您要求的特定格式输出文本行
    public String toCustomFormat() {
        return String.format("%-24s %-14.3f %-14.3f %-14.3f %-12.6f %-12.6f %-12.6f",
                getTimeFmt(), rx, ry, rz, vx, vy, vz);
    }


    public String getTimeFmt() {
        return getTimeFmt(time);
    }

    public String getTimeFmt(LocalDateTime dateTime) {
        return LocalDateTimeUtil.format(dateTime, "yyyy-MM-dd'T'HH:mm:ss.SSSS");
    }


    public static void main(String[] args) throws FileNotFoundException {

        List<SatelliteGnssData> importPlanTestDtos =
                ExcelUtils.readerSheetData(new FileInputStream("D:\\运维工具\\微厘-GNSS测试数据及说明\\" +
                        "C202-GNSS-20260402.xlsx"), SatelliteGnssData.class);

        for (SatelliteGnssData importPlanTestDto : importPlanTestDtos) {
            System.out.println(importPlanTestDto.toCustomFormat());
        }

    }
}
