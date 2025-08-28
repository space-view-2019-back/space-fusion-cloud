package com.ht.cloud.czml.data;

import cesiumlanguagewriter.Cartesian;
import cesiumlanguagewriter.JulianDate;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2024-02-11
 **/
@Data
@NoArgsConstructor
public class CartesianTimeList {
    private List<Cartesian> positions;
    private List<JulianDate> times;
}
