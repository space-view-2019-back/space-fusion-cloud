package com.ht.cloud.model.dto.queue;

import com.ht.cloud.model.enums.InsSendTypeEnum;
import com.ht.cloud.model.enums.InstructionStageTypeEnum;
import com.sf.core.utils.JacksonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QueueSendConfig {

    /**
     * 整体错误次数
     */
    private Integer loopErrorSize;


    /**
     * 后判重试次数
     */
    private Integer afterSendCount;

    /**
     * 指令发往地面站次数配置（K:发送类型，V:发送次数，默认1）
     */
    private Map<InsSendTypeEnum, Integer> instructionSendCountMap;

    /**
     * 判据类型排序
     */
    private Map<InstructionStageTypeEnum, Integer> stageTypeSortMap;

    /**
     * 判据间隔
     */
    private Long judgeInterval;


    /**
     * 后判休眠间隔
     */
    private Long afterJudgeSleepInterval;

    /**
     * TCP休眠间隔
     */
    private Long sendTcpSleepInterval;

    /**
     * 指令发送间隔
     */
    private Long sendInterval;


    public static void main(String[] args) {

        QueueSendConfig sendConfig = new QueueSendConfig();
        sendConfig.setSendInterval(1500L);
        sendConfig.setSendTcpSleepInterval(1000L);
        sendConfig.setJudgeInterval(300L);
        sendConfig.setAfterJudgeSleepInterval(1000L);
        sendConfig.setLoopErrorSize(5);
        sendConfig.setAfterSendCount(30);

        Map<InsSendTypeEnum, Integer> instructionSendCountMap = new HashMap<>();
        instructionSendCountMap.put(InsSendTypeEnum.AUTO, 5);
        sendConfig.setInstructionSendCountMap(instructionSendCountMap);

        Map<InstructionStageTypeEnum, Integer> stageTypeSortMap = new HashMap<>();
        stageTypeSortMap.put(InstructionStageTypeEnum.COMMON_BEFORE_JUDGE, 1);
        stageTypeSortMap.put(InstructionStageTypeEnum.BEFORE_JUDGE, 2);
        stageTypeSortMap.put(InstructionStageTypeEnum.COMMON_AFTER_JUDGE, 3);
        stageTypeSortMap.put(InstructionStageTypeEnum.AFTER_JUDGE, 4);
        sendConfig.setStageTypeSortMap(stageTypeSortMap);

        System.out.println(JacksonUtil.toJsonString(sendConfig));
    }

}