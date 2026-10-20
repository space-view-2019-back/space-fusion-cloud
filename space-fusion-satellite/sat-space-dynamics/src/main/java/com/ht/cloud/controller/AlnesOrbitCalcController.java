package com.ht.cloud.controller;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.bo.formation.*;
import com.ht.cloud.model.bo.geo.StationVisibilityResult;
import com.ht.cloud.model.dto.QueryOrbitChangeDTO;
import com.ht.cloud.model.dto.QueryOrbitalCtlDTO;
import com.ht.cloud.model.dto.formation.*;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.SatelliteFormationParamTypeEnum;
import com.ht.cloud.service.*;
import com.ht.cloud.thread.AlneMeanOrbitThread;
import com.ht.cloud.utils.MeanOrbitStationVisibilityAnalysisUtil;
import com.ht.cloud.utils.OrbitControlIgnitionCalculator;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.sf.api.feign.SatBasicFeignService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.ExcelUtils;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.StrUtil;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.net.URLEncoder;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 轨控计划接口（组网）
 */
@SatPermission(apiDesc = "轨控接口")
@Slf4j
@RestController
@RequestMapping("/alnesOrbitCalc")
public class AlnesOrbitCalcController {

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    @Autowired
    private IBAlnesOrbitCtlService alnesOrbitCtlService;

    @Autowired
    private IBAlnesMeanOrbitService alnesMeanOrbitService;

    @Autowired
    private IBSatelliteFormationParamService satelliteFormationParamService;

    @Autowired
    private IOrbitFileDownloadService orbitFileDownloadService;

    @Autowired
    private IBAlnesOrbitChangeService alnesOrbitChangeService;


    /**
     * 手动计算轨控计划
     *
     * @param satelliteManualDeployDTO 轨控手动计算参数DTO
     * @return 返回计算结果
     */
    @SatPermission(apiDesc = "手动计算轨控计划")
    @PostMapping("/manualCalc")
    public CommonResponse<?> manualCalc(@RequestBody @Valid SatelliteManualDeployDTO satelliteManualDeployDTO) {
        satelliteFormationParamService.manualCalc(satelliteManualDeployDTO);
        return CommonResponse.success();
    }

    /**
     * 使用当前轨控策略
     *
     * @return 返回计算结果
     */
    @SatPermission(apiDesc = "使用当前轨控策略")
    @PostMapping("/useCtlData")
    public CommonResponse<?> useCtlData(@RequestBody @Valid UseOrbitalDataDTO useOrbitalDataDTO) {
        alnesOrbitCtlService.lambdaUpdate()
                .set(BAlnesOrbitCtl::isUseData, useOrbitalDataDTO.isUseData())
                .eq(BAlnesOrbitCtl::getId, useOrbitalDataDTO.getDataId())
                .eq(BAlnesOrbitCtl::getStatus, 1)
                .update();
        return CommonResponse.success();
    }

    @Operation(summary = "根据GNSS计算的卫星轨道平根")
    @PostMapping("/calcMeanOrbit")
    @SatPermission(apiDesc = "calcMeanOrbit")
    public CommonResponse<BAlnesMeanOrbit> calcMeanOrbit(@RequestBody @Valid CalcMeanOrbitDTO satelliteDTO) {
        return CommonResponse.success(alnesMeanOrbitService.calcMeanOrbit(satelliteDTO, satelliteFormationParamService.getGroupConfig(),false));
    }
    private final List<String> ACCESS_IMPORT_SUFFIX = StrUtil.split("xls|xlsx", "|");

    @Operation(summary = "根据GNSS文件计算的卫星轨道平根")
    @PostMapping("/calcMeanOrbitByFile")
    @SatPermission(apiDesc = "calcMeanOrbitByFile")
    public CommonResponse<BAlnesMeanOrbit> calcMeanOrbitByFile(@RequestParam Long satelliteId, @RequestParam MultipartFile file) {
        if (ObjectUtil.isEmpty(CacheManager.getSatellite(satelliteId))) {
            return CommonResponse.error("卫星标识不存在");
        }
        String prefix = FileUtil.getSuffix(file.getOriginalFilename());
        if (!ACCESS_IMPORT_SUFFIX.contains(prefix)) {
            return CommonResponse.error("不支持的文件拓展: " + prefix);
        }
        try {
            List<SatelliteGnssData> importPlanTestDtos =
                    ExcelUtils.readerSheetData(file.getInputStream(), SatelliteGnssData.class);
            return CommonResponse.success(alnesMeanOrbitService.calcVirtualMeanOrbit(new CalcVirtualMeanOrbitDTO(importPlanTestDtos, satelliteId), satelliteFormationParamService.getGroupConfig()));
        } catch (IOException e) {
            log.error("文件读取异常", e);
        }
        return CommonResponse.error("文件读取异常");
    }


    @Operation(summary = "获取卫星地影数据")
    @PostMapping("/getEclipseData")
    @SatPermission(apiDesc = "getEclipseData")
    public CommonResponse<List<OrbitControlIgnitionCalculator.EclipseCycle>> getEclipseData(@RequestBody @Valid QueryEclipseDataDTO satelliteDTO) {
        Long lastMeanOrbitId = satelliteService.getLastMeanOrbitId(satelliteDTO.getSatelliteId());
        if (ObjectUtil.isEmpty(lastMeanOrbitId)) {
            return CommonResponse.error("当前卫星无平根信息");
        }
        BAlnesMeanOrbit alnesMeanOrbit = alnesMeanOrbitService.getById(lastMeanOrbitId);
        return CommonResponse.success(OrbitControlIgnitionCalculator.calculateEclipseCyclesFromOrbit(alnesMeanOrbit, AbsoluteDateUtil.utc8ToAbsoluteDate(alnesMeanOrbit.getSatelliteAt())
                , AbsoluteDateUtil.utc8ToAbsoluteDate(alnesMeanOrbit.getSatelliteAt().plusHours(satelliteDTO.getHour()))));
    }

    /**
     * 手动触发圈次出境
     *
     * @return 返回计算结果
     */
    @Operation(summary = "手动触发圈次出境")
    @SatPermission(apiDesc = "手动触发圈次出境")
    @PostMapping("/manualEndPlan")
    public CommonResponse<?> manualEndPlan(@RequestBody @Valid ManualSatelliteDTO satelliteDTO) {
        BTelemetryPlan telemetryPlan = telemetryPlanService.getById(satelliteDTO.getTelemetryPlanId());
        if (ObjectUtil.isNull(telemetryPlan)) {
            return CommonResponse.error("圈次异常");
        }
        BSatellite satellite = CacheManager.getSatellite(telemetryPlan.getSatelliteId());
        log.info("【手动】触发圈次结束 {}#####{}", satellite.getCnName(), telemetryPlan.getCode());
        long basicCount = satelliteFormationParamService.lambdaQuery()
                .eq(BSatelliteFormationParam::getSatelliteId, satellite.getId())
                .eq(BSatelliteFormationParam::getType, SatelliteFormationParamTypeEnum.FORMATION_SATELLITE_CFG)
                .count();
        if (basicCount < 1) {
            return CommonResponse.error("当前卫星不属于备选星");
        }
        VirtualThreadExecutorSingleton.getInstance().execute(new AlneMeanOrbitThread(telemetryPlan, satellite, satelliteFormationParamService.getGroupConfig()));
        return CommonResponse.success();
    }

    @Operation(summary = "地面站可见性分析")
    @SatPermission(apiDesc = "地面站可见性分析")
    @PostMapping("/analysisStation")
    public CommonResponse<List<StationVisibilityResult>> analysisStation(@RequestBody @Valid AnalysisStationDTO satelliteDTO) {
        BAlnesMeanOrbit alnesMeanOrbit =   alnesMeanOrbitService.getById(satelliteDTO.getMeanOrbitId());
        if (ObjectUtil.isEmpty(alnesMeanOrbit)) {
            return CommonResponse.error("平根轨道ID错误");
        }
        BStation station = telemetryPlanService.getStation( satelliteFormationParamService.getGroupConfig().getStationId());
        return CommonResponse.success(new MeanOrbitStationVisibilityAnalysisUtil().analysisStationByMeanOrbit(alnesMeanOrbit, station
                , satelliteDTO.getStartTime(), satelliteDTO.getEndTime()));
    }


    /**
     * 分页查询轨控计划列表
     *
     * @param orbitalCtlCalcDTO 查询条件
     * @return 返回分页结果
     */
    @SatPermission(apiDesc = "分页查询轨控计划列表")
    @PostMapping("/listPage")
    public CommonResponse<Page<BAlnesOrbitCtl>> listPage(@RequestBody @Valid QueryOrbitalCtlDTO orbitalCtlCalcDTO) {
        Page<BAlnesOrbitCtl> alnesOrbitCtlPage = alnesOrbitCtlService.listPage(orbitalCtlCalcDTO);
        alnesOrbitCtlPage.getRecords().forEach(item -> {
            item.setConditionDetail(JacksonUtil.parseObject(item.getCondition(), OrbitControllerResultDTO.class));
            item.setCondition("");
            if (ObjectUtil.isNotNull(item.getCalcEndTime())) {
                item.setCalcSec(LocalDateTimeUtil.between(item.getCreateAt(), item.getCalcEndTime(), ChronoUnit.SECONDS));
            }
            if(ObjectUtil.isNotNull( item.getConditionDetail().getForecastPlan())){
                item.getConditionDetail().getForecastPlan().getBasicOrbit().transOrbitJson();
                item.getConditionDetail().getForecastPlan().getLocalOrbit().transOrbitJson();
            }
            if(ObjectUtil.isNotNull( item.getConditionDetail().getFirstPlan())){
                item.getConditionDetail().getFirstPlan().getBasicOrbit().transOrbitJson();
                item.getConditionDetail().getFirstPlan().getLocalOrbit().transOrbitJson();
            }
            item.setSatelliteName(CacheManager.getSatellite(item.getSatelliteId()).getCnName());
        });
        return CommonResponse.success(alnesOrbitCtlPage);
    }

    /**
     * 分页查询轨道变化量（日）
     *
     * @param queryOrbitChangeDTO 查询条件（卫星、生成日期范围）
     * @return 分页结果
     */
    @Operation(summary = "分页查询轨道变化量（日）", description = "支持按卫星、生成日期范围检索每日首圈轨道变化量")
    @SatPermission(apiDesc = "分页查询轨道变化量（日）")
    @PostMapping("/orbitChangeListPage")
    public CommonResponse<Page<BAlnesOrbitChange>> orbitChangeListPage(@RequestBody @Valid QueryOrbitChangeDTO queryOrbitChangeDTO) {
        Page<BAlnesOrbitChange> orbitChangePage = alnesOrbitChangeService.listPage(queryOrbitChangeDTO);
        orbitChangePage.getRecords().forEach(item -> {
            BSatellite satellite = CacheManager.getSatellite(item.getSatelliteId());
            if (ObjectUtil.isNotNull(satellite)) {
                item.setSatelliteName(satellite.getCnName());
            }
        });
        return CommonResponse.success(orbitChangePage);
    }

    /**
     * 下载星历txt文件
     *
     * @param generateOrbitalFileDTO 生成轨控计划DTO
     * @param response HTTP响应对象
     * @return 返回生成结果
     */
    @SatPermission(apiDesc = "下载星历txt文件")
    @PostMapping("/downloadOrbitTxt")
    public CommonResponse<?> downloadOrbitTxt(@RequestBody @Valid GenerateOrbitalFileDTO generateOrbitalFileDTO, HttpServletResponse response) {
        BAlnesOrbitCtl alnesOrbitCtl = validateDataId(generateOrbitalFileDTO);
        OrbitControlPlanConfig planConfig = validateBasicParam(alnesOrbitCtl.getSatelliteId());
        File genFile = orbitFileDownloadService.generateOrbitTxtFile(
                alnesOrbitCtl, planConfig, generateOrbitalFileDTO.isForecastData(),
                CacheManager.getTempFilePath());
        log.info("==>>> {}", genFile.getName());
        try {
            outFile(response, genFile);
        } catch (IOException e) {
            log.error("生成星历txt文件失败", e);
        }
        return CommonResponse.success();
    }

    /**
     * 下载轨控报送文件
     *
     * @param generateOrbitalFileDTO 生成轨控计划DTO
     * @param response HTTP响应对象
     * @return 返回生成结果
     */
    @SatPermission(apiDesc = "下载轨控报送文件")
    @PostMapping("/downloadOrbitListenExcel")
    public CommonResponse<?> orbitListenExcel(@RequestBody @Valid GenerateOrbitalFileDTO generateOrbitalFileDTO, HttpServletResponse response) {
        BAlnesOrbitCtl alnesOrbitCtl = validateDataId(generateOrbitalFileDTO);
        File genFile = orbitFileDownloadService.generateOrbitListenExcelFile(
                alnesOrbitCtl, generateOrbitalFileDTO.isForecastData(),
                CacheManager.getTempFilePath());
        log.info("==>>> {}", genFile.getName());
        try {
            outFile(response, genFile);
        } catch (IOException e) {
            log.error("生成轨控报送文件失败", e);
        }
        return CommonResponse.success();
    }

    /**
     * 下载轨控计划文件
     *
     * @param generateOrbitalFileDTO 生成轨控计划DTO
     * @param response HTTP响应对象
     * @return 返回生成结果
     */
    @SatPermission(apiDesc = "下载轨控计划文件")
    @PostMapping("/downloadCtlFile")
    public CommonResponse<?> downloadCtlFile(@RequestBody @Valid GenerateOrbitalFileDTO generateOrbitalFileDTO, HttpServletResponse response) {
        BAlnesOrbitCtl alnesOrbitCtl = validateDataId(generateOrbitalFileDTO);
        OrbitControlPlanConfig planConfig = validateBasicParam(alnesOrbitCtl.getSatelliteId());
        OrbitalFormationParamCfg formationParamCfg = satelliteFormationParamService.getGroupConfig();
        File genFile = orbitFileDownloadService.generateCtlFile(
                alnesOrbitCtl, planConfig, formationParamCfg,
                generateOrbitalFileDTO.isForecastData(), CacheManager.getTempFilePath());
        log.info("==>>> {}", genFile.getName());
        try {
            outFile(response, genFile);
        } catch (IOException e) {
            log.error("传输轨控计划文件失败", e.getMessage());
        }
        return CommonResponse.success();
    }

    /**
     * 提交批量下载任务（支持多行 + 多类型混合提交，异步生成 zip 后上传 OBS）
     *
     * @param batchOrbitDownloadDTO 批量下载请求
     * @return taskId，前端凭此 ID 轮询生成状态
     */
    @SatPermission(apiDesc = "提交批量下载任务")
    @PostMapping("/batchDownload")
    public CommonResponse<String> batchDownload(@RequestBody @Valid BatchOrbitDownloadDTO batchOrbitDownloadDTO) {
        String taskId = orbitFileDownloadService.submitBatchDownload(batchOrbitDownloadDTO);
        return CommonResponse.success(taskId);
    }

    /**
     * 查询批量下载任务列表（仅返回 7 天内未销毁的任务）
     */
    @SatPermission(apiDesc = "查询批量下载任务列表")
    @GetMapping("/batchDownloadList")
    public CommonResponse<List<OrbitDownloadTaskBO>> batchDownloadList() {
        return CommonResponse.success(orbitFileDownloadService.getBatchDownloadList());
    }

    private OrbitControlPlanConfig validateBasicParam(Long satelliteId) {
        BSatelliteFormationParam loacalParam = satelliteFormationParamService.lambdaQuery()
                .eq(BSatelliteFormationParam::getSatelliteId, satelliteId)
                .eq(BSatelliteFormationParam::getType, SatelliteFormationParamTypeEnum.FORMATION_BASIC_PARAM)
                .isNotNull(BSatelliteFormationParam::getValueJson)
                .last(SfCoreSystemGlobalConstant.LAST_ONE)
                .one();
        if (ObjectUtil.isEmpty(loacalParam)) {
            throw new InvalidParamException("部署参数未配置");
        }
        OrbitControlPlanConfig planConfig = JacksonUtil.parseObject(loacalParam.getValueJson(), OrbitControlPlanConfig.class);
        if (ObjectUtil.isNull(planConfig) || StrUtil.isBlank(planConfig.getSateCode())) {
            throw new InvalidParamException("卫星标识未配置");
        }
        return planConfig;
    }

    private BAlnesOrbitCtl validateDataId(GenerateOrbitalFileDTO generateOrbitalFileDTO) {
        BAlnesOrbitCtl alnesOrbitCtl = alnesOrbitCtlService.lambdaQuery()
                .eq(BAlnesOrbitCtl::getId, generateOrbitalFileDTO.getDataId())
                .eq(BAlnesOrbitCtl::getStatus, 1)
                .last(SfCoreSystemGlobalConstant.LAST_ONE).one();
        if (ObjectUtil.isNull(alnesOrbitCtl)) {
            throw new InvalidParamException("数据ID异常");
        }
        alnesOrbitCtl.setConditionDetail(JacksonUtil.parseObject(alnesOrbitCtl.getCondition(), OrbitControllerResultDTO.class));
        return alnesOrbitCtl;
    }


    @SatPermission(apiDesc = "测试规划")
    @PostMapping("/test")
    public CommonResponse<?> test(@RequestParam Long dataId) {
        BAlnesOrbitCtl alnesOrbitCtl = alnesOrbitCtlService.getById(dataId);
        OrbitControllerResultDTO resultDTO = JacksonUtil.parseObject(alnesOrbitCtl.getCondition(), OrbitControllerResultDTO.class);

        SatelliteManualDeployDTO orbitalCtlManualCalcParamDTO =   new SatelliteManualDeployDTO();
        orbitalCtlManualCalcParamDTO.setBasicOrbit(resultDTO.getFirstPlan().getBasicOrbit());
        orbitalCtlManualCalcParamDTO.setLocalOrbit(resultDTO.getFirstPlan().getLocalOrbit());

        orbitalCtlManualCalcParamDTO.setLocalControlConfig(resultDTO.getCtlDeployDTO().getPlanControlConfig());
        orbitalCtlManualCalcParamDTO.setOrbitControlConfig(resultDTO.getCtlDeployDTO().getOrbitControlConfig());
        orbitalCtlManualCalcParamDTO.setDeltaRAANRef(resultDTO.getCtlDeployDTO().getDeltaRAANRef());
        orbitalCtlManualCalcParamDTO.setDeltaArgOfLatRef(resultDTO.getCtlDeployDTO().getDeltaArgOfLatRef());

        satelliteFormationParamService.manualCalc(orbitalCtlManualCalcParamDTO);
        return CommonResponse.success();
    }


    /**
     * 输出文件到响应流
     *
     * @param response HTTP响应对象
     * @param tempFile 临时文件
     * @throws IOException IO异常
     */
    private void outFile(HttpServletResponse response, File tempFile) throws IOException {
        String fileName = URLEncoder.encode(tempFile.getName(), "UTF-8");
        /*response为HttpServletResponse对象 */
        response.setHeader("Content-Disposition", "attachment;filename=" + fileName);
        response.setHeader("File-Name", fileName);
        response.setHeader("Access-Control-Expose-Headers", "Content-Disposition,File-Name");
        ServletOutputStream outputStream = response.getOutputStream();
        outputStream.write(FileUtil.readBytes(tempFile));
        outputStream.close();
        tempFile.delete();
    }

}
