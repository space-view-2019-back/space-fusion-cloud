package com.ht.cloud.dataHandler.datatransmission;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.RandomUtil;
import com.ht.cloud.model.bo.datatransmission.ChannelRetransmitStrategy;
import com.ht.cloud.model.bo.datatransmission.DataTransmissionParseConfig;
import com.ht.cloud.model.enums.InsSendTypeEnum;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import com.ht.cloud.model.vo.InsertInsCustomBlockVo;
import com.ht.cloud.model.vo.InsertInstructionVo;
import com.ht.cloud.util.DataTransmissionFrameUtil;
import com.ht.cloud.util.ServiceUtil;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.HexUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.ThreadUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud-automatic-service
 * @description: 虚拟信道智能重传数据缓冲区
 * @author: JiachengLai
 * @create: 2022-08-15
 **/

@Data
@Slf4j
public class ChannelRetransmitHandler {
    /**
     * 卫星id
     */
    private Long satelliteId;

    /**
     * 数传任务id
     */
    private Long taskId;

    /**
     * 虚拟信道名称
     */
    private String channelName;

    /**
     * 数传重传判读策略
     */
    private ChannelRetransmitStrategy strategy;

    /**
     * 数据输出文件
     */
    private File file;

    /**
     * 数据输出流
     */
    private BufferedOutputStream outputStream;

    /**
     * 虚拟信道重传中心
     */
    private ChannelRetransmitBuffer retransmitBuffer;

    /**
     * 地址重传记录List
     */
    private List<HashMap<String, AtomicInteger>> addressRetransmitCountMapList;

    /**
     * 最近一次申请到的实时数据
     */
    private List<DataTransmissionFrame> previousApplyData;

    /**
     * 是否正在处理接收到的数传帧数据
     */
    private Boolean handling;

    /**
     * 数传帧解析配置
     */
    private DataTransmissionParseConfig parseConfig;

    private String randId;

    /**
     * 重传指令生成线程池
     */
    private ExecutorService singleThreadThreadPool;

    /**
     * 地址共享时，需要用这个
     */
    private RetransmitCenter retransmitCenter;

    /**
     * 缓冲区构造函数
     *
     * @param satelliteId      卫星id
     * @param taskId           数传任务id
     * @param retransmitBuffer 重传处理中心
     * @param strategy         智能重传策略
     * @param file             虚拟信道数据输出文件
     */
    public ChannelRetransmitHandler(Long satelliteId,
                                    Long taskId,
                                    ChannelRetransmitBuffer retransmitBuffer,
                                    ChannelRetransmitStrategy strategy,
                                    File file,
                                    DataTransmissionParseConfig parseConfig,
                                    RetransmitCenter retransmitCenter) throws FileNotFoundException {
        this.randId = RandomUtil.randomNumbers(10);
        this.satelliteId = satelliteId;
        this.taskId = taskId;
        this.retransmitBuffer = retransmitBuffer;
        this.strategy = strategy;
        this.file = file;
        this.outputStream = new BufferedOutputStream(new FileOutputStream(file));
        this.parseConfig = parseConfig;
        this.channelName = this.parseConfig.getChannelName(strategy.getChannel());
        this.addressRetransmitCountMapList = new ArrayList<>();
        log.info("{} 虚拟信道[{}]重传处理器初始化完毕！", randId, this.channelName);
        this.handling = true;
        /* 另启线程处理数传数据 */
        this.singleThreadThreadPool = Executors.newFixedThreadPool(1);
        if (parseConfig.isShareAddress()) {
            if (!retransmitCenter.isHasHandleShareAddress()) {
                VirtualThreadExecutorSingleton.getInstance().execute(this::handleShareAddressFrames);
                retransmitCenter.setHasHandleShareAddress(true);
                this.retransmitCenter = retransmitCenter;
            }
        } else {
            VirtualThreadExecutorSingleton.getInstance().execute(this::handleFrames);
        }

    }

    /**
     * 开始处理接收到的数传帧数据
     */
    public void handleFrames() {
        while (handling) {
            /* 进行实时数传数据的申请 */
            List<DataTransmissionFrame> frames = this.applyBufferData();

            if (CollectionUtil.isEmpty(frames)) {
                continue;
            }

            /* 连续性校验 */
            this.checkContinuity(frames);

            /* 数据落盘 */
            writeFrames(frames);

            /* 记录本次申请到的数据 */
            this.previousApplyData = frames;
        }
    }

    /**
     * 开始处理接收到的数传帧数据
     */
    public void handleShareAddressFrames() {
        while (handling) {
            /*同地址数据*/
            Map<String, List<DataTransmissionFrame>> checkFrameBufferMap = new LinkedHashMap<>();
            /* 地址渠道 */
            Map<String, List<String>> checkChannelMap = new LinkedHashMap<>();
            Long minAddrNum = Long.MAX_VALUE;
            String minAddr = StrUtil.EMPTY;
            for (String channelName : retransmitCenter.getChannelRetransmitCenterMap().keySet()) {
                ChannelRetransmitBuffer frameBuffer = retransmitCenter.getChannelRetransmitCenterMap().get(channelName);
                Set<String> addressSet = frameBuffer.getFrameBufferMap().keySet();
                for (String address : addressSet) {
                    checkFrameBufferMap.putIfAbsent(address, new ArrayList<>());
                    checkFrameBufferMap.get(address).addAll(frameBuffer.getFrameBufferMap().get(address));
                    checkChannelMap.putIfAbsent(address, new ArrayList<>());
                    checkChannelMap.get(address).add(channelName);
                    Long checkNum = HexUtil.hexToLong(address);
                    if (checkNum < minAddrNum) {
                        minAddrNum = checkNum;
                        minAddr = address;
                    }
                    break;
                }
            }
            /* 同地址数据,并且存在超过一个地址时，才进行连续性校验 */
            List<DataTransmissionFrame> frames = checkFrameBufferMap.get(minAddr);
            if (CollectionUtil.isNotEmpty(frames) && checkFrameBufferMap.keySet().size() > 1) {
                /* 连续性校验 */
                this.checkContinuity(frames);
                /* 由于是地址共享，需要通知到每个出道处理进行数据落盘 */
                String removeAddr = minAddr;
                checkChannelMap.get(removeAddr).forEach((channel) -> {
                    List<DataTransmissionFrame> cacheFrameList = checkFrameBufferMap.get(removeAddr);
                    ChannelRetransmitBuffer channelRetransmitBuffer = retransmitCenter.getChannelRetransmitCenterMap().get(channel);
                    channelRetransmitBuffer.getFrameBufferMap().remove(removeAddr);
                    channelRetransmitBuffer.getRetransmitHandler().writeFrames(cacheFrameList);
                });

                /* 记录本次申请到的数据 */
                this.previousApplyData = frames;
            }
        }
    }

    /**
     * 处理数传重传帧
     */
    public void handleRetransmitFrames(Map<String, List<DataTransmissionFrame>> addressFramesMap) {
        List<String> addressList = new ArrayList<>(addressFramesMap.keySet());
        if (CollectionUtil.isEmpty(addressList)) {
            return;
        }
        log.info("虚拟信道[{}],收到[{}]~[{}]中间的重传数据", this.channelName, CollectionUtil.getFirst(addressList), CollectionUtil.getLast(addressList));
        List<DataTransmissionFrame> retransmitFrames = new ArrayList<>();
        addressFramesMap.forEach((address, frames) -> retransmitFrames.addAll(frames));
        writeFrames(retransmitFrames);
    }

    /**
     * 校验缓冲区数据是否需要进行重传
     *
     * @param currentApplyData 本次申请的数传实时数据
     * @return true-数据连续 false-数据不连续
     */
    public Boolean checkContinuity(List<DataTransmissionFrame> currentApplyData) {
        log.info("虚拟信道[{}]准备进行数据缺失性检查..", this.channelName);

        /* 校验本次申请数据与之前申请数据之间数据缺失性 */
        boolean discontinuousWithPreData = false;
        Integer addressLostThreshold = strategy.getLostThreshold();
        DataTransmissionFrame preLastFrame;
        Integer addressFrameNum = this.parseConfig.getAddressFrameNum();
        Long channelCountCarryVal = this.parseConfig.getChannelCountCarryVal();
        if (CollectionUtil.isNotEmpty(this.previousApplyData)) {
            preLastFrame = CollectionUtil.getLast(this.previousApplyData);
            DataTransmissionFrame currentFirstFrame = CollectionUtil.getFirst(currentApplyData);
            Long diffValWithPreData = getFrameDifferentValue(preLastFrame, currentFirstFrame, channelCountCarryVal, addressFrameNum) - 1;
            log.info("虚拟信道[{}]进行“本次申请数据”与“上次申请数据”连续性判断，上次申请数据尾数据地址[{}_{}]，本次申请数据首数据地址[{}_{}]，差值[{}]",
                    this.channelName, preLastFrame.getAddress(), preLastFrame.getChannelCount(),
                    currentFirstFrame.getAddress(), currentFirstFrame.getChannelCount(), diffValWithPreData);
            if (diffValWithPreData >= addressLostThreshold) {
                // 缺失数据超过给定值
                discontinuousWithPreData = true;
                log.info("虚拟信道[{}]进行“本次申请数据”与“上次申请数据”连续性判断不通过，数据不连续！", this.channelName);
            } else {
                log.info("虚拟信道[{}]进行“本次申请数据”与“上次申请数据”连续性判断通过，数据连续...", this.channelName);
            }
        }

        /* 校验本次申请数据之间数据缺失性 */
        String currentApplyDataAddress = currentApplyData.get(0).getAddress();
        boolean discontinuousInCurrentData = false;
        int addressLostNum = addressFrameNum - currentApplyData.size();
        if (addressLostNum >= addressLostThreshold) {
            discontinuousInCurrentData = true;
            log.info("虚拟信道[{}]进行“当前申请数据”连续性判断不通过，帧地址[{}]，地址帧数量[{}]，允许缺失值[{}]，缺失值[{}]，数据不连续！",
                    this.channelName, currentApplyDataAddress, addressFrameNum, addressLostThreshold, addressLostNum);
        } else {
            log.info("虚拟信道[{}]进行“当前申请数据”连续性判断通过，帧地址[{}],地址帧数量[{}]，允许缺失值[{}]，缺失值[{}]，数据连续...，",
                    this.channelName, currentApplyDataAddress, addressFrameNum, addressLostThreshold, addressLostNum);
        }

        /* 根据不连续情况去生成重传指令 */
        if (discontinuousWithPreData) {
            /* 当前申请数据与上次申请数据不连续，回放两次地址之间的数据 */
            String previousApplyDataAddress = CollectionUtil.getFirst(this.previousApplyData).getAddress();
            singleThreadThreadPool.execute(() -> this.sendRetransmitMessage(previousApplyDataAddress, currentApplyDataAddress));
            return false;
        }

        if (discontinuousInCurrentData) {
            // 仅当前申请数据不连续
            singleThreadThreadPool.execute(() -> this.sendRetransmitMessage(currentApplyDataAddress, currentApplyDataAddress));
            return false;
        }

        return true;
    }

    /**
     * 发送重传指令到自动处置微服务用于发送重传指令（重传数据包含endAddress的数据）
     *
     * @param startAddress 重传开始地址
     * @param endAddress   重传结束地址
     */
    public void sendRetransmitMessage(String startAddress, String endAddress) {
        long retransmitNum = (HexUtil.hexToLong(endAddress) - HexUtil.hexToLong(startAddress) + 1) << 6;
        log.info("虚拟信道[{}]数传重传指令生成中，重传地址为[{}]-[{}]，重传数量[{}]！", this.channelName, startAddress, endAddress, retransmitNum);

        String retransmitIns = null;
        try {
            retransmitIns = makeRetransmitInstruction(startAddress, retransmitNum);

        } catch (Exception e) {
            log.error(String.format("虚拟信道[%s]数传重传指令生成失败！原因：", this.channelName), e);
        }

        /* 通知“自动处置微服务”发送智能重传指令 */
        if (StrUtil.isNotEmpty(retransmitIns)) {
            // 将重传指令插入当前正过境圈次
            try {
                InsertInsCustomBlockVo insertInsCustomBlockVo = new InsertInsCustomBlockVo();
                insertInsCustomBlockVo.setInsType(InstructionTypeEnum.PROGRAM_CONTROL_DATA_BLOCK);
                insertInsCustomBlockVo.setContent(retransmitIns);
                insertInsCustomBlockVo.setDescription(String.format("虚拟信道[%s]重传指令，重传地址为[%s]-[%s]，重传数量[%s]", this.channelName, startAddress, endAddress, retransmitNum));
                InsertInstructionVo insertInstructionVo = new InsertInstructionVo();
                insertInstructionVo.setSendType(InsSendTypeEnum.AUTO);
                insertInstructionVo.setDataBlock(insertInsCustomBlockVo);
//                String backendUrl = ServiceUtil.serviceUtil.enumerateService.getByCache("BACKEND_URL").getValue() + "/sat-instruction/instruction/insertInsByDataTrans";
//                Map<String, String> paramsMap = new HashMap<>();
//                paramsMap.put("satelliteId", this.satelliteId.toString());
//                paramsMap.put("insertType", "2");
//                paramsMap.put("insList", JacksonUtil.toJsonString(Collections.singleton(insertInstructionVo)));
//
                //换open feign##########
//                CommonResponse<Object> response = (CommonResponse<Object>) HttpUtil.requestByGateway(
//                        HttpUtil.RequestType.POST_FORM,
//                        backendUrl,
//                        JacksonUtil.toJsonString(paramsMap),
//                        null);
            } catch (Exception e) {
                e.printStackTrace();
            }

            // 记录重传地址
            int addressLen = startAddress.length();
            long startAddressDec = Long.parseLong(startAddress, 16);
            long endAddressDec = Long.parseLong(endAddress, 16);
            HashMap<String, AtomicInteger> addressRetransmitCountMap = new HashMap<>();
            while (startAddressDec <= endAddressDec) {
                String retransmitAddress = HexUtil.toFixedLengthHexString(startAddressDec, addressLen);
                addressRetransmitCountMap.put(retransmitAddress, new AtomicInteger(1));
                log.info("虚拟信道[{}]数传重传，地址[{}]已记录，当前次数[1]", this.channelName, retransmitAddress);
                startAddressDec++;
            }
            this.addressRetransmitCountMapList.add(addressRetransmitCountMap);
        }
    }

    /**
     * 生成重传指令
     *
     * @param startAddress  回放起始地址（十六进制）
     * @param retransmitNum 回放数据数量
     */
    @SuppressWarnings(value = "unchecked")
    public String makeRetransmitInstruction(String startAddress, Long retransmitNum) throws Exception {
        int addressLen = startAddress.length();
        if (addressLen != 4) {
            startAddress = StrUtil.subWithLength(startAddress, addressLen - 4, 4);
        }

        String retransmitNumBin = StrUtil.padPre(Long.toBinaryString(retransmitNum), 24, "0");

        /* 生成测控数传模块上注数据块 */
        String ins = StrUtil.concat(
                true,
                "01", // 固定值
                strategy.getPartition(), // 回放分区
                startAddress, // 回放起始地址
                HexUtil.binToHex(retransmitNumBin), // 回放帧数
                "AAAA"); // 固定值

//        /* 数据域包装为“遥控注入数据” */
//        String backendUrl = ServiceUtil.serviceUtil.enumerateService.getByCache("BACKEND_URL").getValue() + "/sat-instruction/instruction/generateInstructionBlock";
//        Map<String, String> paramsMap = new HashMap<>();
//        paramsMap.put("satelliteId", this.satelliteId.toString());
//        paramsMap.put("channel", this.strategy.getInsChannel());
//        paramsMap.put("data", ins);
        //换open feign##########
//        CommonResponse<Object> response = (CommonResponse<Object>) HttpUtil.requestByGateway(
//                HttpUtil.RequestType.POST_FORM,
//                backendUrl,
//                JacksonUtil.toJsonString(paramsMap),
//                null);
//        log.info("虚拟信道[{}]数传重传指令生成成功！指令为[{}] 原始指令：{}", this.channelName, response.getInfo(), ins);
//        return String.valueOf(response.getInfo());
        return  null;
    }

    /**
     * 获取两帧虚拟信道帧计数的差值
     *
     * @param preFrame             前一数传帧
     * @param currentFrame         当前数传帧
     * @param channelCountCarryVal 帧计数进位值
     * @param addressFrameNum      帧地址数传帧数量
     */
    public Long getFrameDifferentValue(DataTransmissionFrame preFrame,
                                       DataTransmissionFrame currentFrame,
                                       Long channelCountCarryVal,
                                       Integer addressFrameNum) {
        Long diffVal = DataTransmissionFrameUtil.getDifferentValueStrictly(preFrame, currentFrame, channelCountCarryVal, addressFrameNum);
        log.info("虚拟信道[{}]计算两帧之间差值，前帧计数[{}]，当前帧计数[{}]，差值为[{}]", this.channelName, preFrame.getChannelCount(), currentFrame.getChannelCount(), diffVal);
        return diffVal;
    }

    /**
     * 落盘数据到文件
     */
    public void writeFrames(List<DataTransmissionFrame> frames) {
        try {
            /* 数据落盘 */
            for (DataTransmissionFrame buf : frames) {
                this.outputStream.write(buf.getData());
            }
            log.info("虚拟信道[{}]数据落盘成功！落盘数量[{}]", this.channelName, frames.size());
        } catch (Exception e) {
            log.error(String.format("虚拟信道[%s]数据落盘失败，原因为：", this.channelName), e);
        }
    }

    /**
     * 从等待缓冲区中申请数据
     */
    public List<DataTransmissionFrame> applyBufferData() {
        List<DataTransmissionFrame> frames = this.retransmitBuffer.applyFrames();
        log.info("虚拟信道[{}]处理区开始申请数据...", this.channelName);
        while (CollectionUtil.isEmpty(frames)) {
            if (!this.handling) {
                break;
            }
//            System.out.println(this.randId);
            // 若申请不到数据，等待100ms继续申请
            log.info("{} {} 虚拟信道[{}]处理区申请数据失败！等待中...", randId, handling, this.channelName);
            ThreadUtil.safeSleep(1000);
            frames = this.retransmitBuffer.applyFrames();
        }
        log.info("虚拟信道[{}]处理区申请数据成功！", this.channelName);
        return frames;
    }

    /**
     * 实时数传接收结束
     */
    public void finish(List<DataTransmissionFrame> frames) throws Exception {
        /* 结束处置 */
        log.info("虚拟信道[{}]指令重传线程池，已完成[{}]条重传指令生成，存在[{}]条重传未处理！", this.channelName,
                ((ThreadPoolExecutor) this.singleThreadThreadPool).getCompletedTaskCount(),
                ((ThreadPoolExecutor) this.singleThreadThreadPool).getQueue().size());
        this.handling = false;
        log.info("虚拟信道[{}]数据重传处置结束！", this.channelName);
        /* 直接刷新缓冲区中数据落盘 */
        this.writeFrames(frames);
        this.outputStream.flush();
        /* 虚拟信道数据去重并重排序 */
        try {
            uniqueAndSort(file);
        } catch (Exception e) {
            log.error(String.format("虚拟信道[%s]去重排序异常！", this.channelName), e);
        }
        log.info("{}虚拟信道[{}]处理完成", randId, this.channelName);
    }

    /**
     * 虚拟信道数据去重排序（根据地址与帧计数去重排序）
     */
    public List<DataTransmissionFrame> uniqueAndSort(File file) throws Exception {
        /* 数传虚拟信道数传帧数据的读取 */
        byte[] buf = new byte[this.parseConfig.getFrameLen()];
        BufferedInputStream inputStream = new BufferedInputStream(new FileInputStream(file));
        List<DataTransmissionFrame> frames = new ArrayList<>();
        while (inputStream.read(buf) != -1) {
            DataTransmissionFrame frame = new DataTransmissionFrame(this.satelliteId, buf, this.parseConfig);
            frames.add(frame);
            buf = new byte[this.parseConfig.getFrameLen()];
        }
        inputStream.close();

        /* 虚拟信道数传帧数据的去重与排序 */
        // 数据去重
        List<DataTransmissionFrame> distinctFrames = new ArrayList<>();
        frames.stream()
                .filter(distinctByKey(o -> o.getAddress() + "_" + o.getChannelCount()))
                .forEach(distinctFrames::add);
        // 数据排序
        Long carryVal = parseConfig.getChannelCountCarryVal();
        Long halfCarryVal = carryVal >> 1;
        distinctFrames = distinctFrames.stream()
                .sorted((e1, e2) -> {
                            String address1 = e1.getAddress();
                            String address2 = e2.getAddress();
                            Long count1 = e1.getChannelCount();
                            Long count2 = e2.getChannelCount();

                            /* 帧地址相同，进行帧计数的比较 */
                            if (address1.equals(address2)) {
                                if (count1 > halfCarryVal) {
                                    count1 = count1 - carryVal;
                                }
                                if (count2 > halfCarryVal) {
                                    count2 = count2 - carryVal;
                                }
                                return count1.compareTo(count2);
                            } else {
                                if (HexUtil.hexToLong(address1) > HexUtil.hexToLong(address2)) {
                                    return 1;
                                } else {
                                    return -1;
                                }

                            }
                        }
                ).collect(Collectors.toList());

        /* 删除源文件 */
        String absolutePath = file.getAbsolutePath();
        file.delete();
        File sortedFile = new File(absolutePath.split("\\.")[0] + "_sorted.dat");
        if (sortedFile.exists()) {
            sortedFile.delete();
        }
        /* 输出去重排序后的数传数据 */
        BufferedOutputStream outputStream = new BufferedOutputStream(new FileOutputStream(sortedFile, true));
        distinctFrames.forEach(e -> {
            try {
                outputStream.write(e.getChannelData());
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        });
        outputStream.flush();
        outputStream.close();
        return distinctFrames;
    }

    /**
     * 对象去重断言
     */
    private static <T> Predicate<T> distinctByKey(Function<? super T, ?> keyExtractor) {
        Map<Object, Boolean> seen = new ConcurrentHashMap<>();
        // putIfAbsent方法添加键值对，如果map集合中没有该key对应的值，则直接添加，并返回null，如果已经存在对应的值，则依旧为原来的值。
        // 如果返回null表示添加数据成功(不重复)，不重复(null==null :TRUE)
        return t -> seen.putIfAbsent(keyExtractor.apply(t), Boolean.TRUE) == null;
    }
}
