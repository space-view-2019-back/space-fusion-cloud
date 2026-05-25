package com.ht.cloud.controller;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.CharsetUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ZipUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.bo.formation.ManualSatelliteDTO;
import com.ht.cloud.model.bo.formation.OrbitControlPlanConfig;
import com.ht.cloud.model.bo.formation.OrbitListenExcelData;
import com.ht.cloud.model.bo.formation.OrbitalFormationParamCfg;
import com.ht.cloud.model.dto.QueryOrbitalCtlDTO;
import com.ht.cloud.model.dto.formation.*;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.SatelliteFormationParamTypeEnum;
import com.ht.cloud.service.*;
import com.ht.cloud.thread.AlneMeanOrbitThread;
import com.ht.cloud.utils.OrbitControlIgnitionCalculator;
import com.ht.cloud.utils.SatelliteFormationUtil;
import com.ht.cloud.utils.GnssOrbitPropagatorUtil;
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
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * 轨控计划接口（组网）
 */
@SatPermission(apiDesc = "轨控接口", satellite = true)
@Slf4j
@RestController
@RequestMapping("/alnesOrbitCalc")
public class AlnesOrbitCalcController {

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private SatBasicFeignService satBasicFeignService;

    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    @Autowired
    private IBAlnesOrbitCtlService alnesOrbitCtlService;

    @Autowired
    private IBAlnesMeanOrbitService alnesMeanOrbitService;

    @Autowired
    private IBSatelliteFormationParamService satelliteFormationParamService;


    /**
     * 手动计算轨控计划
     *
     * @param satelliteManualDeployDTO 轨控手动计算参数DTO
     * @return 返回计算结果
     */
    @SatPermission(apiDesc = "手动计算轨控计划", satellite = true)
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
    @SatPermission(apiDesc = "使用当前轨控策略", satellite = true)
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
    @SatPermission(apiDesc = "手动触发圈次出境", satellite = true)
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


    /**
     * 分页查询轨控计划列表
     *
     * @param orbitalCtlCalcDTO 查询条件
     * @return 返回分页结果
     */
    @SatPermission(apiDesc = "分页查询轨控计划列表", satellite = true)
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
        String catalogNumber = CacheManager.getSatellite(alnesOrbitCtl.getSatelliteId()).getCatalogNumber()+"U";
        //1.版本号_NORAD编号_信息类型_日期_时间_星历类型.txt
        String fileName = String.format("%s_%s_%s_%s_%s.txt"
                , "01", catalogNumber, "HTQXLSJ", "B" + LocalDateTimeUtil.format(alnesOrbitCtl.getStartTime(), "yyyyMMdd_HHmmss"), "KQ");
        log.info("==>>> {}", fileName);
        SatelliteGnssData satelliteGnssData = JacksonUtil.parseObject(alnesOrbitCtl.getConditionDetail().getFirstPlan().getLocalOrbit().getLastGnssData(), SatelliteGnssData.class);
        LocalDateTime tarTime = alnesOrbitCtl.getConditionDetail().getFirstPlan().getFureq13OrbitControlResult().getIgnitionTimings().getLast().getIgnitionEndTime().plusDays(planConfig.getEmgRptCyc());

        if (generateOrbitalFileDTO.isForecastData() && ObjectUtil.isNotNull(alnesOrbitCtl.getConditionDetail().getForecastPlan())
                && ObjectUtil.isNotNull(alnesOrbitCtl.getConditionDetail().getForecastPlan().getFureq13OrbitControlResult())) {
            tarTime = alnesOrbitCtl.getConditionDetail().getForecastPlan().getFureq13OrbitControlResult().getIgnitionTimings().getLast().getIgnitionEndTime().plusDays(planConfig.getEmgRptCyc());
        }
        List<SatelliteGnssData> dataList = GnssOrbitPropagatorUtil.propagateOrbit(
                satelliteGnssData,
                1, tarTime, SpringUtil.getBean(IBSatelliteService.class).getSatelliteExpInfo(alnesOrbitCtl.getSatelliteId()).getFactoryParameters());
        String outPath = CacheManager.getTempFilePath() + File.separator + fileName;
        SatelliteFormationUtil.generateOrbitTxt(satelliteGnssData.getTimeFmt(LocalDateTime.now()),  catalogNumber, dataList, outPath);
        try {
            outFile(response, new File(outPath));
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
        String catalogNumber = CacheManager.getSatellite(alnesOrbitCtl.getSatelliteId()).getCatalogNumber();
        String fileName = String.format("微厘空间组网卫星轨道控制活动监管记录表_%s.xlsx", catalogNumber);
        log.info("==>>> {}", fileName);
        OrbitListenExcelData listenExcelData = new OrbitListenExcelData();
        listenExcelData.setSeq(1);
        listenExcelData.setNoradId(catalogNumber);
        if (generateOrbitalFileDTO.isForecastData() && ObjectUtil.isNotNull(alnesOrbitCtl.getConditionDetail().getForecastPlan())
                && ObjectUtil.isNotNull(alnesOrbitCtl.getConditionDetail().getForecastPlan().getFureq13OrbitControlResult())) {
            listenExcelData.addResult(alnesOrbitCtl.getConditionDetail().getFirstPlan().getLocalOrbit(), alnesOrbitCtl.getConditionDetail().getForecastPlan().getFureq13OrbitControlResult());
        }else{
            listenExcelData.addResult(alnesOrbitCtl.getConditionDetail().getFirstPlan().getLocalOrbit(), alnesOrbitCtl.getConditionDetail().getFirstPlan().getFureq13OrbitControlResult());
        }
        listenExcelData.setFlameoutTime(listenExcelData.getFlameoutTime().substring(0, listenExcelData.getFlameoutTime().length() - 2));
        listenExcelData.setIgnitionTime(listenExcelData.getIgnitionTime().substring(0, listenExcelData.getIgnitionTime().length() - 2));
        listenExcelData.setTheoreticalFuelConsumptionValue(listenExcelData.getTheoreticalFuelConsumption().toString());
        String txtOutPath = CacheManager.getTempFilePath() + File.separator + fileName;
        SatelliteFormationUtil.generateOrbitListenExcel(txtOutPath, List.of(listenExcelData));
        try {
            outFile(response, new File(txtOutPath));
        } catch (IOException e) {
            log.error("生成星历txt文件失败", e);
        }
        return CommonResponse.success();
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
        FUREQ13_OrbitControlResultDTO fureq13OrbitControlResult = alnesOrbitCtl.getConditionDetail().getFirstPlan().getFureq13OrbitControlResult();
        if (generateOrbitalFileDTO.isForecastData() && ObjectUtil.isNotNull(alnesOrbitCtl.getConditionDetail().getForecastPlan())
                && ObjectUtil.isNotNull(alnesOrbitCtl.getConditionDetail().getForecastPlan().getFureq13OrbitControlResult())) {
            fureq13OrbitControlResult = alnesOrbitCtl.getConditionDetail().getForecastPlan().getFureq13OrbitControlResult();
        }
        String sateCode = planConfig.getSateCode();
        FUREQ13_IgnitionTimingDTO fureq13IgnitionTimingDTO = fureq13OrbitControlResult.getIgnitionTimings().getFirst();
        String INS_FMT_1_1,INS_FMT_1_2;

        OrbitalFormationParamCfg formationParamCfg = satelliteFormationParamService.getGroupConfig();
        if(formationParamCfg.getInsTmpSatelliteIds().contains(alnesOrbitCtl.getSatelliteId())) {
            // CS210（C0018）
            INS_FMT_1_1 = "{\"SatName\":\"字段1\",\"XTLB\":\"D-星务间接指令\",\"JDH\":\"字段2\",\"ZXSBBH\":\"16\",\"ZLDH\":\"D1404\",\"ZLMC\":\"字段1-设定推进时长\",\"ZLBH\":\"1404\",\"SFZJZL\":\"0\",\"SFDC\":\"1\",\"CSCD\":\"9\",\"CSLX\":\"B0(1,32,4,参数1);B4(1,8,4,参数2);B6(3,16,4,推进时长<10-6000s>);B7(1,8,4,参数3);B8(1,8,4,参数5);\",\"ZLNR\":\"B0(20060001);B4(39);B7(99);B8(AA);\",\"SFXYZH\":null,\"ZHGS\":null,\"ISWhiteList\":null,\"SPRCJ\":\"1\",\"ZXRGS\":\"1\",\"SatId\":0,\"ZHH\":\"15\",\"ZLJG\":\"3\",\"fileName\":null,\"IsShenPSelect\":false,\"IsSendSelect\":true,\"centre_sendtime\":\"2017-01-01T00:00:00\",\"station_sendtime\":\"2017-01-01T00:00:00\",\"satellite_executetime\":\"字段3\",\"send_station\":\"自动选站\",\"freq\":\"S频段\",\"reSendCount\":\"0\",\"AllParamsNameValue\":{\"参数1\":\"0x20060001\",\"参数2\":\"0x39\",\"推进时长<10-6000s>\":\"字段4\",\"参数3\":\"0x99\",\"参数5\":\"0xAA\"},\"SendZZValue\":[[252,1,0,0,2,1,33,0,193,128,0,0,229,1,0,0,121,200,6,0,128,2,0,0,171,0,0,0,193,128,1,0,0,0,0,0,0,0,0,0,0,0,0,143,4,22,124,5,85,229,1,64,200,6,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,9,0,1,32,6,0,1,57,7,8,153,170]],\"CommonSaveValue\":\"False#True#0#0#2#0#1#0#False#2017/1/1 0:00:00#False#2017/1/1 0:00:00#True#字段5#True#0\",\"ParamsSaveValue\":\"B0(0x20060001);P0();B4(0x39);P4();B6(字段4);P6();B7(0x99);P7();B8(0xAA);P8()\",\"Uuid\":\"字段6\",\"D329Info\":{\"typeIndex\":\"0\",\"taskID\":\"0\",\"startNo\":\"0\",\"endNo\":\"0\",\"ZlLists\":[]},\"TCS439Info\":{\"ZlLists\":[]}}";
            INS_FMT_1_2 = "{\"SatName\":\"字段1\",\"XTLB\":\"D-星务间接指令\",\"JDH\":\"字段2\",\"ZXSBBH\":\"16\",\"ZLDH\":\"D1400\",\"ZLMC\":\"字段1-电推点火功能启动设置\",\"ZLBH\":\"1400\",\"SFZJZL\":\"0\",\"SFDC\":\"1\",\"CSCD\":\"9\",\"CSLX\":\"B0(1,32,4,参数1);B4(1,16,4,参数2);B6(2,8,4,使能设置);B7(1,8,4,参数3);B8(1,8,4,参数5);\",\"ZLNR\":\"B0(20060001);B4(3900);B6(<0x66:电推点火功能启动>,<0x99:电推点火功能关闭>);B7(AA);B8(AA);\",\"SFXYZH\":null,\"ZHGS\":null,\"ISWhiteList\":null,\"SPRCJ\":\"1\",\"ZXRGS\":\"1\",\"SatId\":0,\"ZHH\":\"15\",\"ZLJG\":\"3\",\"fileName\":null,\"IsShenPSelect\":false,\"IsSendSelect\":true,\"centre_sendtime\":\"2017-01-01T00:00:00\",\"station_sendtime\":\"2017-01-01T00:00:00\",\"satellite_executetime\":\"字段7\",\"send_station\":\"自动选站\",\"freq\":\"S频段\",\"reSendCount\":\"0\",\"AllParamsNameValue\":{\"参数1\":\"0x20060001\",\"参数2\":\"0x3900\",\"使能设置\":\"0x66\",\"参数3\":\"0xAA\",\"参数5\":\"0xAA\"},\"SendZZValue\":[[252,1,0,0,2,1,33,0,193,128,0,0,229,1,0,0,117,200,6,0,128,2,0,0,171,0,0,0,193,128,1,0,0,0,0,0,0,0,0,0,0,0,0,143,4,22,120,5,85,229,1,184,200,6,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,9,0,1,32,6,0,1,57,0,102,170,170]],\"CommonSaveValue\":\"False#True#0#0#2#0#1#0#False#2017/1/1 0:00:00#False#2017/1/1 0:00:00#True#字段8#True#0\",\"ParamsSaveValue\":\"B0(0x20060001);P0();B4(0x3900);P4();B6(0);B7(0xAA);P7();B8(0xAA);P8()\",\"Uuid\":\"字段9\",\"D329Info\":{\"typeIndex\":\"0\",\"taskID\":\"0\",\"startNo\":\"0\",\"endNo\":\"0\",\"ZlLists\":[]},\"TCS439Info\":{\"ZlLists\":[]}}";
        } else {
            // CS203~CS209（C11~C17）
            INS_FMT_1_1 = "{\"SatName\":\"字段1\",\"XTLB\":\"D-控制数据块\",\"JDH\":\"字段2\",\"ZXSBBH\":\"27\",\"ZLDH\":\"D827\",\"ZLMC\":\"字段1-电推推进时长设定\",\"ZLBH\":\"827\",\"SFZJZL\":\"0\",\"SFDC\":\"1\",\"CSCD\":null,\"CSLX\":\"B0(1,8,0,指令长度);B2(1,8,0,指令识别字);B4(3,32,0,推进开机预约时长<0-864000s>);B8(1,24,0,固定填充);\",\"ZLNR\":\"B0(05);B2(50);B8(AAAAAA);\",\"SFXYZH\":\"1\",\"ZHGS\":\"B4(<G*100>);\",\"ISWhiteList\":null,\"SPRCJ\":\"1\",\"ZXRGS\":\"1\",\"SatId\":0,\"ZHH\":\"15\",\"ZLJG\":\"3\",\"fileName\":null,\"IsShenPSelect\":false,\"IsSendSelect\":true,\"centre_sendtime\":\"2017-01-01T00:00:00\",\"station_sendtime\":\"2017-01-01T00:00:00\",\"satellite_executetime\":\"字段3\",\"send_station\":\"自动选站\",\"freq\":\"S频段\",\"reSendCount\":\"0\",\"AllParamsNameValue\":{\"指令长度\":\"0x05\",\"指令识别字\":\"0x50\",\"推进开机预约时长<0-864000s>\":\"字段4\",\"固定填充\":\"0xAAAAAA\"},\"SendZZValue\":[[252,1,0,0,2,1,33,0,193,128,0,0,229,1,0,0,43,28,7,0,128,2,0,0,171,0,0,0,193,128,1,0,0,0,0,0,0,0,0,0,0,0,0,207,2,39,59,3,85,229,1,16,22,7,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,9,0,1,5,80,0,1,212,192,170,170,170]],\"CommonSaveValue\":\"False#True#0#0#2#0#1#0#False#2017/1/1 0:00:00#False#2017/1/1 0:00:00#True#字段5#True#0\",\"ParamsSaveValue\":\"B0(0x05);P0();B2(0x50);P2();B4(字段4);P4();B8(0xAAAAAA);P8()\",\"Uuid\":\"字段6\",\"D329Info\":{\"typeIndex\":\"0\",\"taskID\":\"0\",\"startNo\":\"0\",\"endNo\":\"0\",\"ZlLists\":[]},\"TCS439Info\":{\"ZlLists\":[]}}";
            INS_FMT_1_2 = "{\"SatName\":\"字段1\",\"XTLB\":\"D-控制数据块\",\"JDH\":\"字段2\",\"ZXSBBH\":\"27\",\"ZLDH\":\"D826\",\"ZLMC\":\"字段1-电推自主运行模式切换\",\"ZLBH\":\"826\",\"SFZJZL\":\"0\",\"SFDC\":\"1\",\"CSCD\":null,\"CSLX\":\"B0(1,8,0,指令长度);B2(2,8,0,模式字);B4(3,24,0,推进开机预约时长<0-167772s>);B6(1,8,0,指令识别字);B7(1,24,0,固定填充);\",\"ZLNR\":\"B0(05);B2(<0x40:切电推进模式>,<0x41:切阳极电流-闭环调压自主运行模式>);B6(FF);B7(AAAAAA);\",\"SFXYZH\":\"1\",\"ZHGS\":\"B4(<G*100>);\",\"ISWhiteList\":null,\"SPRCJ\":\"1\",\"ZXRGS\":\"1\",\"SatId\":0,\"ZHH\":\"15\",\"ZLJG\":\"3\",\"fileName\":null,\"IsShenPSelect\":false,\"IsSendSelect\":true,\"centre_sendtime\":\"2017-01-01T00:00:00\",\"station_sendtime\":\"2017-01-01T00:00:00\",\"satellite_executetime\":\"字段7\",\"send_station\":\"自动选站\",\"freq\":\"S频段\",\"reSendCount\":\"0\",\"AllParamsNameValue\":{\"指令长度\":\"0x05\",\"模式字\":\"0x41\",\"推进开机预约时长<0-167772s>\":\"0\",\"指令识别字\":\"0xFF\",\"固定填充\":\"0xAAAAAA\"},\"SendZZValue\":[[252,1,0,0,2,1,33,0,193,128,0,0,229,1,0,0,60,28,7,0,128,2,0,0,171,0,0,0,193,128,1,0,0,0,0,0,0,0,0,0,0,0,0,207,2,39,58,3,85,229,1,60,23,7,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,9,0,1,5,65,0,0,0,255,170,170,170]],\"CommonSaveValue\":\"False#True#0#0#2#0#1#0#False#2017/1/1 0:00:00#False#2017/1/1 0:00:00#True#字段8#True#0\",\"ParamsSaveValue\":\"B0(0x05);P0();B2(1);B4(0);P4();B6(0xFF);P6();B7(0xAAAAAA);P7()\",\"Uuid\":\"字段9\",\"D329Info\":{\"typeIndex\":\"0\",\"taskID\":\"0\",\"startNo\":\"0\",\"endNo\":\"0\",\"ZlLists\":[]},\"TCS439Info\":{\"ZlLists\":[]}}";
        }
        //f)件名称格式为“CXMPYYYYMMDDTHHMMSS.txt”，其中，“X”为卫星编号，“Y、M、D、H、M、S”为电推启动时刻北京时的“年、月、日、时、分、秒”；
        String fileName = String.format("%sMP%s.txt", sateCode  , LocalDateTimeUtil.format(fureq13IgnitionTimingDTO.getThrusterStartTime(), "yyyyMMddHHmmss"));
        List<String> insList = new ArrayList<>();
        String timeFmt1 = "yyyy-MM-dd'T'HH:mm:ss" ,timeFmt2 = "yyyy/MM/dd HH:mm:ss";
        fureq13OrbitControlResult.getIgnitionTimings().forEach(item -> {
            /**
             * 字段1	卫星代号		CS201卫星填充：C1 CS202卫星填充：C2
             * 字段2	目的地址		CS201卫星填充：0045 CS202卫星填充：0085
             * 字段3	指令执行时刻	YYYY-MM-DDTHH:MM:SS	2025-05-30T01:02:03
             * 字段4	指令执行时刻	YYYY/MM/DD HH:MM:SS	2025/05/30 01:02:03
             * 字段5	UUID
             */
            String fileData1 = INS_FMT_1_1
                    .replaceAll("字段1", sateCode)
                    .replaceAll("字段2", planConfig.getInsAddr())
                    .replaceAll("字段3", LocalDateTimeUtil.format(item.getThrusterStartTime().minusSeconds(3), timeFmt1))
                    .replaceAll("字段4", String.valueOf(item.getIgnitionSec()))
                    .replaceAll("字段5", LocalDateTimeUtil.format(item.getThrusterStartTime().minusSeconds(3), timeFmt2))
                    .replaceAll("字段6", IdUtil.fastSimpleUUID())
                    .replaceAll("字段7", LocalDateTimeUtil.format(item.getThrusterStartTime(), timeFmt1))
                    .replaceAll("字段8", LocalDateTimeUtil.format(item.getThrusterStartTime(), timeFmt2))
                    .replaceAll("字段9", IdUtil.fastSimpleUUID())
                    ;
            insList.add(fileData1);
            String fileData2 = INS_FMT_1_2
                    .replaceAll("字段1", sateCode)
                    .replaceAll("字段2", planConfig.getInsAddr())
                    .replaceAll("字段3", LocalDateTimeUtil.format(item.getThrusterStartTime().minusSeconds(3), timeFmt1))
                    .replaceAll("字段4", String.valueOf(item.getIgnitionSec()))
                    .replaceAll("字段5", LocalDateTimeUtil.format(item.getThrusterStartTime().minusSeconds(3), timeFmt2))
                    .replaceAll("字段6", IdUtil.fastSimpleUUID())
                    .replaceAll("字段7", LocalDateTimeUtil.format(item.getThrusterStartTime(), timeFmt1))
                    .replaceAll("字段8", LocalDateTimeUtil.format(item.getThrusterStartTime(), timeFmt2))
                    .replaceAll("字段9", IdUtil.fastSimpleUUID())
                    ;

            insList.add(fileData2);

        });
        File dataFile = new File( CacheManager.getTempFilePath(), fileName);
        FileUtil.writeUtf8Lines(insList,dataFile);
        log.info("==>>> {}", fileName);
        try {
            outFile(response, dataFile);
        } catch (IOException e) {
            log.error("传输压缩包失败", e.getMessage());
        }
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
