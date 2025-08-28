package com.ht.cloud.util;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.opencv.core.DMatch;
import org.opencv.core.Mat;
import org.opencv.core.Point;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class KpsDetailInfo {

    private List<Point> srcPointList = new ArrayList<>();

    private List<Point> tarPointList = new ArrayList<>();

    private List<DMatch> goodMatchesList = new ArrayList<>();
    ;

    private Mat img3;

}
