package com.ht.cloud;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.DingTalkMessage;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.service.*;
import com.obs.services.model.ObsObject;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.HWOBSUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.*;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2021-03-15
 **/

@Slf4j
@ExtendWith(SpringExtension.class)
@SpringBootTest(classes = SatInformationApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class SatInformationApplicationTests {

    @Autowired
    private IDEnumerateService enumerateService;

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBProviderTcpService providerTcpService;

    @Autowired
    private IBProviderService providerService;

    @Autowired
    private IBSecretkeyService secretkeyService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    @Autowired
    private IBFileHistoryService fileHistoryService;

    @Autowired
    private IBStationService stationService;

    private List<BSatellite> satelliteList;

    /**
     * 测试方法
     */
    @Test
    public void testDingTalkSend() {
        String webhook =
                "https://oapi.dingtalk.com/robot/send?access_token=3ed5dda3ecdee1db3ce6728d4108b2b09651d0d88b573a9b31d9dbadcd1dd94f",
                signKey = "SECb827d39d2e81b3547c1120b069f840fe3ea79d732626e6a77a9c9fb7ded2bee0";
        DingTalkMessage msg = new DingTalkMessage();
        msg.setContent("22222");
        msg.setTitle("222222");
        // msg.setLevel(0);
        // msg.setIsAtAll(false);
        List<String> mobileList = new ArrayList<>();
        msg.setMobileList(mobileList);
        // BDingTalkRobot robot = new BDingTalkRobot();
        // robot.setWebhook(webhook);
        // robot.setSignKey(signKey);
        // RobotHelperUtil.sendMessageByMarkdown(msg, robot);
    }


    /**
     * 测试方法
     */
    @Test
    public void downObsDat() {
        String downloadPath = "";
        Map<Long, String> satNameMap = new HashMap<>();
        satNameMap.put(14L, "微厘S5");
        satNameMap.put(15L, "微厘S6");
        Set<Long> satelliteIds = satNameMap.keySet();
        Set<String> satelliteNames = satNameMap.values().stream().collect(Collectors.toSet());
        List<ObsObject> obsObjectList = HWOBSUtil.listAllObjects("qxsjcloud", "plan_frame_dat/planFrameData", StrUtil.EMPTY);
        obsObjectList.forEach(item -> {
            String fileName = item.getObjectKey().split("/")[1];
            String[] fileNameInfo = fileName.split("_");
            try {
                Long planId = Long.parseLong(fileNameInfo[1]);
                BTelemetryPlan telemetryPlan = telemetryPlanService.lambdaQuery().eq(BTelemetryPlan::getId, planId).in(BTelemetryPlan::getSatelliteId, satelliteIds).last(SatSystemGlobalConstant.LAST_ONE).one();
                if (ObjectUtil.isNotNull(telemetryPlan)) {
                    BStation station = stationService.getById(telemetryPlan.getReceiveStationId());
                    BProvider provider = providerService.getById(station.getProviderId());
                    String frameDatFileName = String.format("planFrameData_%s_%s_%s_%s.dat",
                            provider.getName(), (ObjectUtil.isNotNull(station) ? station.getName() : "未知"),
                            satNameMap.get(telemetryPlan.getSatelliteId()),
                            LocalDateTimeUtil.format(telemetryPlan.getActualStartTime(), DatePattern.CHINESE_DATE_TIME_PATTERN));
                    String downPath = downloadPath + frameDatFileName;
                    log.info("下载文件{} 至{}", fileName, downPath);
//                 HWOBSUtil.multipartDownload(item.getBucketName() ,item.getObjectKey(),downloadPath+frameDatFileName);
                }
            } catch (Exception e) {
                if (satelliteNames.contains(fileNameInfo[3])) {
                    String downPath = downloadPath + fileName.replaceAll("\r", StrUtil.EMPTY).replaceAll("\n", StrUtil.EMPTY).replaceAll("\t", StrUtil.EMPTY);
                    log.info("下载文件{} 至{}", fileName, downPath);
                }
            }
        });
    }
}
