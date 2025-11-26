package com.ht.cloud.model.vo;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.enums.InsSendTypeEnum;
import com.ht.cloud.model.enums.InstructionStatusEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
public class InstructionMessageHeaderVo extends InstructionMessageDetailVo {

    /**
     * 指令状态更新时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime updateTime;

    /**
     * 1 自动发送指令 2 听口令指令';
     */
    private InsSendTypeEnum instructionSendType;

    private Integer sort;

    private boolean isProcessing = false;

    /**
     * 指令前后判日志
     */
    private Map<String, List<InstructionMessageDetailVo>> judgeLog;

    /**
     * 指令规则回显映射
     */
    @JsonIgnore
    private Map<Long, InstructionMessageDetailVo> ruleDetailMap;

    /**
     * 0-等待处理
     * 12-前判中 13-前判通过
     * 21-等待发送 22-发送中 23-发送成功 24-发送失败
     * 31-等待后判 32-后判中 33-后判成功 34-后判失败
     * 41-上注成功 51 中止
     */
    private InstructionStatusEnum sendStatus;

    /**
     * 指令重新发送次数
     */
    private Integer resendCount;

    public InstructionMessageHeaderVo(Long id, String description, InstructionStatusEnum sendStatus) {
        super(id, description);
        this.sendStatus = sendStatus;
        this.judgeLog = new HashMap<>();
    }

    public void putJudeLog(Map<String, List<InstructionMessageDetailVo>> judgeLog) {
        this.judgeLog = judgeLog;
        this.ruleDetailMap = new HashMap<>();
        judgeLog.forEach((key, valList) -> {
            valList.forEach(item -> {
                ruleDetailMap.put(item.getId(), item);
            });
        });

    }

}