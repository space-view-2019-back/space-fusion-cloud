package com.ht.cloud.model.bo;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.io.checksum.crc16.CRC16CCITTFalse;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.model.entity.BDataBlockType;
import com.ht.cloud.model.entity.BDataBlockTypeDetail;
import com.ht.cloud.model.entity.BInstructionBlockCategoryDetail;
import com.ht.cloud.model.entity.RDataBlockInstructionCategoryType;
import com.ht.cloud.model.enums.CustomBlockGenerateFormat;
import com.ht.cloud.model.enums.DataBlockValueType;
import com.ht.cloud.utils.*;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.enums.RadixEnum;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.*;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @program: sat-manager-cloud
 * @description: 通用指令生成
 * @author: JiachengLai
 * @create: 2021-05-09
 **/
@Slf4j
public class NormalInstruction extends BaseInstruction {
    private final String addressCode; // 地址同步字
    private final String satCode; // 航天器标识字
    private final String xorKey; // 异或字
    private String aesId; // 加密卫星ID
    private final LocalDateTime baseTime; // 基准时间
    private final Map<String, String> methodCodeMap; // 不对指令长度对应的方式字

    public NormalInstruction(String addressCode, String satCode, String xorKey, Map<String, String> methodCodeMap, LocalDateTime baseTime) {
        this.addressCode = addressCode;
        this.satCode = satCode;
        String[] xorKeyInfos = xorKey.split("@");
        if (xorKeyInfos.length == 2) {
            aesId = xorKeyInfos[1];
        }
        this.xorKey = xorKeyInfos[0];
        this.methodCodeMap = methodCodeMap;
        this.baseTime = baseTime;
    }

    /**
     * 获取主导头中的帧长（10bit）
     *
     * @param data 遥测注入数据中的数据域（9、57、121、249字节）
     * @return 二进制帧长
     */
    public static String getFrameLengthBin(String data) {
        int dataByteLen = data.length() >> 1;
        if (!Arrays.asList(9, 57, 121, 249).contains(dataByteLen)) {
           throw new InvalidParamException("遥测注入数据中的数据域长度不为9|57|121|249字节");
        }
        int injectionDataByteLen = 5 + dataByteLen + 2; // 主导头5字节，差错控制域2字节
        return StrUtil.padPre(Integer.toBinaryString(injectionDataByteLen - 1), 10, '0');
    }

    /**
     * 生成直接指令
     *
     * @param directIns 直接指令码
     */
    @Override
    public String generateDirectInstructionFrame(String directIns) {
        String bootCode = HexUtil.binToHex(StrUtil.repeat("10", 128 >> 1)); // 引导码
        String addressCode = this.addressCode; // 地址同步字
        String methodCode = "CC"; // 方式字
        directIns = aesEncrypted(directIns);
        return StrUtil.concat(true, bootCode, addressCode, methodCode, directIns);
    }

    public static void main(String[] args) {
//        List<Long> temCustomCfg = new ArrayList<>();
//        temCustomCfg.add(1L);
//        temCustomCfg.add(1L);
//        System.out.println(JacksonUtil.jsonToList("[1,1]", Long.class));
        long insBaseTime = (long) (Duration.between(LocalDateTimeUtil.parse("2020-01-01 08:00:00", DatePattern.NORM_DATETIME_PATTERN)
                , LocalDateTimeUtil.parse("2024-08-16 06:44:23", DatePattern.NORM_DATETIME_PATTERN)).toMillis() / 1e3);
        System.out.println(insBaseTime);
        System.out.println(HexUtil.toFixedLengthHexString(insBaseTime - 300, 8));
    }

    /**
     * 生成间接指令（注入数据遥控帧格式）
     *
     * @param indirectIns 间接指令码
     */
    @Override
    public String generateIndirectInstructionFrame(String indirectIns) {
        return this.generateRemoteControlFrame(this.generateIndirectInstructionBlock(indirectIns));
    }

    @Override
    public String generateInstructionBlock(List<BInstructionBlockCategoryDetail> categoryDetails
            , LocalDateTime startTime, LocalDateTime endTime, Map<Long, String> idSelectedOptionMap) {
        /* 转UTC时间，星上时间是UTC */
        if (ObjectUtil.isNotNull(startTime)) {
            startTime = startTime.minusHours(8);
        }
        if (ObjectUtil.isNotNull(endTime)) {
            endTime = endTime.minusHours(8);
        }

        List<InstructionBlockContent> instructionBlockContents = new ArrayList<>();
        for (BInstructionBlockCategoryDetail categoryDetail : categoryDetails) {/* 获取指令内容 */
            String instructionCode;
            String instructionOption = categoryDetail.getInstructionOption();
            switch (categoryDetail.getInstructionType()) {
                case FIXED_COMMAND: // 固定指令
                    instructionCode = instructionOption;
                    break;
                case OPTIONAL_COMMAND: // 可选指令:
                {
                    String selectedOption = idSelectedOptionMap.get(categoryDetail.getId());
                    if (StrUtil.isEmpty(selectedOption)) {
                        String instructionDefault = categoryDetail.getInstructionDefault();
                        if (StrUtil.isEmpty(instructionDefault)) {
                           throw new InvalidParamException("数据块生成异常，可选指令默认值为空！");
                        }
                        instructionCode = JacksonUtil.parseObject(instructionOption, HashMap.class).get(instructionDefault).toString();
                    } else {
                        instructionCode = JacksonUtil.parseObject(instructionOption, HashMap.class).get(selectedOption).toString();
                    }
                }
                break;
                case USER_INPUT_COMMAND: // 用户输入指令:
                {
                    String selectedOption = idSelectedOptionMap.get(categoryDetail.getId());
                    if (StrUtil.isEmpty(selectedOption)) {
                        String instructionDefault = categoryDetail.getInstructionDefault();
                        if (StrUtil.isEmpty(instructionDefault)) {
                           throw new InvalidParamException("数据块生成异常，可选指令默认值为空！");
                        }
                        instructionCode = instructionDefault;
                    } else {
                        instructionCode = selectedOption;
                    }
                }
                break;
                default:
                   throw new InvalidParamException("指令块生成异常，不存在的instructionType！");
            }

            /* 获取任务时间 */
            Integer offsetTime = categoryDetail.getOffsetTime();
            long insBaseTime;
            switch (categoryDetail.getOffsetTimeType()) {
                case 1: // 时间偏移量基于任务开始时间
                    insBaseTime = (long) (Duration.between(baseTime, startTime).toMillis() / 1e3);
                    break;
                case 2: // 时间偏移量基于任务结束时间
                    insBaseTime = (long) (Duration.between(baseTime, endTime).toMillis() / 1e3);
                    break;
                default:
                   throw new InvalidParamException("指令块生成异常，不存在的offsetTimeType！");
            }
            instructionBlockContents.add(new InstructionBlockContent(insBaseTime + offsetTime, instructionCode));
        }
        return this.generateInstructionBlock(instructionBlockContents);
    }

    @Override
    public String generateInstructionBlock(List<InstructionBlockContent> instructionBlockContents) {
        int instructionNum = instructionBlockContents.size();
        StringBuilder stringBuilder = new StringBuilder();
        String sign = "80"; // 程控指令块标识
        String effectiveData = HexUtil.toFixedLengthHexString(8 * instructionNum + 2, 2); // 有效数据长度，8*n+2(n为指令条数)
        String placeHolder = "00"; // 保留字
        String insNum = HexUtil.toFixedLengthHexString(instructionNum, 2); // 指令条数
        stringBuilder.append(sign).append(effectiveData).append(placeHolder).append(insNum);

        instructionBlockContents.forEach(instructionBlockContent -> {
            String insTime = HexUtil.toFixedLengthHexString(instructionBlockContent.getOffsetTime(), 8);
            stringBuilder.append(insTime).append(instructionBlockContent.getInstructionContent());
        });

        /* 程控指令块补AA,长须需为249 */
        String insBlock = StrUtil.padAfter(stringBuilder.toString(), 249 << 1, "A");

        String header = "0" + this.satCode + "40FF00"; // 程控指令块固定为这个
        String errorControlCode = CalculateUtil.getXorSumForHex(header + insBlock); // 计算差错控制域
        return header + insBlock + errorControlCode;
    }

    /**
     * 根据UploadInstruction生成数据块
     */
    @Override
    public String generateDataBlock(UploadInstruction instruction) {
        String headerBin = StrUtil.concat(false, "00", "0", "0", "00",
                HexUtil.hex2Bin(this.satCode).substring(2), HexUtil.hex2Bin(instruction.getChannelCode()).substring(2),
                "0011111111", "00000000");
        String header = HexUtil.binToHex(headerBin);
        String insBlock = StrUtil.padAfter(instruction.getContent(), 249 << 1, 'A');
        String errorControlCode = CalculateUtil.getXorSumForHex(header + insBlock); // 计算差错控制域
        return header + insBlock + errorControlCode;
    }

    /**
     * 生成间接指令（遥控注入数据）
     *
     * @param indirectIns 间接指令码
     */
    @Override
    public String generateIndirectInstructionBlock(String indirectIns) {
        /* 生成指令内容 */
        String indirectInsBlock = StrUtil.concat(true, "20", "06", "00", "01", indirectIns, "AA");
        /* 生成头内容 */
        String headerBin = StrUtil.concat(true, "00", "0", "0", "00",
                HexUtil.toFixedLengthBinString(Integer.parseInt(this.satCode, 16), 10)
                , "010000", getFrameLengthBin(indirectInsBlock), "00000000"); // 间接指令主导头
        String header = HexUtil.binToHex(headerBin);
        /* 生成差错控制域 */
        String errorControlCode = CalculateUtil.getXorSumForHex(header + indirectInsBlock); // 计算差错控制域
        return header + indirectInsBlock + errorControlCode;
    }

    @Override
    public String generateDataBlock(List<RDataBlockInstructionCategoryType> categoryTypes, LocalDateTime startTime, LocalDateTime endTime, Map<Long, String> idSelectedOptionMap) {
        /* 转UTC时间，星上时间是UTC */
        if (ObjectUtil.isNotNull(startTime)) {
            startTime = startTime.minusHours(8);
        }
        if (ObjectUtil.isNotNull(endTime)) {
            endTime = endTime.minusHours(8);
        }
        Long satelliteId = ServiceUtil.instance.getBlockCategoryService().getById(categoryTypes.get(0).getCategoryId()).getSatelliteId();
        List<Long> temCustomCfg = JacksonUtil.jsonToList(ServiceUtil.instance
                .getSatBasicFeignService().customDictGet(SatCustomDictGlobalConstant.INS_TEMPLATE_CUSTOM_TMP_BLOCK_CFG).getInfo(), Long.class);
        if (CollectionUtil.isNotEmpty(temCustomCfg) && temCustomCfg.contains(satelliteId)) {
            return generateTmpDataBlock(categoryTypes, startTime, endTime, idSelectedOptionMap);
        }
        /* 获取数据块内容List */
        Map<Long, List<DataBlockContent>> typeIdContentMap = new HashMap<>();
        for (RDataBlockInstructionCategoryType categoryType : categoryTypes) {/* 获取任务时间 */
            Integer offsetTime = categoryType.getOffsetTime();
            long insBaseTime;
            switch (categoryType.getOffsetTimeType()) {
                case 1: // 时间偏移量基于任务开始时间
                    insBaseTime = (long) (Duration.between(baseTime, startTime).toMillis() / 1e3);
                    break;
                case 2: // 时间偏移量基于任务结束时间
                    insBaseTime = (long) (Duration.between(baseTime, endTime).toMillis() / 1e3);
                    break;
                default:
                   throw new InvalidParamException("数据块生成异常，不存在的offsetTimeType！");
            }
            /* 组程控数据块中的具体内容 */
            BDataBlockType dataBlockType = ServiceUtil.instance.getDataBlockTypeService().lambdaQuery().eq(BDataBlockType::getId, categoryType.getTypeId()).one();
            List<BDataBlockTypeDetail> blockTypeDetailList = ServiceUtil.instance.getDataBlockTypeDetailService().lambdaQuery()
                    .eq(BDataBlockTypeDetail::getDataBlockTypeId, dataBlockType.getId())
                    .orderByAsc(BDataBlockTypeDetail::getByteOffset)
                    .list();
            List<DataBlockContent> dataBlockContentList = new ArrayList<>();
            blockTypeDetailList.forEach(blockTypeDetail -> {
                Long blockTypeDetailId = blockTypeDetail.getId();
                int hexLen = blockTypeDetail.getByteLength() << 1;
                String content;
                String valueOption = blockTypeDetail.getValueOption();
                String valueDefault = blockTypeDetail.getValueDefault();
                switch (blockTypeDetail.getValueType().getType()) {
                    case 1: // 固定值
                        content = StrUtil.padPre(valueOption.toUpperCase(), hexLen, '0');
                        break;
                    case 2: { // 可选值
                        String selectedOption = idSelectedOptionMap.get(blockTypeDetailId);
                        if (selectedOption == null) {
                            if (valueDefault == null) {
                               throw new InvalidParamException("数据块生成异常，可选数据块默认值为空！");
                            }
                            content = JacksonUtil.parseObject(valueOption, HashMap.class).get(valueDefault).toString();
                        } else {
                            content = JacksonUtil.parseObject(valueOption, HashMap.class).get(selectedOption).toString();
                        }
                        content = StrUtil.padPre(content.toUpperCase(), hexLen, '0');
                    }
                    break;
                    case 3: { // 用户输入值
                        String selectedOption = idSelectedOptionMap.get(blockTypeDetailId);
                        if (selectedOption == null) {
                            if (valueDefault == null) {
                               throw new InvalidParamException("数据块生成异常，自定义输入数据为空！");
                            } else {
                                selectedOption = valueDefault;
                            }
                        }
                        content = StrUtil.padPre(selectedOption.toUpperCase(), hexLen, '0');
                    }
                    break;
                    default:
                       throw new InvalidParamException("数据块生成异常，不存在的Type！");
                }
                dataBlockContentList.add(new DataBlockContent(categoryType.getChannelCode(), insBaseTime + offsetTime, content));
            });
            typeIdContentMap.put(categoryType.getTypeId(), dataBlockContentList);
        }

        Map<Long, Integer> customCfgMap = JacksonUtil.jsonToMap(ServiceUtil.instance.
                getSatBasicFeignService().customDictGet(SatCustomDictGlobalConstant.INS_TEMPLATE_CUSTOM_BLOCK_CFG).getInfo(), Long.class, Integer.class);
        Integer offsetByte = customCfgMap.get(satelliteId);
        if (ObjectUtil.isNull(offsetByte)) {
            return generateDefaultDataBlock(typeIdContentMap);
        }
        return this.generateSysDataBlock(offsetByte, typeIdContentMap);
    }

    public String generateTmpDataBlock(List<RDataBlockInstructionCategoryType> categoryTypes, LocalDateTime startTime, LocalDateTime endTime, Map<Long, String> idSelectedOptionMap) {
        // 因为这里要通用，所有去最大数据249字节减去11字节的余量
        int splitSize = 238;
        /* 获取数据块内容List */
        Map<Long, LinkedHashMap<Integer, List<DataBlockContent>>> typeIdContentGroupMap = new HashMap<>();
        for (RDataBlockInstructionCategoryType categoryType : categoryTypes) {/* 获取任务时间 */
            Integer offsetTime = categoryType.getOffsetTime();
            long insBaseTime;
            switch (categoryType.getOffsetTimeType()) {
                case 1: // 时间偏移量基于任务开始时间
                    insBaseTime = (long) (Duration.between(baseTime, startTime).toMillis() / 1e3);
                    break;
                case 2: // 时间偏移量基于任务结束时间
                    insBaseTime = (long) (Duration.between(baseTime, endTime).toMillis() / 1e3);
                    break;
                default:
                   throw new InvalidParamException("数据块生成异常，不存在的offsetTimeType！");
            }
            /* 组程控数据块中的具体内容 */
            BDataBlockType dataBlockType = ServiceUtil.instance.getDataBlockTypeService().lambdaQuery().eq(BDataBlockType::getId, categoryType.getTypeId()).one();
            List<BDataBlockTypeDetail> blockTypeDetailList = ServiceUtil.instance.getDataBlockTypeDetailService().lambdaQuery()
                    .eq(BDataBlockTypeDetail::getDataBlockTypeId, dataBlockType.getId())
                    .orderByAsc(BDataBlockTypeDetail::getByteOffset)
                    .list();
            LinkedHashMap<Integer, List<DataBlockContent>> dataBlockContentGroupMap = new LinkedHashMap<>();
            AtomicInteger byteTotalAtomic = new AtomicInteger(0), insGroupAtomic = new AtomicInteger(1);
            dataBlockContentGroupMap.put(insGroupAtomic.get(), new ArrayList<>());
            for (int idx = 0; idx < blockTypeDetailList.size(); idx++) {
                BDataBlockTypeDetail blockTypeDetail = blockTypeDetailList.get(idx);
                Long blockTypeDetailId = blockTypeDetail.getId();
                Integer groupId = insGroupAtomic.get();
                if (byteTotalAtomic.addAndGet(blockTypeDetail.getByteLength()) > splitSize && idx > 0) {
                    groupId = insGroupAtomic.incrementAndGet();
                    dataBlockContentGroupMap.put(groupId, new ArrayList<>());
                    byteTotalAtomic.set(blockTypeDetail.getByteLength());
                }

                int hexLen = blockTypeDetail.getByteLength() << 1;
                String content = null;
                String valueOption = blockTypeDetail.getValueOption();
                String valueDefault = blockTypeDetail.getValueDefault();
                CustomBlockGenerateFormat generateFormat = CustomBlockGenerateFormat.ELONGATE_BLOCK_DATA;
                String selectedOption = idSelectedOptionMap.get(blockTypeDetailId);
                switch (blockTypeDetail.getValueType()) {
                    case FIXED, INSTRUCTION -> {
                        // 固定值
                        content = valueOption;
                    }
                    case SELECT -> {
                        // 可选值
                        if (selectedOption == null) {
                            if (valueDefault == null) {
                               throw new InvalidParamException("数据块生成异常，可选数据块默认值为空！");
                            }
                            content = JacksonUtil.parseObject(valueOption, HashMap.class).get(valueDefault).toString();
                        } else {
                            content = JacksonUtil.parseObject(valueOption, HashMap.class).get(selectedOption).toString();
                        }
                    }
                    case CUSTOM_INPUT -> {
                        // 用户输入值
                        if (selectedOption == null) {
                            if (valueDefault == null) {
                               throw new InvalidParamException("数据块生成异常，自定义输入数据为空！");
                            } else {
                                selectedOption = valueDefault;
                            }
                        }
                        content = selectedOption;
                        if (content.length() != hexLen) {
                            content = StrUtil.padAfter(content.toUpperCase(), hexLen, valueDefault.substring(0, 1));
                        }
                    }
                    case DATA_BLOCK -> {
                        // 数据块(这种必须填写完整)
                        if (selectedOption == null) {
                            if (valueDefault == null) {
                               throw new InvalidParamException("数据块生成异常，【数据块】输入数据为空！");
                            } else {
                                selectedOption = valueDefault;
                            }
                        }
                        // 4.5.4.6 载荷专用加长数据块格式按这种来处理
                        if (blockTypeDetail.getByteLength() == 249) {
                            generateFormat = CustomBlockGenerateFormat.LOAD_LONG_BLOCK_DATA;
                        }
                        content = selectedOption;
                    }
                    case ANGLE_CONVERT -> {
                        // 角度转换
                        if (selectedOption == null) {
                            if (valueDefault == null) {
                               throw new InvalidParamException("数据块生成异常，【角度转换】输入数据为空！");
                            } else {
                                selectedOption = valueDefault;
                            }
                        }
                        // 将角度转换为弧度
                        double radians = Math.toRadians(Double.valueOf(selectedOption));
                        // 将弧度转换为16进制字符串
                        content = HexUtil.toHex((float) radians);
                    }
                }
                content = StrUtil.padPre(content.toUpperCase(), hexLen, '0');

                if (StrUtil.isNotBlank(blockTypeDetail.getValueRegex())
                        && !content.matches(blockTypeDetail.getValueRegex())) {
                   throw new InvalidParamException("【输入数据】不满足正在表达式， " + blockTypeDetail.getDescription() + " >>>>>   " + blockTypeDetail.getValueRegex());
                }
                DataBlockContent dataBlockContent = new DataBlockContent(categoryType.getChannelCode(), insBaseTime + offsetTime, content, blockTypeDetail.getDescription(), generateFormat);
                dataBlockContent.setValueType(blockTypeDetail.getValueType());
                dataBlockContentGroupMap.get(groupId).add(dataBlockContent);
                dataBlockContentGroupMap.get(groupId).forEach(item -> item.setGenerateFormat(dataBlockContent.getGenerateFormat()));
                if (ObjectUtil.isNotNull(categoryType.getApplicationId()) && idSelectedOptionMap.containsKey(blockTypeDetailId)) {
                    dataBlockContent.setApplicationId(categoryType.getApplicationId());
                }
            }
            typeIdContentGroupMap.put(categoryType.getTypeId(), dataBlockContentGroupMap);
        }
        return this.generateTmpDataBlock(typeIdContentGroupMap);
    }

    public String generateTmpDataBlock(Map<Long, LinkedHashMap<Integer, List<DataBlockContent>>> typeIdContentGroupMap) {
        List<String> insList = new ArrayList<>();
        typeIdContentGroupMap.forEach((typeId, dataBlockContentMap) -> {
            dataBlockContentMap.forEach((sortId, dataBlockContentList) -> {
                CustomBlockGenerateFormat blockGenerateFormat = dataBlockContentList.get(0).getGenerateFormat();
                switch (blockGenerateFormat) {
                    case ELONGATE_BLOCK_DATA -> {
                        insList.add(generateTmpDataBlock(dataBlockContentList));
                    }
                    case LOAD_LONG_BLOCK_DATA -> {
                        insList.add(generateTmpLoadDataBlock(dataBlockContentList));
                    }
                }
            });
        });
        log.info("==>> {}", JacksonUtil.toJsonString(insList));
        return CollectionUtil.join(insList, StrUtil.AT);
    }

    private String generateTmpLoadDataBlock(List<DataBlockContent> dataBlockContentList) {
        // 超长载荷，肯定是1条进行多拆分
        DataBlockContent current = dataBlockContentList.get(0);
        log.info("【249B】载荷码拆分==》》");
        String content = current.getContent(), dataContent1 = StrUtil.subByHex(content, 0, 237), dataContent2 = StrUtil.subByHex(content, 237, 12);
        // 4.5.4.6 载荷专用加长数据块格式 采用星务虚拟信道10H
        /**
         * 分包序列号(1B) 第一包为00H,第二包为01H
         * 星上时间秒值(4B)-与本次程控块执行时间相同，用于区分数据块
         * 虚拟信道识别字(1B) -转发给PP载荷A则为24H，转发给PP载荷B为25H）
         * 有效字节数(1B) -有效字节数为数据内容长度m+1 (249B-固填250即FA)
         * 本次程控块执行时间(4B)，单位：秒
         * 本次上注数据块上注指令转发长度(1B)-固定256即00
         *
         */
        StringBuilder blockContent1 = new StringBuilder("00");
        blockContent1.append(HexUtil.toFixedLengthHexString(current.getOffsetTime(), 8));
        blockContent1.append(current.getDesc().contains("载荷A") ? "24" : "25");
        blockContent1.append("FA");
        blockContent1.append(HexUtil.toFixedLengthHexString(current.getOffsetTime(), 8));
        blockContent1.append("00");
        blockContent1.append(dataContent1);

        StringBuilder blockContent2 = new StringBuilder("01");
        blockContent2.append(HexUtil.toFixedLengthHexString(current.getOffsetTime(), 8));
        blockContent2.append(dataContent2);
        String insFrame1 = generateTmpLoadData(blockContent1.toString()), insFrame2 = generateTmpLoadData(StrUtil.padAfter(blockContent2.toString(), 249 << 1, "A"));

        String appendColon = ObjectUtil.isNotNull(current.getApplicationId()) ? (StrUtil.COLON + current.getApplicationId()) : StrUtil.EMPTY;
        return insFrame1 + appendColon + StrUtil.AT + insFrame2 + appendColon;
    }

    public String generateTmpDataBlock(List<DataBlockContent> dataBlockContentList) {
        List<DataBlockContent> calcDataBlockContentList = new ArrayList<>();

        StringBuffer dataBuffer = new StringBuffer();
        // 判断是否有【数据块】需要切割，如果没有，进行数据块拼接
        dataBlockContentList.forEach(dataBlockContent -> {
            if (DataBlockValueType.DATA_BLOCK.equals(dataBlockContent.getValueType())) {
                calcDataBlockContentList.add(new DataBlockContent(dataBuffer.toString(), dataBlockContent.getApplicationId()));
                dataBuffer.setLength(0);
                calcDataBlockContentList.add(dataBlockContent);
            } else {
                dataBuffer.append(dataBlockContent.getContent());
            }
        });
        // 剩余数据拼接
        if (dataBuffer.length() != 0) {
            calcDataBlockContentList.add(new DataBlockContent(dataBuffer.toString(), dataBlockContentList.getLast().getApplicationId()));
            dataBuffer.setLength(0);
        }

        DataBlockContent current = dataBlockContentList.get(0);
        StringBuilder blockContentBuffer = new StringBuilder();
        // 程控数据块拼接
        calcDataBlockContentList.forEach(dataBlockContent -> {
            /**
             * 拼接格式：
             * 虚拟信道识别字(1-Byte)
             * 程控数据块字节数 (1-Byte)= 上注指令长度 + 数据块程控数据的长度
             * 执行时间(4-Byte)
             * 上注指令长度 = 数据块程控数据的长度(计算)
             */
            StringBuilder blockContent = new StringBuilder(current.getChannelCode());
            int blockByteSize = (dataBlockContent.getContent().length() >> 1);
            blockContent.append(HexUtil.toFixedLengthHexString(blockByteSize + 1, 2));
            blockContent.append(HexUtil.toFixedLengthHexString(current.getOffsetTime(), 8));
            blockContent.append(HexUtil.toFixedLengthHexString(getDataBlockLength(blockByteSize), 2));
            blockContent.append(dataBlockContent.getContent());
            blockContentBuffer.append(blockContent);
        });

//        int blockNum = 1;
        String insNum = HexUtil.toFixedLengthHexString(calcDataBlockContentList.size(), 2); // 指令条数
        String sign = "4F"; // 程控指令块标识
        /* 数据块程控指令标识
         + 本次上注有效字节数(1-Byte)
          +指令条数(1-Byte)
          + 【数据域】 程控指令块补AA,长须需为249 */
        String insBlock = StrUtil.padAfter(sign + HexUtil.toFixedLengthHexString((blockContentBuffer.length() / 2), 2) + insNum + blockContentBuffer, 249 << 1, "A");
        String header = "0" + this.satCode + "40FF00"; // 程控指令块固定为这个
        String errorControlCode = CalculateUtil.getXorSumForHex(header + insBlock); // 计算差错控制域

        List<DataBlockContent> appInsList = dataBlockContentList.stream().filter(item -> ObjectUtil.isNotNull(item.getApplicationId())).toList();
        String appendColon = CollectionUtil.isNotEmpty(appInsList) ? (StrUtil.COLON + appInsList.get(0).getApplicationId()) : StrUtil.EMPTY;
        return header + insBlock + errorControlCode + appendColon;
    }

    /**
     * 遥控注入数据包装
     *
     * @param insBlock
     * @return
     */
    public String generateTmpLoadData(String insBlock) {
        String header = "0" + this.satCode + "88FF00";
        String errorControlCode = CalculateUtil.getXorSumForHex(header + insBlock); // 计算差错控制域
        return header + insBlock + errorControlCode;
    }


    @Override
    public String generateDataBlock(Map<Long, List<DataBlockContent>> typeIdContentMap) {
        return generateDefaultDataBlock(typeIdContentMap);
    }

    public String generateDefaultDataBlock(Map<Long, List<DataBlockContent>> typeIdContentMap) {
        int blockNum = typeIdContentMap.size();

        StringBuilder stringBuilder = new StringBuilder();
        String sign = "B0"; // 程控指令块标识
        String placeHolder = "00"; // 保留字
        String insNum = HexUtil.toFixedLengthHexString(blockNum, 2); // 指令条数
        stringBuilder.append(sign).append(placeHolder).append(insNum);

        typeIdContentMap.forEach((typeId, dataBlockContentList) -> {
            StringBuilder blockContent;
            DataBlockContent current = dataBlockContentList.get(0);
            /* 当前块条内容先加上虚拟信道号和时间 */
            blockContent = new StringBuilder(current.getChannelCode() + HexUtil.toFixedLengthHexString(current.getOffsetTime(), 8));
            for (DataBlockContent dataBlockContent : dataBlockContentList) {
                blockContent.append(dataBlockContent.getContent());
            }
            /* 判断当前块条内容长度是否够30字节，否则补A */
            if (blockContent.length() > 60) {
               throw new InvalidParamException("数据块生成异常，数据块中条内容总长度大于30字节！");
            }
            stringBuilder.append(StrUtil.padAfter(blockContent.toString(), 60, "A"));
        });

        /* 程控指令块补AA,长须需为249 */
        String insBlock = StrUtil.padAfter(stringBuilder.toString(), 249 << 1, "A");

        String header = "0" + this.satCode + "40FF00"; // 程控指令块固定为这个
        String errorControlCode = CalculateUtil.getXorSumForHex(header + insBlock); // 计算差错控制域
        return header + insBlock + errorControlCode;
    }

    public String generateSysDataBlock(Integer offsetByte, Map<Long, List<DataBlockContent>> typeIdContentMap) {
        StringBuilder stringBuilder = new StringBuilder();
        // 因为是发到控制，所有固定128
        int byteSize = 128;
        typeIdContentMap.forEach((typeId, dataBlockContentList) -> {
            DataBlockContent current = dataBlockContentList.get(0);
            StringBuilder calcBlockContent = new StringBuilder(HexUtil.toFixedLengthHexString(byteSize + offsetByte, 2));
            for (DataBlockContent dataBlockContent : dataBlockContentList) {
                calcBlockContent.append(dataBlockContent.getContent());
            }
            /**
             * 拼接格式：
             * 虚拟信道识别字(1-Byte)
             * 程控数据块字节数 (1-Byte)= 上注指令长度+数据块程控数据的长度
             * 执行时间(4-Byte)
             * 上注指令长度+数据块程控数据的长度(计算)
             */
            StringBuilder blockContent = new StringBuilder(current.getChannelCode());
            blockContent.append(HexUtil.toFixedLengthHexString((calcBlockContent.length() / 2), 2));
            blockContent.append(HexUtil.toFixedLengthHexString(current.getOffsetTime(), 8));
            blockContent.append(calcBlockContent);
            int blockByteSize = blockContent.length() >> 2;
            if (blockByteSize > 128) {
               throw new InvalidParamException("数据块生成异常，数据块中条内容总长度支持：" + byteSize + "字节！");
            }
            stringBuilder.append(blockContent);
        });
        int blockNum = typeIdContentMap.size();
        String insNum = HexUtil.toFixedLengthHexString(blockNum, 2); // 指令条数
        String sign = "87"; // 程控指令块标识
        /* 数据块程控指令标识 + 本次上注有效字节数(1-Byte) +指令条数(1-Byte) + 数据域 程控指令块补AA,长须需为249 */
        String insBlock = StrUtil.padAfter(sign + HexUtil.toFixedLengthHexString((stringBuilder.length() / 2), 2) + insNum + stringBuilder, 249 << 1, "A");
        String header = "0" + this.satCode + "40FF00"; // 程控指令块固定为这个
        String errorControlCode = CalculateUtil.getXorSumForHex(header + insBlock); // 计算差错控制域
        return header + insBlock + errorControlCode;
    }

    /**
     * 生成注入数据遥控帧
     *
     * @param data 遥测注入数据
     */
    @Override
    public String generateRemoteControlFrame(String data) {
        String bootCode = HexUtil.binToHex(StrUtil.repeat("10", 128 >> 1)); // 引导码
        String addressCode = this.addressCode; // 地址同步字
        String methodCode = this.calcMethodCode(data); // 计算方式字
        /* 内容加扰 */
        String encryptedData = CalculateUtil.xor(data, RadixEnum.HEX, xorKey, RadixEnum.HEX, RadixEnum.HEX); // 加扰后注入数据
        encryptedData = aesEncrypted(encryptedData);
        /* 计算CRC */
        CRC16CCITTFalse crc16CCITTFalse = new CRC16CCITTFalse();
        crc16CCITTFalse.update(HexUtil.hexToBytes(encryptedData));
        String crc = StrUtil.padPre(crc16CCITTFalse.getHexValue().toUpperCase(), 4, '0');
        return StrUtil.concat(true, bootCode, addressCode, methodCode, encryptedData, crc);
    }

    private String aesEncrypted(String encryptedData) {
        if (ObjectUtil.isNotNull(aesId)) {
            Object aesObj = SpringUtil.getBean(IRedisService.class).hGet(SatRedisGlobalConstant.HASH_SMC_INSTRUCTION_AES_KEY, aesId);
            if (ObjectUtil.isNotNull(aesObj)) {
                try {
                    /*加密*/
                    encryptedData = AESUtil.aesCbcNoPaddingEncrypt(aesObj.toString(), encryptedData);
                } catch (Exception e) {
                    log.error(addressCode + "==>>  AES 加密失败");
                }
            }
        }
        return encryptedData;
    }

    private int getDataBlockLength(int byteLength) {
        List<Integer> lengthList = new ArrayList<>();
        lengthList.add(16);
        lengthList.add(64);
        lengthList.add(128);
        lengthList.add(256);
        lengthList.removeIf(item -> item < byteLength);
        return lengthList.get(0);
    }

    /**
     * 计算方式字
     *
     * @param content 注入数据
     */
    private String calcMethodCode(String content) {
        int length = content.length();
        int byteLen = length >> 1;
        if (byteLen % 16 != 0) {
           throw new InvalidParamException("计算方式字的指令长度不为16的倍数");
        }

        String methodCode = this.methodCodeMap.get(String.valueOf(byteLen));
        if (StrUtil.isEmpty(methodCode)) {
           throw new InvalidParamException("计算方式字的指令长度不合规");
        } else {
            return methodCode;
        }
    }

    @Override
    public String generateInstructionBlock(String channel, String data) {
        /* 主导头(版本号+通过标志+内务命令标志+空闲位+航天器识别字+虚拟信道识别字+帧长+帧序列号) */
        String headerBin = StrUtil.concat(true,
                "00", "0", "0", "00",
                HexUtil.hex2Bin(this.satCode).substring(2),
                HexUtil.hex2Bin(channel).substring(2),
                getFrameLengthBin(data),
                "00000000"
        );
        String header = HexUtil.binToHex(headerBin);
        String errorControlCode = CalculateUtil.getXorSumForHex(header + data); // 计算差错控制域
        return header + data + errorControlCode;
    }


}
