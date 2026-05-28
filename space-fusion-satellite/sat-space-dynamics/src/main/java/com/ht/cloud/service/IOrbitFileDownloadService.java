package com.ht.cloud.service;

import com.ht.cloud.model.bo.formation.OrbitControlPlanConfig;
import com.ht.cloud.model.bo.formation.OrbitalFormationParamCfg;
import com.ht.cloud.model.bo.formation.OrbitDownloadTaskBO;
import com.ht.cloud.model.dto.formation.BatchOrbitDownloadDTO;
import com.ht.cloud.model.entity.BAlnesOrbitCtl;

import java.io.File;
import java.util.List;

/**
 * 轨控文件下载服务：
 * <ul>
 *   <li>提供单文件生成方法，供 Controller 复用（不影响原有单条下载逻辑）</li>
 *   <li>支持批量下载任务的提交、查询，任务通过 Redis 队列异步生成 zip 后上传 OBS</li>
 * </ul>
 */
public interface IOrbitFileDownloadService {

    /**
     * 生成星历 txt 文件，写入 outDir，返回生成的文件
     */
    File generateOrbitTxtFile(BAlnesOrbitCtl alnesOrbitCtl, OrbitControlPlanConfig planConfig,
                              boolean forecastData, String outDir);

    /**
     * 生成轨控报送 Excel 文件，写入 outDir，返回生成的文件
     */
    File generateOrbitListenExcelFile(BAlnesOrbitCtl alnesOrbitCtl, boolean forecastData, String outDir);

    /**
     * 生成轨控计划 txt 文件，写入 outDir，返回生成的文件
     */
    File generateCtlFile(BAlnesOrbitCtl alnesOrbitCtl, OrbitControlPlanConfig planConfig,
                         OrbitalFormationParamCfg formationParamCfg, boolean forecastData, String outDir);

    /**
     * 提交批量下载任务，将任务写入 Redis，返回 taskId
     */
    String submitBatchDownload(BatchOrbitDownloadDTO dto);

    /**
     * 查询所有有效（7 天内）批量下载任务列表
     */
    List<OrbitDownloadTaskBO> getBatchDownloadList();
}
