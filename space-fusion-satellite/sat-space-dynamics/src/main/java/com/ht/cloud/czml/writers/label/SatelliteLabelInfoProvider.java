package com.ht.cloud.czml.writers.label;

import cesiumlanguagewriter.CesiumHorizontalOrigin;

/**
 * @program: sat-manager-cloud
 * @description: 卫星标签信息提供器。
 * @author: JiachengLai
 * @create: 2024-02-11
 **/
public class SatelliteLabelInfoProvider extends LabelInfoProvider {
    public SatelliteLabelInfoProvider() {
        this.horizontalOriginProperty = CesiumHorizontalOrigin.LEFT;
        this.outlineWidthProperty = 2.0D;
        this.textProperty = "Satellite";
        this.pixelOffsetXProperty = 15.0D;
        this.pixelOffsetYProperty = 0.0D;
    }
}
