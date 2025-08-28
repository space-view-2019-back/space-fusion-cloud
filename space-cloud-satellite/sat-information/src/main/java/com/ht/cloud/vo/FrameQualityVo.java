package com.ht.cloud.vo;

import com.sf.core.utils.JacksonUtil;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;


@Data
public class FrameQualityVo {

    /**
     * 时间轴
     */
    private List<String> timeList = new ArrayList<>();

    /**
     * 正确帧统计
     */
    private List<Integer> rightList = new ArrayList<>();

    /**
     * 空帧统计
     */
    private List<Integer> emptyList = new ArrayList<>();


    private List<FrameQualityTagVo> tags = new ArrayList<>();

    public String toJson() {
        return JacksonUtil.toJsonString(this);
    }
}
