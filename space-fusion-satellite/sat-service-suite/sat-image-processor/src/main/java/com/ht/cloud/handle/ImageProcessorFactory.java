package com.ht.cloud.handle;

import com.ht.cloud.model.bo.DataTransFileInfo;
import com.ht.cloud.model.entity.BSatellite;

public class ImageProcessorFactory {

    public static ImageProcessor getImageProcessorUtil(BSatellite satellite, DataTransFileInfo fileInfo) {
        switch (satellite.getEnName()) {
            case "XMU1":
                return new XmuImageProcessorFIle(satellite, fileInfo);
            case "MD1":
                return new MD1ImageProcessor(satellite, fileInfo);
//            case "HN01":
//                return new Hn01ImageProcessor(satellite, fileInfo);
//            case "HN02":
//                return new Hn02ImageProcessor(satellite, fileInfo);
            default:
                break;
        }
        return null;
    }
}
