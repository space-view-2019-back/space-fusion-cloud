package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.CharsetUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ZipUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.model.bo.OrbitalCtlParamCfg;
import com.ht.cloud.model.dto.GenerateOrbitalCtlPlanDTO;
import com.ht.cloud.model.dto.OrbitalCtlAutoCalcParamDTO;
import com.ht.cloud.model.dto.OrbitalCtlManualCalcParamDTO;
import com.ht.cloud.model.dto.QueryOrbitalCtlCalcDTO;
import com.ht.cloud.model.dto.algorithmCalc.OutsideCallBackParamDataDTO;
import com.ht.cloud.model.entity.BAlnesOrbitCtl;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.ht.cloud.model.vo.OrbitCtlPlanVO;
import com.ht.cloud.service.IBAlnesOrbitCtlService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IBTelemetryPlanService;
import com.ht.cloud.service.IRAlgorithmSatelliteService;
import com.ht.cloud.thread.AlnesOrbitControlThread;
import com.sf.api.dto.space.ManualSatelliteDTO;
import com.sf.api.feign.SatBasicFeignService;
import com.sf.api.feign.SatSpaceDynamicsFeignService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 轨控接口
 */
@SatPermission(apiDesc = "轨控接口", satellite = true)
@Slf4j
@RestController
@RequestMapping("/alnesOrbitCtl")
public class AlnesOrbitCtlController {

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private SatBasicFeignService satBasicFeignService;

    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    @Autowired
    private IBAlnesOrbitCtlService alnesOrbitCtlService;

    @Autowired
    private SatSpaceDynamicsFeignService satSpaceDynamicsFeignService;

    @Autowired
    private IRAlgorithmSatelliteService algorithmSatelliteService;

    /**
     * 自动计算轨控计划
     *
     * @param telemetryPlanId 遥测计划ID
     * @return 返回计算结果
     */
    @SatPermission(apiDesc = "自动计算轨控计划", satellite = true)
    @PostMapping("/autoCalc")
    public CommonResponse<?> autoCalc(@RequestParam("telemetryPlanId") Long telemetryPlanId) {
        log.info("【自动】轨控计划判定请求 {}", telemetryPlanId);
        BTelemetryPlan telemetryPlan = telemetryPlanService.getById(telemetryPlanId);
        if (ObjectUtil.isNull(telemetryPlan)) {
            return CommonResponse.error("自动计算轨控计划 未匹配到圈次");
        }
        Long satelliteId = telemetryPlan.getSatelliteId();
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            try {
                log.info("【自动】组网轨控调用失败 {}", satelliteId);
                satSpaceDynamicsFeignService.manualEndPlan(new ManualSatelliteDTO(satelliteId, telemetryPlan.getId()));
            } catch (Exception e) {
                log.error("【组网轨控调用失败】", e);
            }
        });
        VirtualThreadExecutorSingleton.getInstance().execute(()->{
            OutsideCallBackParamDataDTO outsideCallBackParamDataDTO = new OutsideCallBackParamDataDTO();
            outsideCallBackParamDataDTO.setSatelliteId(satelliteId);
            outsideCallBackParamDataDTO.setTelemetryActualStartTime(telemetryPlan.getActualStartTime());
            outsideCallBackParamDataDTO.setTelemetryActualEndTime(telemetryPlan.getActualEndTime());
            algorithmSatelliteService.outsideCallBack(outsideCallBackParamDataDTO);
        });
        Map<Long, OrbitalCtlParamCfg> ctlParamCfgMap = JacksonUtil.jsonToMap(getConfig(), Long.class, OrbitalCtlParamCfg.class);
        OrbitalCtlParamCfg orbitalCtlParamCfg = ctlParamCfgMap.get(satelliteId);
        if (ObjectUtil.isNull(orbitalCtlParamCfg)) {
            log.info("【自动】未匹配到轨控配置 {}", satelliteId);
            return CommonResponse.error("未匹配到轨控配置");
        }
        BSatellite satellite = satelliteService.getById(telemetryPlan.getSatelliteId());
        orbitalCtlParamCfg.setManualCalc(false);
        orbitalCtlParamCfg.setCreateBy("系统");
        VirtualThreadExecutorSingleton.getInstance().execute(new AlnesOrbitControlThread(telemetryPlan, satellite, orbitalCtlParamCfg));
        return CommonResponse.success();
    }

    /**
     * 获取轨控配置
     *
     * @return 返回配置信息
     */
    private String getConfig() {
        return satBasicFeignService.customDictGet(SatCustomDictGlobalConstant.ALNES_ORBIT_CTL_CFG).getInfo();
    }

    /**
     * 手动计算轨控计划
     *
     * @param orbitalCtlManualCalcParamDTO 轨控手动计算参数DTO
     * @return 返回计算结果
     */
    @SatPermission(apiDesc = "手动计算轨控计划", satellite = true)
    @PostMapping("/manualCalc")
    public CommonResponse<?> manualCalc(@RequestBody @Valid OrbitalCtlManualCalcParamDTO orbitalCtlManualCalcParamDTO) {
        log.info("【手动】轨控计划判定请求 {}", JacksonUtil.toJsonString(orbitalCtlManualCalcParamDTO));
        Map<Long, OrbitalCtlParamCfg> ctlParamCfgMap = JacksonUtil.jsonToMap(getConfig(), Long.class, OrbitalCtlParamCfg.class);
        orbitalCtlManualCalcParamDTO.getSatelliteIds().forEach(satelliteId -> {
            OrbitalCtlParamCfg orbitalCtlParamCfg = ctlParamCfgMap.get(satelliteId);
            if (ObjectUtil.isNull(orbitalCtlParamCfg)) {
                log.info("【手动】未匹配到轨控配置 {}", satelliteId);
                return;
            }
            orbitalCtlParamCfg.setAutoCalcParam(orbitalCtlManualCalcParamDTO);
            orbitalCtlParamCfg.setCreateBy(SpaceFusionStpUtil.getLoginInfo().getUsername());
            BSatellite satellite = satelliteService.getById(satelliteId);
            VirtualThreadExecutorSingleton.getInstance().execute(new AlnesOrbitControlThread(satellite, orbitalCtlParamCfg));
        });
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
    public CommonResponse<Page<BAlnesOrbitCtl>> listPage(@RequestBody @Valid QueryOrbitalCtlCalcDTO orbitalCtlCalcDTO) {
        Page<BAlnesOrbitCtl> alnesOrbitCtlPage = alnesOrbitCtlService.listPage(orbitalCtlCalcDTO);
        alnesOrbitCtlPage.getRecords().forEach(item -> {
            if (StrUtil.isNotBlank(item.getPlanDetail())) {
                item.setPlanList(JacksonUtil.jsonToList(item.getPlanDetail(), OrbitCtlPlanVO.class));
            }
            item.setSatelliteName(CacheManager.getBSatelliteCnName(item.getSatelliteId()));
        });
        return CommonResponse.success(alnesOrbitCtlPage);
    }

    /**
     * 生成轨控计划文件
     *
     * @param generateOrbitalCtlPlanDTO 生成轨控计划DTO
     * @param response HTTP响应对象
     * @return 返回生成结果
     */
    @SatPermission(apiDesc = "生成轨控计划文件", satellite = true)
    @PostMapping("/generateFile")
    public CommonResponse<?> generateFile(@RequestBody @Valid GenerateOrbitalCtlPlanDTO generateOrbitalCtlPlanDTO, HttpServletResponse response) {
        BAlnesOrbitCtl alnesOrbitCtl = alnesOrbitCtlService.getById(generateOrbitalCtlPlanDTO.getDataId());
        if (ObjectUtil.isNull(alnesOrbitCtl)) {
            return CommonResponse.error("dataId error");
        }
        List<OrbitCtlPlanVO> planVOList = JacksonUtil.jsonToList(alnesOrbitCtl.getPlanDetail(), OrbitCtlPlanVO.class);
        if (StrUtil.isNotBlank(generateOrbitalCtlPlanDTO.getKey())) {
            planVOList.removeIf(item -> !item.getFileName().equals(generateOrbitalCtlPlanDTO.getKey()));
        }
        if (CollectionUtil.isEmpty(planVOList)) {
            return CommonResponse.error("key error");
        }

        Map<Long, OrbitalCtlParamCfg> ctlParamCfgMap = JacksonUtil.jsonToMap(getConfig(), Long.class, OrbitalCtlParamCfg.class);
        OrbitalCtlParamCfg orbitalCtlParamCfg = ctlParamCfgMap.get(alnesOrbitCtl.getSatelliteId());
        if (ObjectUtil.isNull(orbitalCtlParamCfg)) {
            log.info("【generateFile】未匹配到轨控配置 {}", alnesOrbitCtl.getSatelliteId());
            return CommonResponse.error("未匹配到轨控配置");
        }

        String baseDir = CacheManager.getTempPath() + planVOList.get(0).getSatName() + "T" + LocalDateTimeUtil.format(alnesOrbitCtl.getCreateAt(), DatePattern.PURE_DATETIME_PATTERN);
        File baseDirFile = new File(baseDir);
        baseDirFile.mkdirs();
        planVOList.forEach(item -> {
            // 定义完整的文件路径
            File file = new File(baseDir, item.getFileName());

            /**
             * 字段1	卫星代号		CS201卫星填充：C1 CS202卫星填充：C2
             * 字段2	目的地址		CS201卫星填充：0045 CS202卫星填充：0085
             * 字段3	指令执行时刻	YYYY-MM-DDTHH:MM:SS	2025-05-30T01:02:03
             * 字段4	指令执行时刻	YYYY/MM/DD HH:MM:SS	2025/05/30 01:02:03
             * 字段5	UUID
             */
            String fileData = ALNES_INS_FMT.replaceAll("字段1", orbitalCtlParamCfg.getSatName())
                    .replaceAll("字段2", orbitalCtlParamCfg.getTarAddr())
                    .replaceAll("字段3", LocalDateTimeUtil.format(item.getElectricStartTime(), "yyyy-MM-dd'T'HH:mm:ss"))
                    .replaceAll("字段4", LocalDateTimeUtil.format(item.getElectricStartTime(), "yyyy/MM/dd HH:mm:ss"))
                    .replaceAll("字段5", IdUtil.fastSimpleUUID());

            // 使用Hutool写入文件，指定UTF-8编码以支持中文
            FileUtil.writeString(fileData, file, CharsetUtil.CHARSET_UTF_8);
            log.info("已生成文件: {}", file.getPath());
        });
        // ZipUtil.zip可以将一个文件或目录压缩，这里我们直接压缩整个目录
        File zipFile = ZipUtil.zip(baseDir, CharsetUtil.CHARSET_UTF_8);
        baseDirFile.delete();
        try {
            outFile(response, zipFile);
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


    public static void main(String[] args) {

        System.out.println(IdUtil.fastSimpleUUID());
        Map<Long, OrbitalCtlParamCfg> ctlParamCfgMap = new HashMap<>();

        OrbitalCtlParamCfg orbitalCtlParamCfg1 = new OrbitalCtlParamCfg();
        Map<String, String> pramsMap1 = new HashMap<>();
        pramsMap1.put("semiMajorAxis", "ZG001");
        pramsMap1.put("eccentricityX", "ZG006");
        pramsMap1.put("eccentricityY", "ZG008");
        pramsMap1.put("latitudeAngle", "ZG011");
        pramsMap1.put("epochMoment", "ZG014");

        orbitalCtlParamCfg1.setPramsMap(pramsMap1);
        orbitalCtlParamCfg1.setPackageId(Long.parseLong("1876462706898673686"));

        OrbitalCtlAutoCalcParamDTO autoCalcParam1 = new OrbitalCtlAutoCalcParamDTO(2400, 10, 2);
        orbitalCtlParamCfg1.setAutoCalcParam(autoCalcParam1);

        orbitalCtlParamCfg1.setSatName("C1");
        orbitalCtlParamCfg1.setAbsLatAngle(10.0);
        orbitalCtlParamCfg1.setTp(208);


        OrbitalCtlParamCfg orbitalCtlParamCfg2 = new OrbitalCtlParamCfg();
        Map<String, String> pramsMap2 = new HashMap<>();
        pramsMap2.put("semiMajorAxis", "ZG001");
        pramsMap2.put("eccentricityX", "ZG006");
        pramsMap2.put("eccentricityY", "ZG008");
        pramsMap2.put("latitudeAngle", "ZG011");
        pramsMap2.put("epochMoment", "ZG014");

        orbitalCtlParamCfg2.setPramsMap(pramsMap2);
        orbitalCtlParamCfg2.setPackageId(Long.parseLong("1876462673302298644"));

        OrbitalCtlAutoCalcParamDTO autoCalcParam2 = new OrbitalCtlAutoCalcParamDTO(3000, 10, 2);
        orbitalCtlParamCfg2.setAutoCalcParam(autoCalcParam2);

        orbitalCtlParamCfg2.setSatName("C2");
        orbitalCtlParamCfg2.setAbsLatAngle(10.0);
        orbitalCtlParamCfg2.setTp(208);

        ctlParamCfgMap.put(Long.parseLong("1869660260524318720"), orbitalCtlParamCfg1);
        ctlParamCfgMap.put(Long.parseLong("1873897065939390464"), orbitalCtlParamCfg2);

        System.out.println(JacksonUtil.toJsonString(ctlParamCfgMap));
    }

}
