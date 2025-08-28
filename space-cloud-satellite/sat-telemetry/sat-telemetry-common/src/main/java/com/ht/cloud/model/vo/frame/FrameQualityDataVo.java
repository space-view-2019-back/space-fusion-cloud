package com.ht.cloud.model.vo.frame;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;


@Data
public class FrameQualityDataVo {

    private List<String> timeList = new ArrayList<>();
    private List<Integer> rightCountList = new ArrayList<>();
    private List<Integer> wrongCountList = new ArrayList<>();
    private List<Integer> emptyCountList = new ArrayList<>();

}
