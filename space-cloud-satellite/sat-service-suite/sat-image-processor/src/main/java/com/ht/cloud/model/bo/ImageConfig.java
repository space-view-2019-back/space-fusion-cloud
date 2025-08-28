package com.ht.cloud.model.bo;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ImageConfig {

    /**
     * 宽
     */
    private Integer width;

    /**
     * 高
     */
    private Integer height;

    /**
     * 重复高度
     */
    private Integer repeatHeight = 0;

    /**
     * 宽
     */
    private Integer sWidth;

    /**
     * 高
     */
    private Integer sHeight;

    /**
     * 重复高度
     */
    private Integer sRepeatHeight = 0;


    /**
     * 输出路径
     */
    private String outPath;

    /**
     * 文件夹格式
     */
    private String fileNameFormat;

    /**
     * tiff名格式
     */
    private String tiffNameFormat;

}
