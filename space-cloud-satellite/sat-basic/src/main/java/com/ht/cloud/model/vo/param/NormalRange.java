package com.ht.cloud.model.vo.param;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.Objects;

@Data
public class NormalRange {

    /**
     * 下界
     */
    @JsonProperty("lower_bound")
    private double lowerBound;

    /**
     * 上界
     */
    @JsonProperty("upper_bound")
    private double upperBound;

    /**
     * 算法名称
     */
    @JsonProperty("algorithm_name")
    private String algorithmName;

    /**
     * 数据点数量
     */
    @JsonProperty("data_points_count")
    private int dataPointsCount;

    /**
     * 附加信息
     */
    @JsonProperty("additional_info")
    private Object additionalInfo;


    public boolean equals(NormalRange that) {
        if (this == that) return true;
        if (that == null || getClass() != that.getClass()) return false;
        return Double.compare(lowerBound, that.lowerBound) == 0 && Double.compare(upperBound, that.upperBound) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(lowerBound, upperBound);
    }

    public boolean isException() {
        return Double.compare(lowerBound, upperBound) == 0;
    }
}
