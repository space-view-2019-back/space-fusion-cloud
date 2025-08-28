package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.StrUtil;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * <p>
 * 表示TLE数据的实体类
 * </p>
 *
 * @author JiachengLai
 * @since 2020-11-26
 */
@Data
@Accessors(chain = true)
@NoArgsConstructor
public class BTle implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * TLE名称
     */
    private String name;

    /**
     * 两行数第一行
     */
    private String tleLine1;

    /**
     * 两行数第二行
     */
    private String tleLine2;

    /**
     * 两行数获取时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime insertTime;

    /**
     * 两行数星历时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime tleTime;

    /**
     * b_satellite表id
     */
    private Long satelliteId;

    /**
     * 是否通过校验
     */
    @TableField(exist = false)
    private Boolean valid;

    /**
     * 数据来源
     */
    @TableField(exist = false)
    private String source;

    /**
     * 构造函数，初始化 TLE 数据并进行校验
     *
     * @param tleLine1 TLE 的第一行数据
     * @param tleLine2 TLE 的第二行数据
     */
    public BTle(String tleLine1, String tleLine2) {
        this.tleLine1 = tleLine1;
        this.tleLine2 = tleLine2;
        this.valid = tleLine1.length() == 69 && validateChecksum(tleLine1) && tleLine2.length() == 69 && validateChecksum(tleLine2);
    }

    /**
     * 设置 TLE 第一行数据，并更新校验结果
     *
     * @param tleLine1 TLE 的第一行数据
     * @return 当前对象实例
     */
    public BTle setTleLine1(String tleLine1) {
        this.tleLine1 = tleLine1;
        if (StrUtil.isNotEmpty(this.tleLine1) && StrUtil.isNotEmpty(this.tleLine2)) {
            this.valid = tleLine1.length() == 69 && validateChecksum(tleLine1) && tleLine2.length() == 69 && validateChecksum(tleLine2);
        }
        return this;
    }

    /**
     * 设置 TLE 第二行数据，并更新校验结果
     *
     * @param tleLine2 TLE 的第二行数据
     * @return 当前对象实例
     */
    public BTle setTleLine2(String tleLine2) {
        this.tleLine2 = tleLine2;
        if (StrUtil.isNotEmpty(this.tleLine1) && StrUtil.isNotEmpty(this.tleLine2)) {
            this.valid = tleLine1.length() == 69 && validateChecksum(tleLine1) && tleLine2.length() == 69 && validateChecksum(tleLine2);
        }
        return this;
    }

    /**
     * 判断两个 BTle 对象是否相等
     *
     * @param o 待比较的对象
     * @return 是否相等
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        BTle bTle = (BTle) o;

        /* 使用 Duration <2 来避免毫秒值格式化后差异 */
        return Math.abs(Duration.between(tleTime, bTle.tleTime).getSeconds()) < 2 &&
                Objects.equals(satelliteId, bTle.satelliteId);
    }

    /**
     * 计算对象的哈希码
     *
     * @return 哈希码
     */
    @Override
    public int hashCode() {
        return Objects.hash(DateUtil.formatByDefault(tleTime), satelliteId);
    }

    /**
     * 获取轨道周期（单位：纳秒）
     *
     * @return 轨道周期
     */
    public Long getOrbitalPeriod() {
        String periodNumPerDay = StrUtil.deleteWhitespace(tleLine2.substring(52, 63));

        /* 一天拥有的纳秒数 */
        long nanoSecondsPerDay = 24 * 3600L * 1000 * 1000000L;

        /* 计算轨道周期 */
        return (long) (nanoSecondsPerDay / Double.parseDouble(periodNumPerDay));
    }

    /**
     * 获取累计轨道周期
     *
     * @return 累计轨道周期
     */
    public Integer getTotalOrbitalPeriod() {
        String totalPeriodNum = StrUtil.deleteWhitespace(tleLine2.substring(63, 68));
        return Integer.parseInt(totalPeriodNum);
    }

    /**
     * 校验单行 TLE 的校验和
     *
     * @param tleLine 单行 TLE 数据
     * @return 校验是否通过
     */
    private boolean validateChecksum(String tleLine) {
        int checksum = 0;
        for (int i = 0; i < 68; i++) {
            char c = tleLine.charAt(i);
            if (Character.isDigit(c)) {
                checksum += c - '0';
            } else if (c == '-') {
                checksum += 1;
            }
        }
        int expectedChecksum = checksum % 10;
        int actualChecksum = tleLine.charAt(68) - '0';
        return expectedChecksum == actualChecksum;
    }

}
