package com.ht.cloud.dataHandler.datatransmission;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.bo.datatransmission.DataTransmissionParseConfig;
import com.sf.core.utils.HexUtil;
import com.sf.core.utils.ThreadUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @program: sat-manager-cloud-automatic-service
 * @description: 虚拟信道智能重传数据缓冲区
 * @author: JiachengLai
 * @create: 2022-08-22
 **/

@Data
@Slf4j
public class ChannelRetransmitBuffer {
    /**
     * 卫星id
     */
    private Long satelliteId;

    /**
     * 数传帧解析配置
     */
    private DataTransmissionParseConfig parseConfig;

    /**
     * 当前虚拟信道
     */
    private String channel;

    /**
     * 当前虚拟名称
     */
    private String channelName;

    /**
     * 当前虚拟信道重传处理器
     */
    private ChannelRetransmitHandler retransmitHandler;

    /**
     * 接收数据缓冲区（按地址分区）
     * 0x01-64帧
     * 0x02-64帧
     */
    private ConcurrentSkipListMap<String, List<DataTransmissionFrame>> frameBufferMap;

    /**
     * 回放数据缓冲区（按地址分区）
     */
    private Map<String, List<DataTransmissionFrame>> retransmitFrameBufferMap;

    /**
     * 重传状态
     */
    private Boolean retransmitStatus = false;

    /**
     * 实时连续性日志工厂
     */
    private FrameQualityLogFactory realtimeLogFactory;

    /**
     * 重传帧连续性日志工厂
     */
    private FrameQualityLogFactory retransmitLogFactory;

    /**
     * 数传重传次数
     */
    private AtomicInteger retransmitCount = new AtomicInteger(0);

    /**
     * 数传实时帧地址
     */
    private String realtimeFrameAdress;

    /**
     * 数传实时帧地址十进制
     */
    private Long realtimeFrameAdressDec;

    public ChannelRetransmitBuffer(Long satelliteId,
                                   Long taskId,
                                   String channel,
                                   DataTransmissionParseConfig parseConfig,
                                   ChannelRetransmitHandler retransmitHandler) {
        this.satelliteId = satelliteId;
        this.channel = channel;
        this.parseConfig = parseConfig;
        this.channelName = this.parseConfig.getChannelName(channel);
        this.retransmitHandler = retransmitHandler;

        frameBufferMap = new ConcurrentSkipListMap<>();
        retransmitFrameBufferMap = new LinkedHashMap<>();
        realtimeLogFactory = new FrameQualityLogFactory(
                channel,
                false,
                String.format("重传处理器_%s_实时帧", this.channelName),
                taskId,
                parseConfig
        );
    }

    /**
     * 处理新进数传帧
     */
    public void addFrame(DataTransmissionFrame frame) {
        /* 判断帧是否为重传帧 */
        boolean retransmitFlag = false;
        String frameAddress = frame.getAddress();
        if (ObjectUtil.isNotNull(this.realtimeFrameAdress)) {
            if (!this.realtimeFrameAdress.equals(frameAddress)) {
                retransmitFlag = (this.realtimeFrameAdressDec > HexUtil.hexToLong(frameAddress));
            }
        }
        log.info("渠道 {} 地址 {}", channelName, frameAddress);
        /* 如果进来的遥测帧为回放数据 */
        if (retransmitFlag) {
            if (!retransmitStatus) {
                // 首次收到遥测帧
                retransmitStatus = true;
                retransmitLogFactory = new FrameQualityLogFactory(
                        channel,
                        true,
                        String.format("重传处理器_%s_第%s次重传", this.channelName, retransmitCount.incrementAndGet()),
                        retransmitHandler.getTaskId(),
                        parseConfig
                );
            }
            this.addRetransmitFrame(frame);
            retransmitLogFactory.record(frame);
            return;
        }
        /* 如果进来的数据为正常数据，进行重传状态判断 */
        if (retransmitStatus) {
            // 如果当前正处于重传状态，则说明重传结束
            retransmitStatus = false;
            handleRetransmitFinish();
            retransmitLogFactory.finish();
            retransmitLogFactory = null;
        }
        /* 将新进数据置入实时数据缓冲区 */
        this.realtimeLogFactory.record(frame);
        this.addRealtimeFrame(frame);
    }

    /**
     * 插入实时数传数据
     */
    private void addRealtimeFrame(DataTransmissionFrame frame) {
        /* 更新最新的实时数传地址 */
        String address = frame.getAddress();
        if (ObjectUtil.isNull(this.realtimeFrameAdress)) {
            this.realtimeFrameAdress = address;
            this.realtimeFrameAdressDec = HexUtil.hexToLong(this.realtimeFrameAdress);
        } else {
            if (!this.realtimeFrameAdress.equals(address)) {
                this.realtimeFrameAdress = HexUtil.hexToLong(address) > HexUtil.hexToLong(this.realtimeFrameAdress) ? address : this.realtimeFrameAdress;
                this.realtimeFrameAdressDec = HexUtil.hexToLong(this.realtimeFrameAdress);
            }
        }
        /* 存储各地址实时数传帧 */
        frameBufferMap.putIfAbsent(address, new ArrayList<>());
        frameBufferMap.get(address).add(frame);
    }

    /**
     * 插入回放数传数据
     */
    private void addRetransmitFrame(DataTransmissionFrame frame) {
        String address = frame.getAddress();
        retransmitFrameBufferMap.putIfAbsent(address, new ArrayList<>());
        retransmitFrameBufferMap.get(address).add(frame);
    }

    /**
     * 数传重传处理器申请“数传缓冲区实时数据”
     */
    public List<DataTransmissionFrame> applyFrames() {
        Set<String> addressSet = frameBufferMap.keySet();
        if (addressSet.size() <= 1) {
            /* 实时数传缓冲区中的数据小于等于1则不返回，确保申请到的地址数据完整 */
            return null;
        }
        /* 获取首元素 */
        String firstAddress = addressSet.iterator().next();
        List<DataTransmissionFrame> frames = frameBufferMap.get(firstAddress);
        frameBufferMap.remove(firstAddress);
        Integer addressFrameNum = parseConfig.getAddressFrameNum();
        log.info("虚拟信道[{}]重传调度中心接收到实时数传数据需求申请！返回地址[0x{}]数据[{}]条，实时缓冲区中剩余[{}*{}]条，回放缓冲区中剩余[{}*{}]条",
                channelName, firstAddress, frames.size(),
                frameBufferMap.size(), addressFrameNum,
                retransmitFrameBufferMap.size(), addressFrameNum);
        return frames;
    }

    /**
     * 重传完毕触发事件
     */
    public void handleRetransmitFinish() {
        // 刷新重传数据到“重传处理器”中
        this.flushRetransmitFrameBuffer();
    }

    /**
     * 刷新重传缓冲区
     */
    public void flushRetransmitFrameBuffer() {
        /* 将缓存区中所有数据放入处理器中 */
        this.retransmitHandler.handleRetransmitFrames(this.retransmitFrameBufferMap);

        /* 清空数传重传缓存区中所有数据 */
        this.retransmitFrameBufferMap.clear();
    }

    /**
     * 数据接收结束
     */
    public void finish() throws Exception {
        while (frameBufferMap.keySet().size() > 1) {
            log.info("虚拟信道[{}]重传调度中心，剩余实时数据地址[{}]，剩余回放数据地址[{}]，等待结束中！", this.channelName, frameBufferMap.keySet().size(), retransmitFrameBufferMap.keySet().size());
            ThreadUtil.safeSleep(3000);
        }

        /* 将回放缓冲区与数传缓冲区中的所有数据写入重传处理器 */
        List<DataTransmissionFrame> frames = new ArrayList<>();
        this.frameBufferMap.forEach((address, frameBuf) -> {
            frames.addAll(frameBuf);
        });
        this.retransmitHandler.handleRetransmitFrames(this.retransmitFrameBufferMap);

        /* 清空数传缓冲区与数传重传缓冲区数据 */
        this.frameBufferMap.clear();
        this.retransmitFrameBufferMap.clear();

        /* 记录连续性日志 */
        this.realtimeLogFactory.finish();
        if (ObjectUtil.isNotNull(this.retransmitLogFactory)) {
            this.retransmitLogFactory.finish();
        }

        /* 告诉重传处理器接收结束 */
        this.retransmitHandler.finish(frames);
    }

    @Override
    public String toString() {
        return "ChannelRetransmitBuffer{" +
                "channel='" + channel + '\'' +
                ", channelName='" + channelName + '\'' +
                '}';
    }
}
