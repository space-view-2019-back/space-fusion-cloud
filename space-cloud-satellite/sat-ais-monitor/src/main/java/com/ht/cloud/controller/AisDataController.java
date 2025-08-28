package com.ht.cloud.controller;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.Method;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.ais.AisExtractConfig;
import com.ht.cloud.model.bo.ais.AisHandleInfo;
import com.ht.cloud.model.dto.PushObsAisDto;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.AisSourceEnum;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.thread.AisDataHandleThread;
import com.ht.cloud.utils.*;
import com.obs.services.model.ObsObject;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.*;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 处理 AIS 数据相关的请求，包括数据推送和测试数据初始化等操作。
 */
@Slf4j
@RestController
@RequestMapping("/aisData")
public class AisDataController {

    @Autowired
    public IBSatelliteService satelliteService;

    /**
     * 处理通过 OBS 推送的 AIS 数据。
     *
     * @param obsAisDto 包含 AIS 数据的 DTO 对象
     * @return 返回一个表示操作结果的通用响应对象
     */
    @PostMapping("/pushByObs")
    public CommonResponse<?> pushByObs(@RequestBody @Valid PushObsAisDto obsAisDto) {
        log.info("playbackByObs AIS数据  ####{}", JacksonUtil.toJsonString(obsAisDto));
        AisExtractConfig aisExtractConfig = satelliteService.getAisExtractConfig(obsAisDto.getPath());
        ExecutorService executorService = ServiceUtil.instance.getNewSingleThreadPoolMap().get(aisExtractConfig.getSatEnName());
        if (ObjectUtil.isNotNull(executorService)) {
            executorService.execute(new AisDataHandleThread(AisHandleInfo.makeObs(aisExtractConfig, obsAisDto.getPath(), obsAisDto.getSourceType())));
        }
        return CommonResponse.success();
    }

    /**
     * 验证 TCP 连接的状态。
     *
     * @return 返回一个表示连接状态的通用响应对象
     */
    @GetMapping("/validTcp")
    public CommonResponse<?> validTcp() {
        return CommonResponse.success(!ServiceUtil.instance.getCxwNettyClient().isConnectInterrupted());
    }

    /**
     * 处理通过远程文件上传的 AIS 数据。
     *
     * @param file 上传的文件
     * @return 返回一个表示操作结果的通用响应对象
     */
    @RequestMapping("/pushByRemoteFile")
    public CommonResponse<?> pushByRemoteFile(@RequestParam MultipartFile file) {
        AisExtractConfig aisExtractConfig = satelliteService.getAisExtractConfig(file.getOriginalFilename());
        File tempFile = new File(ServiceUtil.instance.getTempPath() + file.getOriginalFilename());
        try {
            file.transferTo(tempFile);
            log.info("AIS文件接收成功 =>>>>{}", tempFile.getPath());
        } catch (IOException e) {
            return CommonResponse.errorMsg("AIS文件接收失败: " + file.getOriginalFilename());
        }
//        ExecutorService executorService = ServiceUtil.instance.getNewSingleThreadPoolMap().get(aisExtractConfig.getSatEnName());
//        if (ObjectUtil.isNotNull(executorService)) {
//            executorService.execute(new AisDataHandleThread(AisHandleInfo.makeLocal(aisExtractConfig, tempFile.getPath())));
//        }
        return CommonResponse.success();
    }

    //  /**
    //   * 触发测试数据的推送，并验证 TCP 连接的状态。
    //   *
    //   * @return 返回一个表示操作结果的通用响应对象
    //   */
    // @GetMapping("/pushTestData")
    // public CommonResponse<?> pushTestData() {
    //     CachedThreadPoolSingleton.getInstance().execute(() -> {
    //         initTestData();
    //     });
    //     return CommonResponse.success(!ServiceUtil.instance.getCxwNettyClient().isConnectInterrupted());
    // }

    /**
     * 初始化测试数据并将其推送到指定的接口。
     */
    private void initTestData() {
//        Date checkDate = DateUtil.toDate(LocalDateTimeUtil.parse("2024-08-28 11:27:11", DatePattern.NORM_DATETIME_PATTERN));
        Date checkDate = DateUtil.toDate(LocalDateTimeUtil.parse("2024-08-28 14:53:11", DatePattern.NORM_DATETIME_PATTERN));
//        Date  checkDate = DateUtil.toDate(LocalDateTimeUtil.parse("2024-08-28 00:00:00", DatePattern.NORM_DATETIME_PATTERN));
        List<ObsObject> obsObjList = HWOBSUtil.listObjects("qxsj-plat-ais", "dfh-ais", true);
        obsObjList.stream().filter(obsObject -> obsObject.getMetadata().getLastModified().after(checkDate)).forEach(obsObject -> {
            playByObs(new PushObsAisDto(obsObject.getObjectKey(), AisSourceEnum.TM_DATA));
//            aisDataController.pushByObs(pushObsAisDto);
        });
    }

    private static void playByObs(PushObsAisDto pushObsAisDto) {
        Method reqMethod = Method.POST;
        StringBuffer sb = new StringBuffer("https://backend.satmanager.qxsjcloud.com" + "/sat-ais-monitor/aisData/pushByObs");
        HttpRequest httpRequest = SatHttpUtil.createRequest(reqMethod, sb.toString());
        httpRequest.setUrl(sb.toString());
        String body = JacksonUtil.toJsonString(pushObsAisDto);
        httpRequest.body(body, "application/json");
        log.info("json 内容 {} ", body);
        httpRequest.setConnectionTimeout(10000);
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "vj6FG4JpUFVxEKYJXrwVSlTaR2krp8ZY5lzq6WAm8l4CG5Qg8mpySijoOGQIAo536BynFEJlD2O2wvYsLg96NQATekbIhxSl0ndGr0bYWJObOXsI19zlaF2tu74ey2A7");
        httpRequest.addHeaders(headers);
        log.info("接口UTL#{}", httpRequest.getUrl());
        HttpResponse response = httpRequest.execute();
        if (response.isOk()) {
            String ret = response.body();
            log.info("接口返回#{}", ret);
        }
    }

    public static void main(String[] args) {
        String satConfig = "[{\"id\":\"8\",\"enName\":\"QX01\",\"cnName\":\"滨湖号\",\"labelName\":\"QX0101\",\"alias\":\"001\"},{\"id\":\"18\",\"enName\":\"QX02\",\"cnName\":\"天目一号(03)\",\"labelName\":\"TM0101\",\"alias\":\"002\"},{\"id\":\"19\",\"enName\":\"QX03\",\"cnName\":\"天目一号(04)\",\"labelName\":\"TM0102\",\"alias\":\"003\"},{\"id\":\"16\",\"enName\":\"QX04\",\"cnName\":\"天目一号(01)\",\"labelName\":\"TM0103\",\"alias\":\"004\"},{\"id\":\"17\",\"enName\":\"QX05\",\"cnName\":\"天目一号(02)\",\"labelName\":\"TM0104\",\"alias\":\"005\"},{\"id\":\"20\",\"enName\":\"QX06\",\"cnName\":\"天目一号(05)\",\"labelName\":\"TM0105\",\"alias\":\"006\"},{\"id\":\"21\",\"enName\":\"QX07\",\"cnName\":\"天目一号(06)\",\"labelName\":\"TM0106\",\"alias\":\"007\"},{\"id\":\"1669529471370756097\",\"enName\":\"QX08\",\"cnName\":\"天目一号(07)\",\"labelName\":\"TM0107\",\"alias\":\"008\"},{\"id\":\"1669533018032275457\",\"enName\":\"QX09\",\"cnName\":\"天目一号(08)\",\"labelName\":\"TM0108\",\"alias\":\"009\"},{\"id\":\"1669533265940807681\",\"enName\":\"QX10\",\"cnName\":\"天目一号(09)\",\"labelName\":\"TM0109\",\"alias\":\"010\"},{\"id\":\"1669533294965391361\",\"enName\":\"QX11\",\"cnName\":\"天目一号(10)\",\"labelName\":\"TM0110\",\"alias\":\"011\"}]";
        Map<String, String> map = new HashMap<>();

        map.put("1669533294965391361", "YT03D");
        map.put("1669533265940807681", "YT03C");
        map.put("1669533018032275457", "YT03B");
        map.put("1669529471370756097", "YT03A");
        map.put("21", "YT1F");
        map.put("20", "YT1E");
        map.put("19", "YT1D");
        map.put("18", "YT1C");
        map.put("17", "YT1B");
        map.put("16", "YT1A");

        Set<String> set = new HashSet<>();
        set.add("YT0109_21551804_SC_20240828_232248_06142_0001_AIS.dat");
//        set.add("YT0109_21551806_SC_20240829_074301_06147_0001_AIS.dat");
//        set.add("YT0106_21551804_SC_20240828_200013_07984_0001_AIS.dat");
//        set.add("YT0105_21551805_SC_20240829_140654_07997_0001_AIS.dat");
//        set.add("YT0104_21551806_SC_20240829_150947_07998_0001_AIS.dat");
//        set.add("YT0104_21551804_SC_20240829_065248_07993_0001_AIS.dat");
//        set.add("YT0109_21551801_SC_20240828_214210_06141_0001_AIS.dat");
//        set.add("YT0109_21551804_SC_20240829_122805_06150_0001_AIS.dat");
//        set.add("YT0106_21551802_SC_20240828_165623_07982_0001_AIS.dat");
//        set.add("YT0104_21551802_SC_20240828_154033_07983_0001_AIS.dat");
//        set.add("YT0108_21551804_SC_20240828_225803_06142_0001_AIS.dat");
//        set.add("YT0109_21551802_SC_20240829_092454_06148_0001_AIS.dat");
//        set.add("YT0110_21551803_SC_20240829_000949_06142_0001_AIS.dat");
//        set.add("YT0107_21551801_SC_20240828_220629_06141_0001_AIS.dat");
//        set.add("YT0107_21551804_SC_20240829_125223_06150_0001_AIS.dat");
//        set.add("YT0110_21551801_SC_20240828_222949_06141_0001_AIS.dat");
//        set.add("YT0109_21551805_SC_20240828_201414_06140_0001_AIS.dat");
//        set.add("YT0106_21551804_SC_20240829_063520_07991_0001_AIS.dat");
//        set.add("YT0107_21551802_SC_20240829_094834_06148_0001_AIS.dat");
//        set.add("YT0104_21551806_SC_20240829_021040_07990_0001_AIS.dat");
//        set.add("YT0107_21551806_SC_20240829_080650_06147_0001_AIS.dat");
//        set.add("YT0108_21551804_SC_20240829_003156_06143_0001_AIS.dat");
//        set.add("YT0110_21551803_SC_20240829_131523_06150_0001_AIS.dat");
//        set.add("YT0105_21551805_SC_20240829_010813_07989_0001_AIS.dat");
//        set.add("YT0107_21551804_SC_20240828_234653_06142_0001_AIS.dat");
//        set.add("YT0108_21551806_SC_20240828_194847_06140_0001_AIS.dat");
//        set.add("YT0105_21551803_SC_20240828_191250_07985_0001_AIS.dat");
//        set.add("YT0110_21551806_SC_20240829_082922_06147_0001_AIS.dat");
//        set.add("YT0107_21551849_SC_20240828_203613_00000_0001_AIS.dat");
//        set.add("YT0110_21551806_SC_20240828_192721_06139_0001_AIS.dat");
//        set.add("YT0106_21551806_SC_20240829_015347_07988_0001_AIS.dat");

        AtomicInteger count = new AtomicInteger();
        List<BSatellite> satelliteList = JacksonUtil.jsonToList(satConfig, BSatellite.class);
        Date checkDate = DateUtil.toDate(LocalDateTimeUtil.parse("2024-09-02 00:00:00", DatePattern.NORM_DATETIME_PATTERN));
        String aisPath = "E:\\data\\ais\\";
        satelliteList.forEach(satellite -> {
            List<ObsObject> obsObjList = HWOBSUtil.listObjects(SatSystemGlobalConstant.AIS_BUCKET_NAME, "dfh-ais/" + satellite.getEnName(), true);
            obsObjList.stream().filter(obsObject -> obsObject.getMetadata().getContentLength() > 1 && obsObject.getMetadata().getLastModified().after(checkDate)).forEach(obsObject -> {
                String aisName = FileUtil.getName(obsObject.getObjectKey());
//
//                String downAisPath = aisPath+ aisName;
//                HWOBSUtil.multipartDownload(obsObject.getBucketName(),obsObject.getObjectKey(),downAisPath);
//                String aisObsPath = String.format("dfh-ais/%s/%s", satellite.getEnName(), aisName);
//                HWOBSUtil.multipartUpload(SystemGlobalConstant.AIS_BUCKET_NAME,aisObsPath,downAisPath);
//
                playByObs(new PushObsAisDto(obsObject.getObjectKey(), AisSourceEnum.DEPT_23));
//                playByObs(new PushObsAisDto(aisObsPath, AisSourceEnum.DEPT_23));
                count.incrementAndGet();
                ThreadUtil.safeSleep(1000 * 30);
            });
        });
        System.out.println("=============================");
        System.out.println("=============================");
        System.out.println("=============================");
        System.out.println("==============" + count.get() + "===============");
    }

}
