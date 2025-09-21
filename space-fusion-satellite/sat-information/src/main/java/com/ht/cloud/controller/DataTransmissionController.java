package com.ht.cloud.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.servlet.ServletUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.ht.cloud.constant.RedisGlobalConstant;

import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.model.bo.DingTalkMessage;
import com.ht.cloud.model.bo.InstructionDataMessage;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.ht.cloud.model.enums.FileParseFlagEnum;
import com.ht.cloud.model.enums.InstructionStatusEnum;
import com.ht.cloud.model.vo.DataTransFrameLog;
import com.ht.cloud.model.vo.DataTransSummary;
import com.ht.cloud.service.*;
import com.ht.cloud.utils.*;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.JacksonUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@Slf4j
@RequestMapping("/dataTransmission")
public class DataTransmissionController {

    @Autowired
    private IDEnumerateService enumerateService;

    @Autowired
    private IBStationService stationService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBDataTransmissionTaskService dataTransmissionTaskService;

    @Autowired
    private IBDataTransmissionFrameLogService dataTransmissionFrameLogService;

    @Autowired
    private IRedisService redisService;

    private String LINE_CHANGE = "\n\n";

    private String CODE_INFO_FMT = "##### %s: ";

    @RequestMapping(value = "/end/notify", method = RequestMethod.POST)
    @SaCheckPermission(value = "内部使用")
    public CommonResponse<Object> notifyDataTransmissionTaskEnd(@RequestParam(value = "dataTransmissionId", required = false) Long dataTransmissionId,
                                                                @RequestParam(value = "sendId", required = false) Long sendId,
                                                                @RequestParam(value = "stopInsQueue", required = false) Boolean stopInsQueue, HttpServletRequest request) {
        log.info(" 接收通知，sendId：{}，数传#{}结束，开始生成钉钉推送信息...是否暂停队列 {}",
                sendId, dataTransmissionId, stopInsQueue);
        BDataTransmissionTask dbData = dataTransmissionTaskService.getById(dataTransmissionId);
        if (null == dbData) {
            return CommonResponse.error("dataTransmissionId 错误");
        }
        if (BooleanUtil.isTrue(stopInsQueue)) {
            String notifyKey = String.format(RedisGlobalConstant.STRING_SMC_INFORMATION_23DATA_TRANS_NOTIFY, dbData.getSatelliteId());
            Object redisObj = redisService.get(notifyKey);
            if (ObjectUtil.isNotEmpty(redisObj)) {
                InstructionDataMessage sendData = JacksonUtil.parseObject(redisObj.toString(), InstructionDataMessage.class);
                sendData.setQueueDesc("卫星出境，指令队列中止..");
                sendData.setSendStatus(InstructionStatusEnum.STOP_SEND.getStatus());
                /* 通知指令微服务，中止执行指令队列*/
                ServiceUtil.instance.getRocketMQService().asyncSend(SatRocketMQGlobalConstant.TOPIC_INSTRUCTION_STATUS_MSG, sendData);
                log.info("中止执行指令队列：卫星ID#{},ProviderID#{} 圈次指令Id#{},已推送至MQ", sendData.getSatelliteName(), sendData.getProviderId(), sendData.getTelemetryPlanId());
                redisService.del(notifyKey);
            }
        }
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            String staName = "未知";
            BStation sta = stationService.getById(dbData.getStationId());
            if (null != sta) {
                staName = sta.getName();
            }
            BSatellite sat = satelliteService.getById(dbData.getSatelliteId());
            DEnumerate notifyCfg = enumerateService.lambdaQuery().eq(DEnumerate::getLabel, "DataTransNotify" + dbData.getSatelliteId()).one();
            Map<String, String> notifyCodeMap = JacksonUtil.parseObject(notifyCfg.getValue(), new TypeReference<HashMap<String, String>>() {
            });
            List<String> notifyCodeList = notifyCodeMap.keySet().stream().map(code -> code).collect(Collectors.toList());
            Collections.sort(notifyCodeList);

            DataTransSummary summary = JacksonUtil.parseObject(dbData.getDatFileQualityDetail(), DataTransSummary.class);
            StringBuffer msgContent = new StringBuffer();
            msgContent.append("圈次：  ").append(dataTransmissionId).append(LINE_CHANGE)
                    .append("开始时间:  ").append(DateUtil.formatByDefault(ObjectUtil.isNotEmpty(dbData.getActualStartTime()) ? dbData.getActualStartTime() : dbData.getScheduledStartTime())).append(LINE_CHANGE)
                    .append("结束时间:  ").append(DateUtil.formatByDefault(ObjectUtil.isNotEmpty(dbData.getActualEndTime()) ? dbData.getActualEndTime() : dbData.getScheduledEndTime())).append(LINE_CHANGE)
                    .append("接收地面站:  ").append(staName).append(LINE_CHANGE);
            if (ObjectUtil.isNotEmpty(dbData.getDatFileSize())) {
                msgContent.append("数据大小：  ").append(dbData.getDatFileSize() / 1024 / 1024).append("M").append(LINE_CHANGE);
            }
            msgContent.append("处理情况:  ").append(FileParseFlagEnum.getEnum(dbData.getDatFileParseFlag()).getDesc()).append(LINE_CHANGE);
            if (summary.getTotalCount() > 0) {
                msgContent.append("总帧数量:  ").append(summary.getTotalCount()).append(LINE_CHANGE)
                        .append("正确帧数量:  ").append(summary.getRightCount()).append(LINE_CHANGE)
                        .append("错误帧数量:  ").append(summary.getErrorCount()).append(LINE_CHANGE)
                        .append("正确占比:  ").append(NumberUtil.percentage(summary.getRightCount(), summary.getTotalCount())).append(LINE_CHANGE);
                StringBuffer codeBuf = new StringBuffer();
                notifyCodeList.forEach(code -> {
                    codeBuf.append("'" + code + "',");
                });
                String codeListStr = codeBuf.substring(0, codeBuf.length() - 1);
                List<DataTransFrameLog> frameSummaryFileList = dataTransmissionFrameLogService.queryFrameLogSummary(dataTransmissionId, codeListStr);
                Map<String, List<DataTransFrameLog>> frameSummaryFileGroup = frameSummaryFileList.stream().collect(Collectors.groupingBy(DataTransFrameLog::getFilePath));
                for (String filePath : frameSummaryFileGroup.keySet()) {
                    int index = filePath.lastIndexOf("\\");
                    if (index == -1) {
                        index = filePath.lastIndexOf("/");
                    }
                    String fileName = filePath.substring(index + 1);
                    msgContent.append("_________________________").append(LINE_CHANGE).append("###### ").append(fileName).append("  ").append("连续性情况:").append(LINE_CHANGE);
                    List<DataTransFrameLog> frameSummaryList = frameSummaryFileGroup.get(filePath);
                    if (CollectionUtil.isEmpty(frameSummaryList)) {
                        notifyCodeList.forEach(code -> {
                            msgContent.append(String.format(CODE_INFO_FMT, notifyCodeMap.get(code))).append("当圈未包含").append(LINE_CHANGE);
                        });
                    } else {
                        Map<String, List<DataTransFrameLog>> frameSummaryGroup = frameSummaryList.stream().collect(Collectors.groupingBy(DataTransFrameLog::getCode));
                        notifyCodeList.forEach(code -> {
                            String codeMsg = String.format(CODE_INFO_FMT, notifyCodeMap.get(code));
                            appendMessage(dataTransmissionId, frameSummaryGroup, filePath, msgContent, code, codeMsg);
                        });
                    }
                }
            } else {
                msgContent.append("##### 当圈未含数传帧").append(LINE_CHANGE);
            }
            /* 发送遥测参数接收开始消息到钉钉 */
            String title = sat.getCnName() + "【数传任务统计】";
            title = MarkdownUtil.generateBoldContent(title);
            DingTalkMessage dingMsg = new DingTalkMessage(dbData.getSatelliteId(), title, msgContent.toString(), DingTalkLogEnum.DATA_TRANS_SUMMARY);
            ServiceUtil.instance.getRocketMQService().asyncSend(SatRocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(dbData.getSatelliteId())), dingMsg);
            log.info("数传#{}，钉钉信息已生成...并推送至MQ", dataTransmissionId);
        });
        return CommonResponse.success();
    }


    private void appendMessage(Long dataTransmissionId, Map<String, List<DataTransFrameLog>> frameSummaryGroup, String filePath, StringBuffer msgContent, String typeCode, String msgCode) {
        int errorType = 2, limitSzie = 10;
        List<DataTransFrameLog> podList = frameSummaryGroup.get(typeCode);
        if (CollectionUtil.isEmpty(podList)) {
            msgContent.append(msgCode).append("当圈未包含").append(LINE_CHANGE);
        } else {
            Map<Integer, Long> countMap = podList.stream().collect(Collectors.toMap(DataTransFrameLog::getType, DataTransFrameLog::getCount, (key1, key2) -> key2));
            // 有错误的情况
            Long errorSize = countMap.get(errorType);
            if (ObjectUtil.isNotEmpty(errorSize)) {
                List<BDataTransmissionFrameLog> farmeLogList = dataTransmissionFrameLogService.queryErrorLogs(dataTransmissionId, typeCode, filePath, limitSzie);
                msgContent.append(msgCode).append(LINE_CHANGE);
                farmeLogList.forEach(farmeLog -> {
                    msgContent.append("> ###### ").append(farmeLog.getPreFrameCount());
                    if (StringUtils.isNotEmpty(farmeLog.getPreFrameAddress())) {
                        msgContent.append("[").append(farmeLog.getPreFrameAddress()).append("]");
                    }
                    msgContent.append(" --> ").append(farmeLog.getNextFrameCount());
                    if (StringUtils.isNotEmpty(farmeLog.getNextFrameAddress())) {
                        msgContent.append("[").append(farmeLog.getNextFrameAddress()).append("]");
                    }
                    msgContent.append(" 差：").append(farmeLog.getFrameCountDifferentValue()).append(LINE_CHANGE);
                });
                if (limitSzie == farmeLogList.size()) {
                    msgContent.append("[查看更多](https://satmanager.qxsjcloud.com/) ").append(LINE_CHANGE);
                }
            } else {
                msgContent.append(msgCode).append("帧连续正常").append(LINE_CHANGE);
            }
        }

    }
}
