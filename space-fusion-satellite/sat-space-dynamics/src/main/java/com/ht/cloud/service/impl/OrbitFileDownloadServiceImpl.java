package com.ht.cloud.service.impl;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.CharsetUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ZipUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.model.bo.formation.*;
import com.ht.cloud.model.dto.formation.*;
import com.ht.cloud.model.entity.BSatelliteFormationParam;
import com.ht.cloud.model.entity.BAlnesOrbitCtl;
import com.ht.cloud.model.enums.OrbitDownloadTypeEnum;
import com.ht.cloud.model.enums.SatelliteFormationParamTypeEnum;
import com.ht.cloud.service.IBAlnesOrbitCtlService;
import com.ht.cloud.service.IBSatelliteFormationParamService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IOrbitFileDownloadService;
import com.ht.cloud.utils.GnssOrbitPropagatorUtil;
import com.ht.cloud.utils.SatelliteFormationUtil;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.HWOBSUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.File;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 轨控文件下载服务实现
 * <p>
 * 职责：
 * 1. 提供单文件生成方法（由 Controller 在原有单条下载逻辑中复用）
 * 2. 批量下载任务提交与查询
 * 3. @Scheduled 定期消费 Redis 队列，生成 zip 并上传华为 OBS
 * </p>
 */
@Slf4j
@Service
public class OrbitFileDownloadServiceImpl implements IOrbitFileDownloadService {

    private static final String OBS_BUCKET      = "space-fusion-tmp";
    private static final String OBS_PATH_PREFIX = "file/";
    /** zip 内：未使用 forecastData 的文件目录名 */
    private static final String FOLDER_FIRST    = "首批轨控";
    /** zip 内：使用 forecastData 的文件目录名 */
    private static final String FOLDER_FORECAST = "预报周期内";

    @Autowired
    private IBSatelliteService satelliteService;
    @Autowired
    private IBSatelliteFormationParamService satelliteFormationParamService;
    @Autowired
    private IBAlnesOrbitCtlService alnesOrbitCtlService;
    @Autowired
    private IRedisService redisService;

    // ============================= 单文件生成（供 Controller 复用） =============================

    @Override
    public File generateOrbitTxtFile(BAlnesOrbitCtl alnesOrbitCtl, OrbitControlPlanConfig planConfig,
                                     boolean forecastData, String outDir) {
        String catalogNumber = CacheManager.getSatellite(alnesOrbitCtl.getSatelliteId()).getCatalogNumber() + "U";
        String fileName = String.format("%s_%s_%s_%s_%s.txt",
                "01", catalogNumber, "HTQXLSJ",
                "B" + LocalDateTimeUtil.format(alnesOrbitCtl.getStartTime(), "yyyyMMdd_HHmmss"), "KQ");

        SatelliteGnssData satelliteGnssData = JacksonUtil.parseObject(
                alnesOrbitCtl.getConditionDetail().getFirstPlan().getLocalOrbit().getLastGnssData(),
                SatelliteGnssData.class);
        LocalDateTime tarTime = alnesOrbitCtl.getConditionDetail().getFirstPlan()
                .getFureq13OrbitControlResult().getIgnitionTimings().getLast()
                .getIgnitionEndTime().plusDays(planConfig.getEmgRptCyc());

        if (forecastData
                && ObjectUtil.isNotNull(alnesOrbitCtl.getConditionDetail().getForecastPlan())
                && ObjectUtil.isNotNull(alnesOrbitCtl.getConditionDetail().getForecastPlan().getFureq13OrbitControlResult())) {
            tarTime = alnesOrbitCtl.getConditionDetail().getForecastPlan()
                    .getFureq13OrbitControlResult().getIgnitionTimings().getLast()
                    .getIgnitionEndTime().plusDays(planConfig.getEmgRptCyc());
        }

        List<SatelliteGnssData> dataList = GnssOrbitPropagatorUtil.propagateOrbit(
                satelliteGnssData, 1, tarTime,
                satelliteService.getSatelliteExpInfo(alnesOrbitCtl.getSatelliteId()).getFactoryParameters());

        FileUtil.mkdir(outDir);
        String outPath = outDir + File.separator + fileName;
        SatelliteFormationUtil.generateOrbitTxt(
                satelliteGnssData.getTimeFmt(LocalDateTime.now()), catalogNumber, dataList, outPath);
        return new File(outPath);
    }

    @Override
    public File generateOrbitListenExcelFile(BAlnesOrbitCtl alnesOrbitCtl, boolean forecastData, String outDir) {
        String catalogNumber = CacheManager.getSatellite(alnesOrbitCtl.getSatelliteId()).getCatalogNumber();
        String fileName = String.format("微厘空间组网卫星轨道控制活动监管记录表_%s.xlsx", catalogNumber);

        OrbitListenExcelData listenExcelData = new OrbitListenExcelData();
        listenExcelData.setSeq(1);
        listenExcelData.setNoradId(catalogNumber);
        if (forecastData
                && ObjectUtil.isNotNull(alnesOrbitCtl.getConditionDetail().getForecastPlan())
                && ObjectUtil.isNotNull(alnesOrbitCtl.getConditionDetail().getForecastPlan().getFureq13OrbitControlResult())) {
            listenExcelData.addResult(
                    alnesOrbitCtl.getConditionDetail().getFirstPlan().getLocalOrbit(),
                    alnesOrbitCtl.getConditionDetail().getForecastPlan().getFureq13OrbitControlResult());
        } else {
            listenExcelData.addResult(
                    alnesOrbitCtl.getConditionDetail().getFirstPlan().getLocalOrbit(),
                    alnesOrbitCtl.getConditionDetail().getFirstPlan().getFureq13OrbitControlResult());
        }
        listenExcelData.setFlameoutTime(
                listenExcelData.getFlameoutTime().substring(0, listenExcelData.getFlameoutTime().length() - 2));
        listenExcelData.setIgnitionTime(
                listenExcelData.getIgnitionTime().substring(0, listenExcelData.getIgnitionTime().length() - 2));
        listenExcelData.setTheoreticalFuelConsumptionValue(
                listenExcelData.getTheoreticalFuelConsumption().toString());

        FileUtil.mkdir(outDir);
        String outPath = outDir + File.separator + fileName;
        SatelliteFormationUtil.generateOrbitListenExcel(outPath, List.of(listenExcelData));
        return new File(outPath);
    }

    @Override
    public File generateCtlFile(BAlnesOrbitCtl alnesOrbitCtl, OrbitControlPlanConfig planConfig,
                                OrbitalFormationParamCfg formationParamCfg, boolean forecastData, String outDir) {
        FUREQ13_OrbitControlResultDTO fureq13OrbitControlResult =
                alnesOrbitCtl.getConditionDetail().getFirstPlan().getFureq13OrbitControlResult();
        if (forecastData
                && ObjectUtil.isNotNull(alnesOrbitCtl.getConditionDetail().getForecastPlan())
                && ObjectUtil.isNotNull(alnesOrbitCtl.getConditionDetail().getForecastPlan().getFureq13OrbitControlResult())) {
            fureq13OrbitControlResult =
                    alnesOrbitCtl.getConditionDetail().getForecastPlan().getFureq13OrbitControlResult();
        }

        String sateCode = planConfig.getSateCode();
        FUREQ13_IgnitionTimingDTO fureq13IgnitionTimingDTO =
                fureq13OrbitControlResult.getIgnitionTimings().getFirst();

        String INS_FMT_1_1, INS_FMT_1_2;
        if (formationParamCfg.getInsTmpSatelliteIds().contains(alnesOrbitCtl.getSatelliteId())) {
            // CS210（C0018）
            INS_FMT_1_1 = "{\"SatName\":\"字段1\",\"XTLB\":\"D-星务间接指令\",\"JDH\":\"字段2\",\"ZXSBBH\":\"16\",\"ZLDH\":\"D1404\",\"ZLMC\":\"字段1-设定推进时长\",\"ZLBH\":\"1404\",\"SFZJZL\":\"0\",\"SFDC\":\"1\",\"CSCD\":\"9\",\"CSLX\":\"B0(1,32,4,参数1);B4(1,8,4,参数2);B6(3,16,4,推进时长<10-6000s>);B7(1,8,4,参数3);B8(1,8,4,参数5);\",\"ZLNR\":\"B0(20060001);B4(39);B7(99);B8(AA);\",\"SFXYZH\":null,\"ZHGS\":null,\"ISWhiteList\":null,\"SPRCJ\":\"1\",\"ZXRGS\":\"1\",\"SatId\":0,\"ZHH\":\"15\",\"ZLJG\":\"3\",\"fileName\":null,\"IsShenPSelect\":false,\"IsSendSelect\":true,\"centre_sendtime\":\"2017-01-01T00:00:00\",\"station_sendtime\":\"2017-01-01T00:00:00\",\"satellite_executetime\":\"字段3\",\"send_station\":\"自动选站\",\"freq\":\"S频段\",\"reSendCount\":\"0\",\"AllParamsNameValue\":{\"参数1\":\"0x20060001\",\"参数2\":\"0x39\",\"推进时长<10-6000s>\":\"字段4\",\"参数3\":\"0x99\",\"参数5\":\"0xAA\"},\"SendZZValue\":[[252,1,0,0,2,1,33,0,193,128,0,0,229,1,0,0,121,200,6,0,128,2,0,0,171,0,0,0,193,128,1,0,0,0,0,0,0,0,0,0,0,0,0,143,4,22,124,5,85,229,1,64,200,6,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,9,0,1,32,6,0,1,57,7,8,153,170]],\"CommonSaveValue\":\"False#True#0#0#2#0#1#0#False#2017/1/1 0:00:00#False#2017/1/1 0:00:00#True#字段5#True#0\",\"ParamsSaveValue\":\"B0(0x20060001);P0();B4(0x39);P4();B6(字段4);P6();B7(0x99);P7();B8(0xAA);P8()\",\"Uuid\":\"字段6\",\"D329Info\":{\"typeIndex\":\"0\",\"taskID\":\"0\",\"startNo\":\"0\",\"endNo\":\"0\",\"ZlLists\":[]},\"TCS439Info\":{\"ZlLists\":[]}}";
            INS_FMT_1_2 = "{\"SatName\":\"字段1\",\"XTLB\":\"D-星务间接指令\",\"JDH\":\"字段2\",\"ZXSBBH\":\"16\",\"ZLDH\":\"D1400\",\"ZLMC\":\"字段1-电推点火功能启动设置\",\"ZLBH\":\"1400\",\"SFZJZL\":\"0\",\"SFDC\":\"1\",\"CSCD\":\"9\",\"CSLX\":\"B0(1,32,4,参数1);B4(1,16,4,参数2);B6(2,8,4,使能设置);B7(1,8,4,参数3);B8(1,8,4,参数5);\",\"ZLNR\":\"B0(20060001);B4(3900);B6(<0x66:电推点火功能启动>,<0x99:电推点火功能关闭>);B7(AA);B8(AA);\",\"SFXYZH\":null,\"ZHGS\":null,\"ISWhiteList\":null,\"SPRCJ\":\"1\",\"ZXRGS\":\"1\",\"SatId\":0,\"ZHH\":\"15\",\"ZLJG\":\"3\",\"fileName\":null,\"IsShenPSelect\":false,\"IsSendSelect\":true,\"centre_sendtime\":\"2017-01-01T00:00:00\",\"station_sendtime\":\"2017-01-01T00:00:00\",\"satellite_executetime\":\"字段7\",\"send_station\":\"自动选站\",\"freq\":\"S频段\",\"reSendCount\":\"0\",\"AllParamsNameValue\":{\"参数1\":\"0x20060001\",\"参数2\":\"0x3900\",\"使能设置\":\"0x66\",\"参数3\":\"0xAA\",\"参数5\":\"0xAA\"},\"SendZZValue\":[[252,1,0,0,2,1,33,0,193,128,0,0,229,1,0,0,117,200,6,0,128,2,0,0,171,0,0,0,193,128,1,0,0,0,0,0,0,0,0,0,0,0,0,143,4,22,120,5,85,229,1,184,200,6,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,9,0,1,32,6,0,1,57,0,102,170,170]],\"CommonSaveValue\":\"False#True#0#0#2#0#1#0#False#2017/1/1 0:00:00#False#2017/1/1 0:00:00#True#字段8#True#0\",\"ParamsSaveValue\":\"B0(0x20060001);P0();B4(0x3900);P4();B6(0);B7(0xAA);P7();B8(0xAA);P8()\",\"Uuid\":\"字段9\",\"D329Info\":{\"typeIndex\":\"0\",\"taskID\":\"0\",\"startNo\":\"0\",\"endNo\":\"0\",\"ZlLists\":[]},\"TCS439Info\":{\"ZlLists\":[]}}";
        } else {
            // CS203~CS209（C11~C17）
            INS_FMT_1_1 = "{\"SatName\":\"字段1\",\"XTLB\":\"D-控制数据块\",\"JDH\":\"字段2\",\"ZXSBBH\":\"27\",\"ZLDH\":\"D827\",\"ZLMC\":\"字段1-电推推进时长设定\",\"ZLBH\":\"827\",\"SFZJZL\":\"0\",\"SFDC\":\"1\",\"CSCD\":null,\"CSLX\":\"B0(1,8,0,指令长度);B2(1,8,0,指令识别字);B4(3,32,0,推进开机预约时长<0-864000s>);B8(1,24,0,固定填充);\",\"ZLNR\":\"B0(05);B2(50);B8(AAAAAA);\",\"SFXYZH\":\"1\",\"ZHGS\":\"B4(<G*100>);\",\"ISWhiteList\":null,\"SPRCJ\":\"1\",\"ZXRGS\":\"1\",\"SatId\":0,\"ZHH\":\"15\",\"ZLJG\":\"3\",\"fileName\":null,\"IsShenPSelect\":false,\"IsSendSelect\":true,\"centre_sendtime\":\"2017-01-01T00:00:00\",\"station_sendtime\":\"2017-01-01T00:00:00\",\"satellite_executetime\":\"字段3\",\"send_station\":\"自动选站\",\"freq\":\"S频段\",\"reSendCount\":\"0\",\"AllParamsNameValue\":{\"指令长度\":\"0x05\",\"指令识别字\":\"0x50\",\"推进开机预约时长<0-864000s>\":\"字段4\",\"固定填充\":\"0xAAAAAA\"},\"SendZZValue\":[[252,1,0,0,2,1,33,0,193,128,0,0,229,1,0,0,43,28,7,0,128,2,0,0,171,0,0,0,193,128,1,0,0,0,0,0,0,0,0,0,0,0,0,207,2,39,59,3,85,229,1,16,22,7,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,9,0,1,5,80,0,1,212,192,170,170,170]],\"CommonSaveValue\":\"False#True#0#0#2#0#1#0#False#2017/1/1 0:00:00#False#2017/1/1 0:00:00#True#字段5#True#0\",\"ParamsSaveValue\":\"B0(0x05);P0();B2(0x50);P2();B4(字段4);P4();B8(0xAAAAAA);P8()\",\"Uuid\":\"字段6\",\"D329Info\":{\"typeIndex\":\"0\",\"taskID\":\"0\",\"startNo\":\"0\",\"endNo\":\"0\",\"ZlLists\":[]},\"TCS439Info\":{\"ZlLists\":[]}}";
            INS_FMT_1_2 = "{\"SatName\":\"字段1\",\"XTLB\":\"D-控制数据块\",\"JDH\":\"字段2\",\"ZXSBBH\":\"27\",\"ZLDH\":\"D826\",\"ZLMC\":\"字段1-电推自主运行模式切换\",\"ZLBH\":\"826\",\"SFZJZL\":\"0\",\"SFDC\":\"1\",\"CSCD\":null,\"CSLX\":\"B0(1,8,0,指令长度);B2(2,8,0,模式字);B4(3,24,0,推进开机预约时长<0-167772s>);B6(1,8,0,指令识别字);B7(1,24,0,固定填充);\",\"ZLNR\":\"B0(05);B2(<0x40:切电推进模式>,<0x41:切阳极电流-闭环调压自主运行模式>);B6(FF);B7(AAAAAA);\",\"SFXYZH\":\"1\",\"ZHGS\":\"B4(<G*100>);\",\"ISWhiteList\":null,\"SPRCJ\":\"1\",\"ZXRGS\":\"1\",\"SatId\":0,\"ZHH\":\"15\",\"ZLJG\":\"3\",\"fileName\":null,\"IsShenPSelect\":false,\"IsSendSelect\":true,\"centre_sendtime\":\"2017-01-01T00:00:00\",\"station_sendtime\":\"2017-01-01T00:00:00\",\"satellite_executetime\":\"字段7\",\"send_station\":\"自动选站\",\"freq\":\"S频段\",\"reSendCount\":\"0\",\"AllParamsNameValue\":{\"指令长度\":\"0x05\",\"模式字\":\"0x41\",\"推进开机预约时长<0-167772s>\":\"0\",\"指令识别字\":\"0xFF\",\"固定填充\":\"0xAAAAAA\"},\"SendZZValue\":[[252,1,0,0,2,1,33,0,193,128,0,0,229,1,0,0,60,28,7,0,128,2,0,0,171,0,0,0,193,128,1,0,0,0,0,0,0,0,0,0,0,0,0,207,2,39,58,3,85,229,1,60,23,7,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,9,0,1,5,65,0,0,0,255,170,170,170]],\"CommonSaveValue\":\"False#True#0#0#2#0#1#0#False#2017/1/1 0:00:00#False#2017/1/1 0:00:00#True#字段8#True#0\",\"ParamsSaveValue\":\"B0(0x05);P0();B2(1);B4(0);P4();B6(0xFF);P6();B7(0xAAAAAA);P7()\",\"Uuid\":\"字段9\",\"D329Info\":{\"typeIndex\":\"0\",\"taskID\":\"0\",\"startNo\":\"0\",\"endNo\":\"0\",\"ZlLists\":[]},\"TCS439Info\":{\"ZlLists\":[]}}";
        }

        String fileName = String.format("%sMP%s.txt", sateCode,
                LocalDateTimeUtil.format(fureq13IgnitionTimingDTO.getThrusterStartTime(), "yyyyMMddHHmmss"));
        List<String> insList = new ArrayList<>();
        String timeFmt1 = "yyyy-MM-dd'T'HH:mm:ss", timeFmt2 = "yyyy/MM/dd HH:mm:ss";
        final String FMT_1_1 = INS_FMT_1_1;
        final String FMT_1_2 = INS_FMT_1_2;
        fureq13OrbitControlResult.getIgnitionTimings().forEach(item -> {
            String fileData1 = FMT_1_1
                    .replaceAll("字段1", sateCode)
                    .replaceAll("字段2", planConfig.getInsAddr())
                    .replaceAll("字段3", LocalDateTimeUtil.format(item.getThrusterStartTime().minusSeconds(3), timeFmt1))
                    .replaceAll("字段4", String.valueOf(item.getIgnitionSec()))
                    .replaceAll("字段5", LocalDateTimeUtil.format(item.getThrusterStartTime().minusSeconds(3), timeFmt2))
                    .replaceAll("字段6", IdUtil.fastSimpleUUID())
                    .replaceAll("字段7", LocalDateTimeUtil.format(item.getThrusterStartTime(), timeFmt1))
                    .replaceAll("字段8", LocalDateTimeUtil.format(item.getThrusterStartTime(), timeFmt2))
                    .replaceAll("字段9", IdUtil.fastSimpleUUID());
            insList.add(fileData1);

            String fileData2 = FMT_1_2
                    .replaceAll("字段1", sateCode)
                    .replaceAll("字段2", planConfig.getInsAddr())
                    .replaceAll("字段3", LocalDateTimeUtil.format(item.getThrusterStartTime().minusSeconds(3), timeFmt1))
                    .replaceAll("字段4", String.valueOf(item.getIgnitionSec()))
                    .replaceAll("字段5", LocalDateTimeUtil.format(item.getThrusterStartTime().minusSeconds(3), timeFmt2))
                    .replaceAll("字段6", IdUtil.fastSimpleUUID())
                    .replaceAll("字段7", LocalDateTimeUtil.format(item.getThrusterStartTime(), timeFmt1))
                    .replaceAll("字段8", LocalDateTimeUtil.format(item.getThrusterStartTime(), timeFmt2))
                    .replaceAll("字段9", IdUtil.fastSimpleUUID());
            insList.add(fileData2);
        });

        FileUtil.mkdir(outDir);
        File dataFile = new File(outDir, fileName);
        FileUtil.writeUtf8Lines(insList, dataFile);
        return dataFile;
    }

    // ============================= 批量下载任务管理 =============================

    @Override
    public String submitBatchDownload(BatchOrbitDownloadDTO dto) {
        String taskId = IdUtil.fastSimpleUUID();
        OrbitDownloadTaskBO task = new OrbitDownloadTaskBO();
        task.setTaskId(taskId);
        task.setItems(dto.getItems());
        task.setStatus(OrbitDownloadTaskBO.STATUS_PENDING);
        task.setCreateTime(LocalDateTime.now());

        String taskKey = String.format(SatRedisGlobalConstant.STRING_SMC_DYNAMICS_ORBIT_DOWNLOAD_TASK, taskId);
        redisService.set(taskKey, JacksonUtil.toJsonString(task),
                SatRedisGlobalConstant.DYNAMICS_ORBIT_DOWNLOAD_TASK_TTL_SEC);
        redisService.lPush(SatRedisGlobalConstant.LIST_SMC_DYNAMICS_ORBIT_DOWNLOAD_QUEUE, taskId);
        redisService.lPush(SatRedisGlobalConstant.LIST_SMC_DYNAMICS_ORBIT_DOWNLOAD_TASK_INDEX, taskId);
        log.info("批量下载任务已提交 taskId={} items={}", taskId, dto.getItems().size());
        return taskId;
    }

    @Override
    public List<OrbitDownloadTaskBO> getBatchDownloadList() {
        List<Object> ids = redisService.lGetAll(
                SatRedisGlobalConstant.LIST_SMC_DYNAMICS_ORBIT_DOWNLOAD_TASK_INDEX);
        List<OrbitDownloadTaskBO> result = new ArrayList<>();
        if (ObjectUtil.isEmpty(ids)) {
            return result;
        }
        for (Object id : ids) {
            if (id == null) continue;
            String taskKey = String.format(
                    SatRedisGlobalConstant.STRING_SMC_DYNAMICS_ORBIT_DOWNLOAD_TASK, id.toString());
            Object taskJson = redisService.get(taskKey);
            if (taskJson == null) continue;
            OrbitDownloadTaskBO task = JacksonUtil.parseObject(taskJson.toString(), OrbitDownloadTaskBO.class);
            if (task != null) {
                result.add(task);
            }
        }
        return result;
    }

    // ============================= Redis 队列消费（每 3 秒执行一次，每次处理一条） =============================

    @Scheduled(fixedDelay = 3000)
    public void processQueueTask() {
        Object taskIdObj = redisService.lIndex(
                SatRedisGlobalConstant.LIST_SMC_DYNAMICS_ORBIT_DOWNLOAD_QUEUE, 0);
        if (taskIdObj == null) return;

        String taskId = taskIdObj.toString();
        String taskKey = String.format(
                SatRedisGlobalConstant.STRING_SMC_DYNAMICS_ORBIT_DOWNLOAD_TASK, taskId);

        Object taskJson = redisService.get(taskKey);
        if (taskJson == null) {
            // 任务已过期或不存在，直接移出队列
            redisService.ltrim(SatRedisGlobalConstant.LIST_SMC_DYNAMICS_ORBIT_DOWNLOAD_QUEUE, 1);
            return;
        }

        OrbitDownloadTaskBO task = JacksonUtil.parseObject(taskJson.toString(), OrbitDownloadTaskBO.class);
        if (task == null || !OrbitDownloadTaskBO.STATUS_PENDING.equals(task.getStatus())) {
            redisService.ltrim(SatRedisGlobalConstant.LIST_SMC_DYNAMICS_ORBIT_DOWNLOAD_QUEUE, 1);
            return;
        }

        // 标记为处理中，移出等待队列
        task.setStatus(OrbitDownloadTaskBO.STATUS_PROCESSING);
        redisService.set(taskKey, JacksonUtil.toJsonString(task),
                SatRedisGlobalConstant.DYNAMICS_ORBIT_DOWNLOAD_TASK_TTL_SEC);
        redisService.ltrim(SatRedisGlobalConstant.LIST_SMC_DYNAMICS_ORBIT_DOWNLOAD_QUEUE, 1);

        log.info("开始处理批量下载任务 taskId={}", taskId);
        try {
            String obsUrl = doGenerateAndUpload(task);
            task.setStatus(OrbitDownloadTaskBO.STATUS_DONE);
            task.setObsUrl(obsUrl);
            log.info("批量下载任务完成 taskId={} obsUrl={}", taskId, obsUrl);
        } catch (Exception e) {
            log.error("批量下载任务失败 taskId={}", taskId, e);
            task.setStatus(OrbitDownloadTaskBO.STATUS_FAILED);
            task.setErrorMsg(e.getMessage());
        }
        redisService.set(taskKey, JacksonUtil.toJsonString(task),
                SatRedisGlobalConstant.DYNAMICS_ORBIT_DOWNLOAD_TASK_TTL_SEC);
    }

    // ============================= 私有辅助方法 =============================

    /**
     * 根据任务定义生成所有文件 → 压缩为 zip → 上传 OBS → 返回预签名 URL
     */
    private String doGenerateAndUpload(OrbitDownloadTaskBO task) {
        String taskTempDir = CacheManager.getTempFilePath()
                + File.separator + "batch" + File.separator + task.getTaskId();

        for (OrbitDownloadItemBO item : task.getItems()) {
            BAlnesOrbitCtl alnesOrbitCtl = loadAlnesOrbitCtl(item.getDataId());

            String subFolder = item.isForecastData() ? FOLDER_FORECAST : FOLDER_FIRST;
            String outDir = taskTempDir + File.separator + subFolder;

            OrbitControlPlanConfig planConfig = null;
            OrbitalFormationParamCfg formationParamCfg = null;
            boolean needsPlanConfig = item.getTypes().contains(OrbitDownloadTypeEnum.TXT)
                    || item.getTypes().contains(OrbitDownloadTypeEnum.CTL);
            if (needsPlanConfig) {
                planConfig = loadPlanConfig(alnesOrbitCtl.getSatelliteId());
            }
            if (item.getTypes().contains(OrbitDownloadTypeEnum.CTL)) {
                formationParamCfg = satelliteFormationParamService.getGroupConfig();
            }

            for (OrbitDownloadTypeEnum type : item.getTypes()) {
                switch (type) {
                    case TXT:
                        generateOrbitTxtFile(alnesOrbitCtl, planConfig, item.isForecastData(), outDir);
                        break;
                    case EXCEL:
                        generateOrbitListenExcelFile(alnesOrbitCtl, item.isForecastData(), outDir);
                        break;
                    case CTL:
                        generateCtlFile(alnesOrbitCtl, planConfig, formationParamCfg,
                                item.isForecastData(), outDir);
                        break;
                    default:
                        log.warn("未知的下载文件类型: {}", type);
                }
            }
        }

        // 压缩整个任务目录（hutool ZipUtil.zip 会将目录本身打入 zip）
        File baseDir = new File(taskTempDir);
        File zipFile = ZipUtil.zip(baseDir, CharsetUtil.CHARSET_UTF_8);
        String zipFileName = task.getTaskId() + ".zip";
        task.setObsFileName(zipFileName);

        // 上传至华为 OBS，获取 7 天有效的预签名下载 URL
        String obsPath = OBS_PATH_PREFIX + zipFileName;
        String obsUrl = HWOBSUtil.multipartUpload(OBS_BUCKET, obsPath, zipFile,
                SatRedisGlobalConstant.DYNAMICS_ORBIT_DOWNLOAD_TASK_TTL_SEC);

        // 清理本地临时文件
        FileUtil.del(baseDir);
        FileUtil.del(zipFile);

        if (StrUtil.isBlank(obsUrl)) {
            throw new RuntimeException("上传 OBS 失败，taskId=" + task.getTaskId());
        }
        return obsUrl;
    }

    private BAlnesOrbitCtl loadAlnesOrbitCtl(Long dataId) {
        BAlnesOrbitCtl alnesOrbitCtl = alnesOrbitCtlService.lambdaQuery()
                .eq(BAlnesOrbitCtl::getId, dataId)
                .eq(BAlnesOrbitCtl::getStatus, 1)
                .last(SfCoreSystemGlobalConstant.LAST_ONE)
                .one();
        if (ObjectUtil.isNull(alnesOrbitCtl)) {
            throw new InvalidParamException("数据ID异常: " + dataId);
        }
        alnesOrbitCtl.setConditionDetail(
                JacksonUtil.parseObject(alnesOrbitCtl.getCondition(), OrbitControllerResultDTO.class));
        return alnesOrbitCtl;
    }

    private OrbitControlPlanConfig loadPlanConfig(Long satelliteId) {
        BSatelliteFormationParam localParam = satelliteFormationParamService.lambdaQuery()
                .eq(BSatelliteFormationParam::getSatelliteId, satelliteId)
                .eq(BSatelliteFormationParam::getType, SatelliteFormationParamTypeEnum.FORMATION_BASIC_PARAM)
                .isNotNull(BSatelliteFormationParam::getValueJson)
                .last(SfCoreSystemGlobalConstant.LAST_ONE)
                .one();
        if (ObjectUtil.isEmpty(localParam)) {
            throw new InvalidParamException("部署参数未配置");
        }
        OrbitControlPlanConfig planConfig = JacksonUtil.parseObject(
                localParam.getValueJson(), OrbitControlPlanConfig.class);
        if (ObjectUtil.isNull(planConfig) || StrUtil.isBlank(planConfig.getSateCode())) {
            throw new InvalidParamException("卫星标识未配置");
        }
        return planConfig;
    }
}
