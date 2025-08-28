package com.ht.cloud.model.bo.watch;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Arrays;
import java.util.List;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlanParamData implements Serializable {

    /* 缩写，减少传输大小 */
    /**
     * 时间
     */
    private String t;

    /**
     * 参数数据
     */
    private double d;

    /**
     * 0 错误
     * 1 正确
     */
    private int f;

    public List<Object> transCurveData() {
        return Arrays.asList(t, d);
    }

    public PlanParamData(String t) {
        this.t = t;
        this.f = 1;
    }

    public void error() {
        this.f = 0;
    }
}
