package com.ht.cloud.quartz.job;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson.JSON;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.DingTalkMessage;
import com.ht.cloud.model.bo.InsTotalBO;
import com.ht.cloud.model.dto.algorithmCalc.AlgorithmTimerJobParamDataDTO;
import com.ht.cloud.model.dto.algorithmCalc.TleAlgorithmTimingTaskDTO;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.ht.cloud.model.entity.SScheduleJob;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.ht.cloud.model.enums.TaskTypeEnum;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IBStationService;
import com.ht.cloud.service.IBTelemetryPlanService;
import com.ht.cloud.service.ISScheduleJobService;
import com.ht.cloud.service.feign.SatDynamicsFeignService;
import com.ht.cloud.service.feign.SatTelemetryFeignService;
import com.sf.api.feign.SpaceFusionBasicFeignService;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.StrUtil;
import com.sf.mq.service.IRocketMQService;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * @program: SatManager
 * @description: 定时任务
 * @author: JiachengLai
 * @create: 2020-01-16
 **/

@Transactional
@Slf4j
@Component("quartzJob")
public class QuartzJob {

    /* 用于调用 @Autowired注入的参数 */
    private static QuartzJob quartzJob;

    @Autowired
    private ISScheduleJobService scheduleJobService;
    @Autowired
    private IBStationService stationService;
    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IRocketMQService rocketMQService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private SatTelemetryFeignService telemetryFeignService;

    @Autowired
    private SatDynamicsFeignService dynamicsFeignService;


    @PostConstruct
    public void init() {
        quartzJob = this;
    }

    /**
     * 将遥测计划发送至钉钉
     */
    public void sendTelemetryPlanToDingTalk(JobExecutionContext context) {
        JobDataMap data = context.getMergedJobDataMap();
        String invokeParam = (String) data.get("invokeParam");
        Long telemetryPlanId = JSON.parseObject(invokeParam, BTelemetryPlan.class).getId();
        BTelemetryPlan telemetryPlan = quartzJob.telemetryPlanService.getById(telemetryPlanId);
        BSatellite satellite = quartzJob.satelliteService.getById(telemetryPlan.getSatelliteId());
        if (null != telemetryPlan) {
            sendDingTalkMsg(telemetryPlan, satellite);
        }
        /* 删除发送完毕的测控计划 */
        SScheduleJob scheduleJob = (SScheduleJob) data.get("scheduleJob");
        scheduleJobService.delete(scheduleJob.getId());
    }

    private void sendDingTalkMsg(BTelemetryPlan telemetryPlan, BSatellite satellite) {
        log.info("圈次ID{} 即将入境【{}】,开始推送钉钉消息和用户消息", telemetryPlan.getId(), telemetryPlan.getScheduledStartTime());
        List<String> mobileList = new ArrayList<>();

        Duration duration = Duration.between(telemetryPlan.getScheduledStartTime(), telemetryPlan.getScheduledEndTime());
        String scheduledDuration = String.valueOf(NumberUtil.div(duration.getSeconds(), 60, 2));

        BStation station = stationService.getById(telemetryPlan.getReceiveStationId());
        String warningTitle = satellite.getCnName() + " 预计" + SatSystemGlobalConstant.MIN_AHEAD_OF_SCHEDULE + "分钟后过境，请注意！";
        String markdownMsg = "站点：" + station.getName() + "\n\n"
                + "开始时间：" + DateUtil.formatByDefault(telemetryPlan.getScheduledStartTime()) + "\n\n"
                + "结束时间：" + DateUtil.formatByDefault(telemetryPlan.getScheduledEndTime()) + "\n\n"
                + "时长(min)：" + scheduledDuration + "\n\n"
                + "最高仰角(°)：" + telemetryPlan.getMaxElevation() + "\n\n"
                + "上注指令数：";
        String markdownMsgDetail = markdownMsg;
        List<InsTotalBO> insTotalBOList = telemetryPlanService.getInsTotal(telemetryPlan);
        if (CollectionUtil.isNotEmpty(insTotalBOList)) {
            Collections.sort(insTotalBOList, Comparator.comparing(InsTotalBO::getType));
            StringBuffer insBuf = new StringBuffer();
            insTotalBOList.forEach(insTotal -> {
                TaskTypeEnum typeEnum = TaskTypeEnum.getEnumByType(insTotal.getType());
                insBuf.append(String.format("%s(%s) ", typeEnum.getDesc(), insTotal.getCount()));
            });
            markdownMsgDetail += insBuf.toString();
        } else {
            markdownMsgDetail += "无";
        }
        markdownMsgDetail += ("\n\n");
        if (ObjectUtil.isNotNull(telemetryPlan.getCaretakerUserId())) {
            UserBasicInfoVo userBasicInfoVo = spaceFusionBasicFeignService.getBasicMobileInfo().getInfo().get(telemetryPlan.getCaretakerUserId());
            if (ObjectUtil.isNotNull(userBasicInfoVo)) {
                mobileList.add(userBasicInfoVo.getMobile());
                markdownMsgDetail += ("值班人员：" + "@" + userBasicInfoVo.getMobile() + "\n\n");
            } else {
                markdownMsgDetail += ("值班人员：未设定\n\n");
            }
        } else {
            markdownMsgDetail += ("值班人员：未设定\n\n");
        }
        DingTalkMessage dingTalkMsg = new DingTalkMessage(satellite.getId(), warningTitle, markdownMsgDetail, DingTalkLogEnum.EXIT_ENTRY);
        dingTalkMsg.setMobileList(mobileList);
        /* 通知钉钉群里负责人 */
        quartzJob.rocketMQService.asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(dingTalkMsg.getSatelliteId())), dingTalkMsg);
    }

    /**
     * 定时跑算法计算数据方法
     */
    public void runAlgorithmCalculate(JobExecutionContext context) {
        JobDataMap data = context.getMergedJobDataMap();
        AlgorithmTimerJobParamDataDTO dto = JSON.parseObject(data.get("invokeParam").toString(), AlgorithmTimerJobParamDataDTO.class);
        telemetryFeignService.timerJobCalculate(dto);
    }

    /**
     * 定时跑Tle算法计算数据方法
     */
    public void runTleAlgorithmCalculate(JobExecutionContext context) {
        JobDataMap data = context.getMergedJobDataMap();
        TleAlgorithmTimingTaskDTO dto = JSON.parseObject(data.get("invokeParam").toString(), TleAlgorithmTimingTaskDTO.class);
        dynamicsFeignService.tleAlgorithmTimingTask(dto);
    }

}