package com.ht.cloud.model.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.enums.InstructionQueueStatusEnum;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class InstructionQueueVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 0  中止状态，不能发送指令和操作【开始】和【暂停】按钮
     * 1  暂停状态，可以发送指令和操作【暂停】按钮 ，显示【开始】按钮
     * 2  正常状态，不可以发送指令和操作【开始】按钮，显示【暂停】按钮
     */
    private InstructionQueueStatusEnum queueStatus = InstructionQueueStatusEnum.NORMAL;

    /**
     * 队列描述
     */
    private String queueStatusDesc;

    /**
     * 指令详情列表
     */
    private List<InstructionMessageHeaderVo> messageList = new LinkedList<>();

    /**
     * 遥测参数列表
     */
    private CopyOnWriteArrayList<InstructionParamVo> paramData = new CopyOnWriteArrayList<>();

    /**
     * 参数映射
     */
    @JsonIgnore
    private ConcurrentHashMap<Long, InstructionParamVo> paramMap = new ConcurrentHashMap<>();

    /**
     * 指令映射
     */
    @JsonIgnore
    private ConcurrentHashMap<Long, InstructionMessageHeaderVo> instructionMap = new ConcurrentHashMap<>();

    public String toJson() {
        return JacksonUtil.toJsonString(this);
    }

    public InstructionQueueVo(InstructionQueueStatusEnum queueStatus) {
        this.queueStatus = queueStatus;
    }

    public void addParamVo(InstructionParamVo paramVo) {
        paramMap.put(paramVo.getParamId(), paramVo);
        paramData.add(paramVo);

    }
}