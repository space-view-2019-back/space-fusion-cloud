package com.ht.cloud.thread;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;


@Data
@NoArgsConstructor
public class ImageData implements Serializable {

    /**
     * 图像ID
     */
    private Integer imageId;

    /**
     * 图像ID
     */
    private Integer packageId;


    /**
     * 图像ID
     */
    private Integer totalCount;

    /**
     * 图像ID
     */
    private String imageData;

    public ImageData(Integer imageId, Integer packageId, Integer totalCount) {
        this.imageId = imageId;
        this.packageId = packageId;
        this.totalCount = totalCount;
    }

    public ImageData(Integer imageId, Integer packageId) {
        this.imageId = imageId;
        this.packageId = packageId;
        this.imageData = "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF";
    }

    public String getImageKey() {
        return imageId + "_" + packageId;
    }

    public String getImageKey(Integer packageId) {
        return imageId + "_" + packageId;
    }

    public String msg() {
        return String.format("图像ID[%s],包计数【%s】", imageId, packageId);
    }
}
