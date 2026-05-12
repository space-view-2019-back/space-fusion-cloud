package com.ht.cloud.model.vo.instruction;

import com.ht.cloud.model.bo.WebSocketMessage;
import com.ht.cloud.model.dto.socket.AitWebSocketMessage;
import com.ht.cloud.model.enums.AitWebSocketTypeEnum;
import com.ht.cloud.model.enums.WebSocketPushTypeEnum;
import com.ht.cloud.util.ServiceUtil;
import com.ht.cloud.websocket.WebSocketSession;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Data
@NoArgsConstructor
public class InstructionLogs {

    private String waterId;               // 业务流水号
    private String starCode;               // 卫星ID
    private String starName;               // 卫星名称
    private String userName;               // 用户名
    private String commandName;               // 指令名称
    private String commandCode;               // 指令代号
    private String commandDataBlock;               // 指令码
    private String sendCommandTime;               // 指令码
    private String sendType;               // 发送类型

    private String cackDesc;               // 应答信息
    private String cackCommandTime;               // 应答时间
    private Integer commandResult;               // 执行结果  48##成功

    private boolean error;

    private Map<Integer,InstructionJudgeLogs> judgeLogs  = new HashMap<>();  //48 前 49后  50,指令序列

    public void addLogs(InstructionJudgeLogs instructionLogs) {
        judgeLogs.put(instructionLogs.getJudgeType(), instructionLogs);
        pushMsg();
    }

    public void pushMsg() {
//        log.info("push =>> {}", JacksonUtil.toJsonString(this));
        AitWebSocketMessage webSocketMessage = new AitWebSocketMessage(AitWebSocketTypeEnum.INSTRUCTION
                , ServiceUtil.instance.getSatCodeMap().get(Long.valueOf(getStarCode())).toString(), List.of(this));
        WebSocketSession.sendMessage(webSocketMessage);
    }

    public InstructionLogs(InstructionJudgeLogs judgeLogs) {
        this.waterId = judgeLogs.getWaterId();
        this.starCode = judgeLogs.getStarCode();
        this.error = true;
    }

    public void copyAck(InstructionLogs handle) {
        setCackDesc(handle.getCackDesc());
        setCackCommandTime(handle.getCackCommandTime());
        setCommandResult(handle.getCommandResult());
        setCommandCode(handle.getCommandCode());
        setCommandDataBlock(handle.getCommandDataBlock());
    }

    public void copyBasic(InstructionLogs handle) {
        setStarName(handle.getStarName());
        setUserName(handle.getUserName());
        setCommandCode(handle.getCommandCode());
        setCommandName(handle.getCommandName());
        setCommandDataBlock(handle.getCommandDataBlock());
        setSendCommandTime(handle.getSendCommandTime());
        setSendType(handle.getSendType());
    }
}
