package com.ht.cloud.controller;

import com.ht.cloud.util.ServiceUtil;
import org.gdal.gdal.gdal;
import org.opencv.core.Core;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequestMapping("/check")
@RestController
public class CheckController {

    @RequestMapping(value = "/gdal")
    public CommonResponse<Object> gdal() {
        gdal.AllRegister();
        gdal.SetConfigOption("GDAL_FILENAME_IS_UTF8", "YES");
        org.gdal.gdal.Driver oDriver = gdal.GetDriverByName("GTiff");
        if (oDriver == null) {
            return CommonResponse.error(" GTiff驱动不可用!!!");
        }
        return CommonResponse.success(" GTiff驱动可用!!!");
    }

    @RequestMapping(value = "/opencv")
    public CommonResponse<Object> opencv() {
        ServiceUtil.loadOpencv();
        try {
            return CommonResponse.success("opencv 可用!!! 当前版本: " + Core.getVersionString());
        } catch (Exception e) {
            return CommonResponse.error(" Opencv驱动不可用!!!");
        }
    }
}
