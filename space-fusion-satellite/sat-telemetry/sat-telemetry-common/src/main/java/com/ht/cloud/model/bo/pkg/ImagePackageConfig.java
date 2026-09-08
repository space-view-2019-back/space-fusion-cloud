package com.ht.cloud.model.bo.pkg;

import com.ht.cloud.model.entity.BPackage;
import com.sf.core.utils.JacksonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImagePackageConfig {

    /**
     * 包标识
     */
    private String pkgFLag;

    /**
     * 图像ID
     */
    private String imageId;

    /**
     * 图像包计数
     */
    private String imageCount;

    /**
     * 图像总包数
     */
    private String imageCountTotal;

    /**
     * 图像包数据
     */
    private String imageData;

    /**
     * 包信息，自动读取
     */
    private BPackage packageInfo;

    public ImagePackageConfig(String pkgFLag, String imageId, String imageCount, String imageCountTotal, String imageData) {
        this.pkgFLag = pkgFLag;
        this.imageId = imageId;
        this.imageCount = imageCount;
        this.imageCountTotal = imageCountTotal;
        this.imageData = imageData;
    }

    public static void main(String[] args) {

        System.out.println(  JacksonUtil.toJsonString(List.of(
                new ImagePackageConfig("1F","MG1003","MG1004","MG1005","MG1006"),
                new ImagePackageConfig("2F","MG2003","MG2004","MG2005","MG2006")
                )
        ));

    }
}
