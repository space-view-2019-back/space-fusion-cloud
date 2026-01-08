package com.ht.cloud.thread;

import com.ht.cloud.config.RedisTelemetryTopicRegistrar;
import com.ht.cloud.model.bo.CommandInfo;
import com.ht.cloud.model.vo.instruction.InstructionJudgeLogs;
import com.ht.cloud.model.vo.instruction.InstructionLogs;
import com.ht.cloud.util.ServiceUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

@Slf4j
public class CommandQueueThread extends Thread {
    private Queue<CommandInfo> dataQueue;
    @Getter
    private volatile boolean paused;

    public CommandQueueThread() {
        this.dataQueue = new ConcurrentLinkedQueue<>(); // 使用并发队列
        this.paused = false;
    }

    public void addData(CommandInfo commandInfo) {

        dataQueue.add(commandInfo); // 将数据加入队列
        resumeThread();
    }

    private void pauseThread() {
        this.paused = true;
//        log.info("【指令监听】暂停");
    }

    private void resumeThread() {
        this.paused = false;
        synchronized (this) {
            notify();
        }
    }

    @Override
    public void run() {
        while (true) {
            if (dataQueue.isEmpty()) {
//                log.info("【指令监听】队列为空，暂停..");
                pauseThread();
            }
            while (!dataQueue.isEmpty()) {
                CommandInfo curData = dataQueue.poll();
                handleCommand(curData);
            }
            if (paused) {
                synchronized (this) {
                    try {
//                        log.info("【指令监听】队列处理完成，等待数据写入");
                        wait();
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    private void handleCommand(CommandInfo curData) {
//        log.info("【handleCommand】==>> {}", JacksonUtil.toJsonString(curData));
        switch (curData.getChannel()) {
            case RedisTelemetryTopicRegistrar.TOPIC_MTP_SEND_COMMAND,
                 RedisTelemetryTopicRegistrar.TOPIC_MTP_COMMAND_CACK -> {
                handleSend(curData.getJsonData());
            }
            case RedisTelemetryTopicRegistrar.TOPIC_MTP_JUDGE_RESULT -> {
                handleJudgeResult(curData.getJsonData());
            }
        }

    }

    private void handleJudgeResult(String jsonData) {
        ServiceUtil.instance.putCommand(JacksonUtil.parseObject(jsonData, InstructionJudgeLogs.class));
    }

    private void handleSend(String jsonData) {
        InstructionLogs instructionLogs = JacksonUtil.parseObject(jsonData, InstructionLogs.class);
        ServiceUtil.instance.putCommand(instructionLogs);
    }

    public static void main(String[] args) {
        String jsonData1 = "{\"waterId\":\"4b4e79e\",\"starCode\":1835010,\"commandName\":\"无条件自主全量校时允许\",\"userName\":\"伍妍乐\",\"commandCode\":\"T0006\",\"sendConmandOuttime\":3000,\"preJudgeCode\":\"T0006_P001\",\"postJudgeCode\":\"T0006_B001\",\"postJudgeOuttime\":10000,\"sendCommandTime\":\"2025-12-31 16:47:33.190\",\"starName\":\"中移03星地检\",\"sendType\":\"测试序列\",\"commandType\":3,\"commandLen\":16,\"commandDataBlock\":\"0143400F0020060001130203AAAAEED6\",\"protocol\":\"7\"}";
        String jsonData2 = "{\"waterId\":\"4b4e79e\",\"starCode\":1835010,\"judgeType\":48,\"affectSequenceFlag\":48,\"judgeCode\":\"T0006_P001\",\"judgeResult\":48,\"judgeResultDesc\":\"GS0020:0-正常定位[成功]\",\"protocol\":\"10\"}";
        String jsonData3 = "{\"waterId\":\"4b4e79e\",\"starCode\":1835010,\"judgeType\":49,\"affectSequenceFlag\":48,\"judgeCode\":\"T0006_B001\",\"judgeResult\":48,\"judgeResultDesc\":\"XS0008:[79->80][成功]|XS0009:[79->80][成功]\",\"protocol\":\"10\"}";
        String jsonData4 = "{\"waterId\":\"4b4e79e\",\"starCode\":1835010,\"commandResult\":48,\"cackDesc\":\"[MTP]发送指令[T0006]成功\",\"cackCommandTime\":\"2025-12-31 16:47:35.685\",\"commandCode\":\"T0006\",\"commandDataBlock\":\"0143400F0020060001130203AAAAEED6\",\"devResourceCode\":\"/\",\"devChannelCode\":\"1\",\"devName\":\"一体化遥控017\",\"testLevel\":\"2901\",\"postJudgeErrorFlag\":0,\"protocol\":\"8\"}";
        ServiceUtil serviceUtil = new ServiceUtil();
        serviceUtil.init();

        serviceUtil.instance.putCommand(JacksonUtil.parseObject(jsonData4, InstructionLogs.class));
        serviceUtil.instance.putCommand(JacksonUtil.parseObject(jsonData1, InstructionLogs.class));

        InstructionJudgeLogs instructionLogs1 = JacksonUtil.parseObject(jsonData2, InstructionJudgeLogs.class);
        serviceUtil.instance.putCommand(instructionLogs1);

        InstructionJudgeLogs instructionLogs2 = JacksonUtil.parseObject(jsonData3, InstructionJudgeLogs.class);
        serviceUtil.instance.putCommand(instructionLogs2);

        serviceUtil.instance.getSatelliteCommandMap();
    }

}
