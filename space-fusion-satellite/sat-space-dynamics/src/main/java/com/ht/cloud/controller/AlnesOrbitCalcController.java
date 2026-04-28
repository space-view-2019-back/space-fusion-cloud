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


//    /**
//     * 自动计算轨控计划
//     *
//     * @param telemetryPlanId 遥测计划ID
//     * @return 返回计算结果
//     */
//    @SatPermission(apiDesc = "自动计算轨控计划", satellite = true)
//    @PostMapping("/autoCalc")
//    public CommonResponse<?> autoCalc(@RequestParam("telemetryPlanId")  Long  telemetryPlanId) {
//        log.info("【自动】轨控计划判定请求 {}",telemetryPlanId);
//        BTelemetryPlan telemetryPlan = telemetryPlanService.getById(telemetryPlanId);
//        if (ObjectUtil.isNull(telemetryPlan)) {
//            return CommonResponse.error("图像生成未匹配到圈次");
//        }
//        Long satelliteId = telemetryPlan.getSatelliteId();
//        Map<Long, OrbitalCtlParamCfg>  ctlParamCfgMap =  JacksonUtil.jsonToMap( getConfig(),Long.class, OrbitalCtlParamCfg.class);
//        OrbitalCtlParamCfg orbitalCtlParamCfg = ctlParamCfgMap.get(satelliteId);
//        if(ObjectUtil.isNull(orbitalCtlParamCfg)){
//            log.info("【自动】未匹配到轨控配置 {}",satelliteId);
//            return CommonResponse.error("未匹配到轨控配置");
//        }
//        BSatellite satellite = satelliteService.getById(telemetryPlan.getSatelliteId());
//        orbitalCtlParamCfg.setManualCalc(false);
//        orbitalCtlParamCfg.setCreateBy("系统");
//        VirtualThreadExecutorSingleton.getInstance().execute(new AlnesOrbitControlThread(telemetryPlan, satellite,orbitalCtlParamCfg));
//        return CommonResponse.success();
//    }
//
//    /**
//     * 获取轨控配置
//     *
//     * @return 返回配置信息
//     */
//    private String getConfig(){
//        return satBasicFeignService.customDictGet(SatCustomDictGlobalConstant.ALNES_ORBIT_CTL_CFG).getInfo();
//    }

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
        return CommonResponse.success(alnesMeanOrbitService.calcMeanOrbit(satelliteDTO, satelliteFormationParamService.getGroupConfig()));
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
        String baseDir = CacheManager.getTempFilePath() + sateCode + "T"
                + LocalDateTimeUtil.format(alnesOrbitCtl.getCreateAt(), DatePattern.PURE_DATETIME_PATTERN);
        File baseDirFile = new File(baseDir);
        FileUtil.del(baseDirFile);
        baseDirFile.mkdirs();
        fureq13OrbitControlResult.getIgnitionTimings().forEach(item -> {
            //f)件名称格式为“CXMPYYYYMMDDTHHMMSS.txt”，其中，“X”为卫星编号，“Y、M、D、H、M、S”为电推启动时刻北京时的“年、月、日、时、分、秒”；
            String fileName = String.format("%sMP%s.txt", sateCode
                    , LocalDateTimeUtil.format(item.getThrusterStartTime(), "yyyyMMddHHmmss"));
            // 定义完整的文件路径
            File file = new File(baseDir, fileName);

            /**
             * 字段1	卫星代号		CS201卫星填充：C1 CS202卫星填充：C2
             * 字段2	目的地址		CS201卫星填充：0045 CS202卫星填充：0085
             * 字段3	指令执行时刻	YYYY-MM-DDTHH:MM:SS	2025-05-30T01:02:03
             * 字段4	指令执行时刻	YYYY/MM/DD HH:MM:SS	2025/05/30 01:02:03
             * 字段5	UUID
             */
            String fileData = ALNES_INS_FMT.replaceAll("字段1", sateCode)
                    .replaceAll("字段2", planConfig.getInsAddr())
                    .replaceAll("字段3", LocalDateTimeUtil.format(item.getThrusterStartTime(), "yyyy-MM-dd'T'HH:mm:ss"))
                    .replaceAll("字段4", LocalDateTimeUtil.format(item.getThrusterStartTime(), "yyyy/MM/dd HH:mm:ss"))
                    .replaceAll("字段5", IdUtil.fastSimpleUUID());
            // 使用Hutool写入文件，指定UTF-8编码以支持中文
            FileUtil.writeString(fileData, file, CharsetUtil.CHARSET_UTF_8);
            log.info("已生成文件: {}", file.getPath());
        });
        // ZipUtil.zip可以将一个文件或目录压缩，这里我们直接压缩整个目录
        File zipFile = ZipUtil.zip(baseDir, CharsetUtil.CHARSET_UTF_8);
        log.info("==>>> {}", zipFile.getName());

        try {
            outFile(response, zipFile);
            FileUtil.del(baseDirFile);
        } catch (IOException e) {
            log.error("传输压缩包失败", e.getMessage());
        }
        return CommonResponse.success();
    }

    private static String ALNES_INS_FMT = "{\"SatName\":\"字段1\",\"XTLB\":\"D-星务间接指令\",\"JDH\":\"字段2\",\"ZXSBBH\":\"16\",\"ZLDH\":\"D1400\",\"ZLMC\":\"字段1-电推点火功能启动设置\",\"ZLBH\":\"1400\",\"SFZJZL\":\"0\",\"SFDC\":\"1\",\"CSCD\":\"9\",\"CSLX\":\"B0(1,32,4,参数1);B4(1,16,4,参数2);B6(2,8,4,电推点火功能启动设置);B7(1,8,4,参数3);B8(1,8,4,参数5);\",\"ZLNR\":\"B0(20060001);B4(3900);B6(<0x66:启动>,<0x99:关闭>);B7(AA);B8(AA);\",\"SFXYZH\":null,\"ZHGS\":null,\"ISWhiteList\":null,\"SPRCJ\":\"1\",\"ZXRGS\":\"1\",\"SatId\":1,\"ZHH\":\"15\",\"ZLJG\":\"3\",\"fileName\":null,\"IsShenPSelect\":false,\"IsSendSelect\":true,\"centre_sendtime\":\"2017-01-01T00:00:00\",\"station_sendtime\":\"2017-01-01T00:00:00\",\"satellite_executetime\":\"字段3\",\"send_station\":\"自动选站\",\"freq\":\"S频段\",\"reSendCount\":\"0\",\"AllParamsNameValue\":{\"参数1\":\"0x20060001\",\"参数2\":\"0x3900\",\"电推点火功能启动设置\":\"0x66\",\"参数3\":\"0xAA\",\"参数5\":\"0xAA\"},\"SendZZValue\":[[252,1,0,0,2,1,33,0,193,128,0,0,186,1,0,0,71,14,4,0,128,2,0,0,171,0,0,0,193,128,1,0,0,0,0,0,0,0,0,0,0,0,0,79,0,22,120,5,85,181,1,19,38,7,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,9,0,1,32,6,0,1,57,0,102,170,170]],\"CommonSaveValue\":\"False#True#0#0#2#0#1#0#False#2017/1/1 0:00:00#False#2017/1/1 0:00:00#True#字段4 #True#0\",\"ParamsSaveValue\":\"B0(0x20060001);B4(0x3900);B6(0);B7(0xAA);B8(0xAA)\",\"Uuid\":\"字段5\",\"D329Info\":{\"typeIndex\":\"0\",\"taskID\":\"0\",\"startNo\":\"0\",\"endNo\":\"0\",\"ZlLists\":[]},\"TCS439Info\":{\"ZlLists\":[]}}";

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
