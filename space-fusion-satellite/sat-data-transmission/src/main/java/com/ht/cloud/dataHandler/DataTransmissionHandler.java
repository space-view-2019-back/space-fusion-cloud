package com.ht.cloud.dataHandler;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.dataHandler.datatransmission.DataTransmissionFrame;
import com.ht.cloud.dataHandler.datatransmission.FrameQualityLogFactory;
import com.ht.cloud.dataHandler.datatransmission.RetransmitCenter;
import com.ht.cloud.exception.FrameException;
import com.ht.cloud.model.bo.datatransmission.ChannelRetransmitStrategy;
import com.ht.cloud.model.bo.datatransmission.QualityCounter;
import com.ht.cloud.model.entity.BDataTransmissionTask;
import com.ht.cloud.util.ServiceUtil;
import com.ht.cloud.utils.*;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.RegexUtil;
import com.sf.core.utils.StrUtil;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description: 实时数传数据解析类
 * @author: JiachengLai
 * @create: 2022-08-12
 **/

@Slf4j
@Getter
@Setter
public class DataTransmissionHandler extends BaseDataTransmissionHandler {
    /**
     * 数传文件输出路径
     */
    private String outputPath;

    /**
     * key: 虚拟信道标识符
     * value：虚拟信道输出的文件
     */
    private Map<String, File> channelOutputFileMap;

    /**
     * key: 虚拟信道标识符
     * value：BufferedOutputStream对应数传产出数据的输出流
     */
    private Map<String, BufferedOutputStream> channelOutputStreamMap;

    /**
     * key: 虚拟信道标识符
     * value：FrameQualityLogFactory
     */
    private Map<String, FrameQualityLogFactory> channelQualityLogFactoryMap;

    /**
     * 数传数据帧质量信息（仅校验CRC和固定位）
     */
    private QualityCounter frameQualityCounter = new QualityCounter();

    /**
     * 各虚拟信道数传帧质量信息
     */
    private Map<String, QualityCounter> channelQualityCounterMap;

    /**
     * 数传文件位置
     */
    private String datFilePath;

    /**
     * 重传调度中心
     */
    private RetransmitCenter retransmitCenter;

    /**
     * 是否为实时数传数据
     */
    private boolean isLiveData;

    /**
     * 实时数传解析构造器--用于解析实时数传
     */
    public DataTransmissionHandler(Long satelliteId, Long taskId, String outputPath) {
        super(satelliteId, taskId);
        this.outputPath = outputPath;
        /* 设置库中存储实时数传文件名 */
        BDataTransmissionTask task = ServiceUtil.serviceUtil.dataTransmissionTaskService.getById(taskId);
        this.datFilePath = String.format("实时数传_%s", DateUtil.format(task.getScheduledStartTime(), "yyyyMMddHHmmss"));
        /* 初始化处理器 */
        isLiveData = true;
        this.init();
    }

    /**
     * 文件数传解析构造器--用于解析数传文件
     */
    public DataTransmissionHandler(Long satelliteId, Long taskId, String datFilePath, String outputPath) {
        super(satelliteId, taskId);
        this.outputPath = outputPath;
        this.datFilePath = datFilePath;
        /* 初始化处理器 */
        isLiveData = false;
        this.init();
    }

    /**
     * 开始处理数传文件
     * <p>
     * startRetransmitCenter 是否需要启动重传中心
     */
    public void init() {
        /* 初始化各虚拟信道数据输出流、帧记录Map、质量计数器 */
        this.initOutputEnvironment();

        /* 初始化各虚拟信道帧计数器 */
        this.initChannelFrameQualityCounterMap();

        /* 生成虚拟信道连续性日志记录器 */
        this.initChannelFrameQualityLogFactoryMap();

        /* 根据解析配置生成重传处理器 */
        if (isLiveData) {
            this.initRetransmitCenter();
        }
    }

    /**
     * 根据解析配置生成重传处理器
     */
    private void initRetransmitCenter() {
        log.info("{} 启动重传处理器", satelliteId);
        List<ChannelRetransmitStrategy> retransmitStrategies = this.parseConfig.getRetransmitStrategies();
        if (CollectionUtil.isEmpty(retransmitStrategies)) {
            log.info("{} 重传策略为空", satelliteId);
            return;
        }
        /* 去除未启用的重传策略 */
        retransmitStrategies = retransmitStrategies.stream()
                .filter(ChannelRetransmitStrategy::getEnable)
                .collect(Collectors.toList());

        RetransmitCenter retransmitCenter = new RetransmitCenter();
        retransmitStrategies.forEach(strategy -> {
            String channel = strategy.getChannel();
            // 去除掉被重传调度中心接管的虚拟信道的“数传帧质量日志记录器”
            this.channelQualityLogFactoryMap.remove(channel);
            File channelFile = channelOutputFileMap.get(channel);
            try {
                retransmitCenter.addRetransmitCenter(this.satelliteId, this.dataTransmissionTaskId, this.parseConfig, strategy, channelFile);
            } catch (FileNotFoundException e) {
                log.error("虚拟信道{}重传调度中心生成失败！原因：找不到文件{}", channel, channelFile.getAbsolutePath());
            }
        });
        this.retransmitCenter = retransmitCenter;
    }

    /**
     * 开始数传文件处理
     */
    public void handleFrame(byte[] buf) throws Exception {
        try {
            DataTransmissionFrame currentFrame = new DataTransmissionFrame(this.satelliteId, buf, this.parseConfig);
            this.handleFrame(currentFrame);
        } catch (FrameException e) {
            log.error(e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            log.error("提取错误", e);
        }
    }

    /**
     * 开始数传文件处理
     */
    public void handleFrame(DataTransmissionFrame currentFrame) throws Exception {
        /*  数传帧校验  */
        if (currentFrame.getValid()) {
            // 校验成功增加正确帧计数
            this.frameQualityCounter.countRight();
            this.channelQualityCounterMap.get(currentFrame.getChannel()).countRight();
        } else {
            // 校验失败增加错误帧计数
            this.frameQualityCounter.countError();
            this.channelQualityCounterMap.get(currentFrame.getChannel()).countError();
            return;
        }
        /* 判断数据是否需要进入重传缓存区 */
        String channel = currentFrame.getChannel();
        if (ObjectUtil.isNotNull(retransmitCenter) && retransmitCenter.needRetransmit(channel)) {
            /* 需要重传的虚拟信道由重传中心接管处理 */
            retransmitCenter.getRetransmitCenter(channel).addFrame(currentFrame);
            return;
        }

        /* 记录虚拟信道连续性质量日志 */
        FrameQualityLogFactory logFactory = this.channelQualityLogFactoryMap.get(channel);
        if (ObjectUtil.isNotNull(logFactory)) {
            logFactory.record(currentFrame);
        }

        /* 虚拟信道分组 */
        this.classifyFrame(channel, currentFrame.getChannelData());
    }

    /**
     * 处理数传文件
     */
    public void handleFile() throws Exception {
        String tempFilePath = ServiceUtil.getRootPath() + "temp" + File.separator;
        FileUtil.mkdir(tempFilePath);
        tempFilePath = tempFilePath + new File(this.datFilePath).getName();
        try {
            this.fastExtract(this.satelliteId, this.datFilePath, tempFilePath);
            BufferedInputStream bufferedInputStream = new BufferedInputStream(new FileInputStream(tempFilePath));
            byte[] buf = new byte[this.frameLength];
            while (bufferedInputStream.read(buf) != -1) {
                this.handleFrame(buf);
                buf = new byte[this.frameLength];
            }
            bufferedInputStream.close();
            this.finish();
        } finally {
            /* 删除临时文件 */
            new File(tempFilePath).delete();
            log.info("数传文件{}处理过程中临时文件已删除！", this.datFilePath);
        }
    }

    /**
     * 结束数传数据解析
     */
    public void finish() {
        /* 关闭实时虚拟信道数据输出流 */
        this.channelOutputStreamMap.forEach((key, stream) -> {
            try {
                stream.flush();
                stream.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        });

        /* 各星额外处理动作 */
        this.additionalProcess();

        /* 结束并入库虚拟信道连续性日志 */
        this.destroyChannelFrameQualityLogFactoryMap();

        /* 保存帧质量数据 */
        // 生成虚拟信道帧质量信息
        Map<String, QualityCounter> channelNameQualityCounterMap = new HashMap<>();
        Map<String, String> channelChannelNameMap = this.parseConfig.getChannelMap();
        this.channelQualityCounterMap.forEach((channel, qualityCounter) -> {
            channelNameQualityCounterMap.put(channelChannelNameMap.get(channel), qualityCounter);
        });
        // 生成数传帧正确率
        double datFileQuality;
        Long totalCount = this.frameQualityCounter.getTotalCount();
        datFileQuality = totalCount == 0 ? 0 : BigDecimal.valueOf((this.frameQualityCounter.getRightCount() * 100.0) / totalCount).setScale(4, RoundingMode.HALF_DOWN).doubleValue();
        // 更新数传任务信息
        ServiceUtil.serviceUtil.dataTransmissionTaskService.lambdaUpdate()
                .eq(BDataTransmissionTask::getId, super.dataTransmissionTask.getId())
                .set(BDataTransmissionTask::getDatFileQualityDetail, JacksonUtil.toJsonString(this.frameQualityCounter))
                .set(BDataTransmissionTask::getDatFileQuality, datFileQuality)
                .set(BDataTransmissionTask::getVirtualChannelQualityDetail, JacksonUtil.toJsonString(channelNameQualityCounterMap))
                .update();

        /* 销毁重传调度中心 */
        if (ObjectUtil.isNotNull(this.retransmitCenter)) {
            this.retransmitCenter.destroy();
        }
    }

    /**
     * 各星额外处理动作
     */
    public void additionalProcess() {
//        switch (this.satelliteId.toString()) {
//            case "13": {
//                /* HN-02自动去抽取CAN中辅助数据并进行解析 */
//                String backendUrl = ServiceUtil.serviceUtil.enumerateService.getByCache("BACKEND_URL").getValue();
//                /* 提取辅助数据 */
//                List<String> ancillaryDataList = extractHN2AncillaryData(new File(this.outputPath + "CAN数据.dat"));
//                /* 解析辅助数据 */
//                ancillaryDataList.forEach(ancillaryData -> {
//                    Map<String, Object> paramMap = new HashMap<>();
//                    paramMap.put("satelliteId", 13L);
//                    paramMap.put("packageName", "星敏广播包");
//                    paramMap.put("packageData", ancillaryData);
//                    paramMap.put("planId", this.dataTransmissionTaskId);
//                    HttpUtil.requestByGateway(HttpUtil.RequestType.POST_FORM,
//                            String.format("%s/sat-telemetry/paramData/handleCustomizedPackage", backendUrl),
//                            JacksonUtil.toJsonString(paramMap),
//                            null);
//                });
//            }
//            break;
//        }
    }


    /**
     * 提取HN02星辅助数据
     */
    public static List<String> extractHN2AncillaryData(File canFile) {
//        String canHexData = ByteUtil.toHex(FileUtil.readBytes(canFile));
//        String regex = "(0146000F002C46)(.*?)(0146000F2B).{4}";
//        List<String> dataList = RegexUtil.getAll(regex, canHexData);
        List<String> ancillaryDataList = new ArrayList<>();
//
//        /* 拆分辅助数据 */
//        dataList.forEach(data -> {
//            StringBuilder frameSB = new StringBuilder();
//            /* 按16字节拆分，每帧去掉前四字节仲裁场与有效数据场第一字节帧序号，及去掉后4字节 */
//            StrUtil.splitByFixLength(data, 32).forEach(frame -> {
//                if (frame.length() != 32) {
//                    frameSB.append(frame.substring(10));
//                } else {
//                    frameSB.append(frame, 10, 24);
//                }
//            });
//            /* 截取掉首帧有效数据场中的帧头2C */
//            String ancillaryData = frameSB.substring(2);
//
//            /* 验证校验和 */
//            int sumIndex = ancillaryData.length() - 2;
//            String sum = ancillaryData.substring(sumIndex);
//            String calcSum = CalculateUtil.getSumForHex(ancillaryData.substring(0, sumIndex));
//            if (sum.equals(calcSum)) {
//                /* 去除Title(46) */
//                ancillaryDataList.add(ancillaryData.substring(2));
//            }
//        });

        return ancillaryDataList;
    }

    /**
     * 提取Can中遥测帧
     */
    public List<String> extractCanTelemetryFrame(File canFile) {
        List<String> telemetryFrameList = new ArrayList<>();
        String canHexData = ByteUtil.toHex(FileUtil.readBytes(canFile));
        String regex = "(03C000000000C01ACFFC1D)(.{2314})(03C0000049)(.{22})";
        Matcher frameMatcher = RegexUtil.getMatcher(regex, canHexData);
        while (frameMatcher.find()) {
            String frameDataTemp = frameMatcher.group();
            StringBuilder builder = new StringBuilder();
            StrUtil.splitByFixLength(frameDataTemp, 32).forEach(temp -> {
                builder.append(temp, 10, 24);
            });
            Matcher telemetryFrameMatcher = RegexUtil.getMatcher("1ACFFC1D\\w{1016}", builder.toString());
            if (telemetryFrameMatcher.find()) {
                telemetryFrameList.add(telemetryFrameMatcher.group());
            }
        }
        return telemetryFrameList;
    }


    /**
     * 虚拟信道数据分组
     */
    public void classifyFrame(String virtualChannel, byte[] bytes) {
        if (!channelOutputStreamMap.containsKey(virtualChannel)) {
            return;
        }
        BufferedOutputStream outputStream = channelOutputStreamMap.get(virtualChannel);
        try {
            outputStream.write(bytes);
        } catch (Exception e) {
            this.initOutputEnvironment();
            log.error("数传任务" + super.dataTransmissionTaskId + "分类数据写入失败！", e);
        }
    }

    /**
     * 初始化各虚拟信道帧计数器
     */
    private void initChannelFrameQualityCounterMap() {
        this.channelQualityCounterMap = new HashMap<>();
        this.parseConfig.getChannelMap().forEach((channel, channelName) -> {
            this.channelQualityCounterMap.put(channel, new QualityCounter());
        });
    }

    /**
     * 初始化数传文件输出环境（包含输出目录创建、各虚拟信道数据的输出流）
     */
    public void initOutputEnvironment() {
        /* 创建数传产物数据输出文件夹 */
        File outputFolder = new File(this.outputPath);
        if (!outputFolder.exists()) {
            log.info("检测到数传任务{}输出文件夹不存在，已创建输出文件夹{}", super.dataTransmissionTaskId, this.outputPath);
            outputFolder.mkdirs();
        }

        /* 为数传各虚拟信道产物数据各自分配文件输出流 */
        this.channelOutputFileMap = new HashMap<>();
        this.channelOutputStreamMap = new HashMap<>();
        this.channelCodeNameMap.forEach((channel, channelName) -> {
            try {
                File outputFile = new File(this.outputPath + channelName + ".dat");
                if (!outputFile.exists()) {
                    outputFile.createNewFile();
                }
                this.channelOutputFileMap.put(channel, outputFile);
                this.channelOutputStreamMap.put(channel, new BufferedOutputStream(new FileOutputStream(outputFile)));
            } catch (Exception e) {
                log.error("数传文件创建最终产物文件失败！", e);
            }
        });
    }

    private void initChannelFrameQualityLogFactoryMap() {
        this.channelQualityLogFactoryMap = new HashMap<>();
        this.channelCodeNameMap.forEach((channel, channelName) -> {
            // 忽略空帧的帧连续性日志记录
            if ("空帧".equals(channelName)) {
                return;
            }

            FrameQualityLogFactory qualityLogFactory = new FrameQualityLogFactory(
                    channel,
                    false,
                    String.format("常规处理器_%s_实时帧", channelName),
                    this.dataTransmissionTaskId,
                    this.parseConfig);
            this.channelQualityLogFactoryMap.put(channel, qualityLogFactory);
        });
    }

    private void destroyChannelFrameQualityLogFactoryMap() {
        this.channelQualityLogFactoryMap.values().forEach(FrameQualityLogFactory::finish);
    }
}
