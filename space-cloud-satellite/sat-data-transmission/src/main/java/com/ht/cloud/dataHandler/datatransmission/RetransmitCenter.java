package com.ht.cloud.dataHandler.datatransmission;

import com.ht.cloud.model.bo.datatransmission.ChannelRetransmitStrategy;
import com.ht.cloud.model.bo.datatransmission.DataTransmissionParseConfig;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @program: sat-manager-cloud-automatic-service
 * @description: 重传调度中心
 * @author: JiachengLai
 * @create: 2022-08-22
 **/

@Data
@Slf4j
public class RetransmitCenter {

    private ConcurrentHashMap<String, ChannelRetransmitBuffer> channelRetransmitCenterMap;

    private boolean hasHandleShareAddress;

    public RetransmitCenter() {
        this.channelRetransmitCenterMap = new ConcurrentHashMap<>();
    }

    /**
     * 新增虚拟信道重传中心
     */
    public void addRetransmitCenter(
            Long satelliteId,
            Long taskId,
            DataTransmissionParseConfig parseConfig,
            ChannelRetransmitStrategy retransmitStrategy,
            File outputFile) throws FileNotFoundException {
        String channel = retransmitStrategy.getChannel();
        ChannelRetransmitBuffer retransmitBuffer = new ChannelRetransmitBuffer(satelliteId, taskId, channel, parseConfig, null);
        ChannelRetransmitHandler channelRetransmitHandler = new ChannelRetransmitHandler(satelliteId, taskId, retransmitBuffer, retransmitStrategy, outputFile, parseConfig, this);
        retransmitBuffer.setRetransmitHandler(channelRetransmitHandler);
        channelRetransmitHandler.setRetransmitBuffer(retransmitBuffer);
        channelRetransmitCenterMap.put(channel, retransmitBuffer);
    }

    /**
     * 获取虚拟信道重传缓冲区
     */
    public ChannelRetransmitBuffer getRetransmitCenter(String channel) {
        return channelRetransmitCenterMap.get(channel);
    }

    /**
     * 判断对应虚拟信道是否需要重传
     */
    public Boolean needRetransmit(String channel) {
        return channelRetransmitCenterMap.containsKey(channel);
    }

    /**
     * 实时数传接收结束，销毁重传调度中心
     */
    public void destroy() {
        channelRetransmitCenterMap.forEach((channel, channelRetransmitBuffer) -> {
            try {
                channelRetransmitBuffer.finish();
                log.info("虚拟信道[{}]重传调度中心结束成功！", channel);
            } catch (Exception e) {
                log.info(String.format("虚拟信道[%s]重传调度中心结束失败！原因：", channel), e);
                e.printStackTrace();
            }
        });
    }
}
