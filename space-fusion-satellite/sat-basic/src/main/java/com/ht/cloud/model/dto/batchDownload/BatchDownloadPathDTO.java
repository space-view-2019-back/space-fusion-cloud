package com.ht.cloud.model.dto.batchDownload;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "批量下载路径配置项")
public class BatchDownloadPathDTO {
    /**
     * 名称
     */
    @Schema(description = "下载路径名称")
    private String name;

    /**
     * 路径
     */
    @Schema(description = "下载路径地址")
    private String path;
}
