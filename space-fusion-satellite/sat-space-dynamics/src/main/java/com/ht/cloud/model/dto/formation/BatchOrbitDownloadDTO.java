package com.ht.cloud.model.dto.formation;

import com.ht.cloud.model.bo.formation.OrbitDownloadItemBO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 批量下载轨控文件请求 DTO
 */
@Data
public class BatchOrbitDownloadDTO {

    /**
     * 下载项列表（支持同一行多文件类型 + 多行数据混合提交）
     */
    @NotEmpty
    @Valid
    private List<OrbitDownloadItemBO> items;
}
