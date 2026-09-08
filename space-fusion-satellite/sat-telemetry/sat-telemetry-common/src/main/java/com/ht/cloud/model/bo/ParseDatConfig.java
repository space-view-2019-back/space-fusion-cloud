package com.ht.cloud.model.bo;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class ParseDatConfig {

    /**
     * 卫星id
     */
    private Long satelliteId;

    /**
     * OBS桶名称（用于OBS回放）
     */
    @NotNull
    private String bucketName;

    /**
     * OBS文件路径（用于OBS回放）
     */
    @NotNull
    private String obsFilePath;


    /**
     * 1 调用图像解析
     */
    private Integer handleType;

}
