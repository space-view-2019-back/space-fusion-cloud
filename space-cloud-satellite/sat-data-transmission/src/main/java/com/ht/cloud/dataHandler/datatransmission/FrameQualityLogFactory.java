package com.ht.cloud.dataHandler.datatransmission;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.bo.datatransmission.DataTransmissionParseConfig;
import com.ht.cloud.model.entity.BDataTransmissionQualityLog;
import com.ht.cloud.util.DataTransmissionFrameUtil;
import com.ht.cloud.util.ServiceUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * @program: sat-manager-cloud-automatic-service
 * @description:
 * @author: JiachengLai
 * @create: 2022-08-24
 **/

@Slf4j
@Data
public class FrameQualityLogFactory {

    /**
     * 虚拟信道标识符
     */
    private String channel;

    /**
     * 重传标识，true-重传 false-实时
     */
    private Boolean retransmitFlag;

    /**
     * 质量日志分组名称
     */
    private String description;

    /**
     * 数传任务id
     */
    private Long taskId;

    /**
     * 数传帧质量顺序排序
     */
    private AtomicLong sort;

    /**
     * 当前连续性判断过程首帧
     */
    private DataTransmissionFrame headerFrame;

    /**
     * 当前连续性判断过程尾帧
     */
    private DataTransmissionFrame tailFrame;

    /**
     * 数传帧连续性质量日志
     */
    private List<BDataTransmissionQualityLog> qualityLogs;

    /**
     * 数传地址帧数量
     */
    private Integer addressFrameNum;

    /**
     * 数传地址帧数量
     */
    private Long channelCountCarryVal;

    public FrameQualityLogFactory(String channel,
                                  Boolean retransmitFlag,
                                  String description,
                                  Long taskId,
                                  DataTransmissionParseConfig parseConfig) {
        this.channel = channel;
        this.retransmitFlag = retransmitFlag;
        this.description = description;
        this.taskId = taskId;
        this.addressFrameNum = parseConfig.getAddressFrameNum();
        this.channelCountCarryVal = parseConfig.getChannelCountCarryVal();
        this.sort = new AtomicLong(1);
        this.qualityLogs = new ArrayList<>();
    }

    public FrameQualityLogFactory(String channel,
                                  Boolean retransmitFlag,
                                  String description,
                                  Long taskId,
                                  Integer addressFrameNum,
                                  Long channelCountCarryVal) {
        this.channel = channel;
        this.retransmitFlag = retransmitFlag;
        this.description = description;
        this.taskId = taskId;
        this.addressFrameNum = addressFrameNum;
        this.channelCountCarryVal = channelCountCarryVal;
        this.sort = new AtomicLong(1);
        this.qualityLogs = new ArrayList<>();
    }

    /**
     * 记录数传帧连续性质量
     */
    public void record(DataTransmissionFrame frame) {
        /* 判断是否为首帧 */
        if (ObjectUtil.isNull(this.headerFrame)) {
            this.headerFrame = frame;
            this.tailFrame = frame;
            return;
        }
        /*log.info("新进帧,信道{},地址{},计数{}；首帧信道{},地址{},计数{}；尾帧信道{},地址{},计数{}",
                frame.getChannel(), frame.getAddress(), frame.getChannelCount(),
                headerFrame.getChannel(), headerFrame.getAddress(), headerFrame.getChannelCount(),
                tailFrame.getChannel(), tailFrame.getAddress(), tailFrame.getChannelCount());*/


        /* 判断连续性 */
        if (DataTransmissionFrameUtil.isContinuous(this.tailFrame, frame, this.channelCountCarryVal)) {
            /*log.info("连续！！！");*/
            /* 若连续，将新进帧作为尾帧 */
            this.tailFrame = frame;
            /*log.info("首帧信道{},地址{},计数{}；尾帧信道{},地址{},计数{}",
                    headerFrame.getChannel(), headerFrame.getAddress(), headerFrame.getChannelCount(),
                    tailFrame.getChannel(), tailFrame.getAddress(), tailFrame.getChannelCount());*/
            return;
        }

        /* 若不连续，记录连续性与不连续日志 */
        /*log.info("不连续！！！");*/
        /*log.info("新进帧,信道{},地址{},计数{}；首帧信道{},地址{},计数{}；尾帧信道{},地址{},计数{}",
                frame.getChannel(), frame.getAddress(), frame.getChannelCount(),
                headerFrame.getChannel(), headerFrame.getAddress(), headerFrame.getChannelCount(),
                tailFrame.getChannel(), tailFrame.getAddress(), tailFrame.getChannelCount());*/

        // 先记录连续性的情况（闭区间）
        makeQualityLog(BDataTransmissionQualityLog.TypeEnum.CONTINUOUS, this.headerFrame, this.tailFrame);
        // 再记录不连续情况，开区间
        makeQualityLog(BDataTransmissionQualityLog.TypeEnum.DISCONTINUOUS, this.tailFrame, frame);

        /* 重置首帧尾帧 */
        this.headerFrame = this.tailFrame = frame;
    }

    /**
     * 生成连续性日志
     */
    private void makeQualityLog(BDataTransmissionQualityLog.TypeEnum type,
                                DataTransmissionFrame startFrame,
                                DataTransmissionFrame endFrame) {
        String startAddress = startFrame.getAddress();
        String endAddress = endFrame.getAddress();
        Long startCount = startFrame.getChannelCount();
        Long endCount = endFrame.getChannelCount();

        long diffVal;
        if (BDataTransmissionQualityLog.TypeEnum.CONTINUOUS.equals(type)) {
            diffVal = DataTransmissionFrameUtil.getDifferentValue(startCount, endCount, this.channelCountCarryVal) + 1;
        } else {
            diffVal = DataTransmissionFrameUtil.getDifferentValue(startCount, endCount, this.channelCountCarryVal) - 1;
        }

        /* 若数传帧地址为空，不进行日志合理性判断 */
        if (ObjectUtil.isNotNull(addressFrameNum)) {
            // 计算帧地址是否能存下对应数量的数传帧
            Long addressMaxFrameNum = DataTransmissionFrameUtil.getAddressMaxFrameNum(startAddress, endAddress, addressFrameNum);
            if (diffVal > addressMaxFrameNum) {
                type = BDataTransmissionQualityLog.TypeEnum.ERROR;
            }
        }

        /* 生成数传帧质量日志 */
        BDataTransmissionQualityLog log = BDataTransmissionQualityLog.builder()
                .type(type)
                .retransmitFlag(this.retransmitFlag)
                .channelCode(this.channel)
                .description(this.description)
                .startAddress(startAddress)
                .endAddress(endAddress)
                .startCount(startCount)
                .endCount(endCount)
                .differentValue(diffVal)
                .insertTime(LocalDateTime.now())
                .sort(sort.getAndIncrement())
                .dataTransmissionTaskId(taskId)
                .build();

        this.qualityLogs.add(log);
    }

    /**
     * 结束连续性日志记录
     */
    public void finish() {
        /* log.info("信道{}，描述{}，结束！！！", this.channel, this.description); */

        /* 生成连续性日志 */
        if (ObjectUtil.isNotNull(this.headerFrame)) {
            makeQualityLog(BDataTransmissionQualityLog.TypeEnum.CONTINUOUS, this.headerFrame, this.tailFrame);
        }

        /* 入库连续性日志 */
        ServiceUtil.serviceUtil.dataTransmissionQualityLogService.saveBatch(this.qualityLogs);
    }

    public static void main(String[] args) {
        FrameQualityLogFactory logFactory = new FrameQualityLogFactory("111111", false, "测试分组", 1L, 64, 256L);

        logFactory.record(new DataTransmissionFrame("00", 5L));
        logFactory.record(new DataTransmissionFrame("00", 4L));
        logFactory.finish();
    }
}
