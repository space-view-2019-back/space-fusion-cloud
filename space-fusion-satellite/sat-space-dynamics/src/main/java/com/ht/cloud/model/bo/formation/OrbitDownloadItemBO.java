package com.ht.cloud.model.bo.formation;

import com.ht.cloud.model.enums.OrbitDownloadTypeEnum;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 批量下载中单条数据项
 */
@Data
public class OrbitDownloadItemBO {

    /** 轨控计划数据 ID */
    @NotNull
    private Long dataId;

    /** 是否使用预报周期数据（true → 预报周期内文件夹；false → 首批轨控文件夹） */
    private boolean forecastData;

    /** 需要下载的文件类型 */
    @NotEmpty
    private List<OrbitDownloadTypeEnum> types;
}
