package com.ht.cloud.model.bo.datatransmission;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.enums.DataTransmissionFieldTypeEnum;
import com.ht.cloud.utils.ByteUtil;
import com.sf.core.utils.HexUtil;
import com.sf.core.utils.StrUtil;
import lombok.Data;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud-data-transmission
 * @description: 数传文件解析配置
 * @author: JiachengLai
 * @create: 2022-11-13
 **/

@Data
public class DataTransmissionParseConfig {

    /**
     * 数传帧字段
     */
    private List<DataTransmissionFrameField> fields;

    /**
     * 各类型数传帧字段Map
     */
    private Map<DataTransmissionFieldTypeEnum, List<DataTransmissionFrameField>> typeFieldsMap;

    /**
     * 数传帧长度
     */
    private Integer frameLen;


    /**
     * 虚拟信道共享地址
     */
    private boolean shareAddress;

    /**
     * 数传地址帧数量
     */
    private Integer addressFrameNum;

    /**
     * 数传地址帧数量
     */
    private Long channelCountCarryVal;

    /**
     * 数传帧校验白名单（一般包含：空帧）
     */
    private Set<String> validateWhiteList;

    /**
     * CRC校验白名单（一般包含：实时遥测、成像载荷数据）
     */
    private Set<String> crcWhiteList;

    /**
     * 数传额外处理函数名（提取CAN遥测帧等）
     */
    private Set<String> additionalHandle;

    /**
     * 虚拟信道地址重传策略
     */
    private List<ChannelRetransmitStrategy> retransmitStrategies;

    /**
     * key-channelCode value-channelName
     */
    private Map<String, String> channelMap;

    /**
     * 数传差错控制域校验器
     */
    private ErrorControlValidator errorControlValidator;

    /**
     * 初始化差错控制域校验器
     */
    public void initErrorControlValidator(DataTransmissionFrameField errorControlField) {
        Integer bitOffset = errorControlField.getBitOffset();
        Integer bitLength = errorControlField.getBitLength();

        Map<String, String> detailMap = errorControlField.getDetailMap();
        // 进行校验的位置
        int calcBitOffset = Integer.parseInt(detailMap.get("bitOffset"));
        // 进行校验的长度
        int calcBitLength = Integer.parseInt(detailMap.get("bitLength"));
        // 进行校验的方式
        String calcMethod = detailMap.get("method");
        this.errorControlValidator = new ErrorControlValidator(
                calcBitOffset, calcBitLength,
                bitOffset, bitLength,
                calcMethod);
    }

    /**
     * 不能删除
     */
    public void setFields(List<DataTransmissionFrameField> fields) {
        this.fields = fields;
        int bitOffset = 0;
        for (DataTransmissionFrameField field : this.fields) {
            Integer bitLength = field.getBitLength();
            field.setBitOffset(bitOffset);
            bitOffset += bitLength;

            DataTransmissionFieldTypeEnum fieldType = field.getType();
            if (ObjectUtil.isNotNull(fieldType)) {
                switch (fieldType) {
                    case CHANNEL:
                        this.channelMap = field.getDetailMap();
                        break;
                    case ERROR_CONTROL_CODE:
                        this.initErrorControlValidator(field);
                        break;
                }
            }
        }
        this.typeFieldsMap = this.fields.stream()
                .filter(e -> ObjectUtil.isNotNull(e.getType()))
                .collect(Collectors.groupingBy(DataTransmissionFrameField::getType));
    }

    /**
     * 获取虚拟信道
     *
     * @parma frame 数传帧数据
     */
    public String getChannel(byte[] frame) {
        DataTransmissionFrameField channelField = typeFieldsMap.get(DataTransmissionFieldTypeEnum.CHANNEL).get(0);
        return getContentAsBin(frame, channelField);
    }

    /**
     * 获取虚拟信道帧计数
     *
     * @parma frame 数传帧数据
     */
    public Long getChannelCount(byte[] frame) {
        DataTransmissionFrameField channelField = typeFieldsMap.get(DataTransmissionFieldTypeEnum.CHANNEL_COUNT).get(0);
        return getContentAsLong(frame, channelField);
    }

    /**
     * 获取虚拟信道帧地址
     *
     * @parma frame 数传帧数据
     */
    public String getAddress(byte[] frame) {
        // XMU 没有回放地址
        List<DataTransmissionFrameField> frameFields = typeFieldsMap.get(DataTransmissionFieldTypeEnum.RETRANSMIT_ADDRESS);
        if (CollectionUtil.isNotEmpty(frameFields)) {
            DataTransmissionFrameField channelField = frameFields.get(0);
            return getContentAsHex(frame, channelField);
        }
        return StrUtil.EMPTY;
    }

    /**
     * 获取虚拟信道
     *
     * @parma frame 数传帧数据
     */
    public byte[] getChannelData(byte[] frame) {
        DataTransmissionFrameField channelField = typeFieldsMap.get(DataTransmissionFieldTypeEnum.CHANNEL_DATA).get(0);
        return getContentAsBytes(frame, channelField);
    }

    /**
     * 获取回放标识
     *
     * @parma frame 数传帧数据
     */
    public Integer getRetransmitFlag(byte[] frame) {
        DataTransmissionFrameField channelField = typeFieldsMap.get(DataTransmissionFieldTypeEnum.RETRANSMIT_FLAG).get(0);
        return getContentAsInt(frame, channelField);
    }

    /**
     * 根据数传帧内容配置获取内容
     *
     * @param frame 数传帧数据
     * @param field 数传帧内容配置
     * @return byte[]数据
     */
    public byte[] getContentAsBytes(byte[] frame, DataTransmissionFrameField field) {
        if (ObjectUtil.isNull(field)) {
            return null;
        }

        Integer bitOffset = field.getBitOffset();
        return ByteUtil.sub(frame, bitOffset >> 3, (bitOffset + field.getBitLength()) >> 3);
    }

    /**
     * 根据数传帧内容配置获取内容
     *
     * @param frame 数传帧数据
     * @param field 数传帧内容配置
     * @return 二进制数据
     */
    public String getContentAsBin(byte[] frame, DataTransmissionFrameField field) {
        if (ObjectUtil.isNull(field)) {
            return null;
        }

        return ByteUtil.getBits(frame, field.getBitOffset(), field.getBitLength());
    }

    /**
     * 根据数传帧内容配置获取内容
     *
     * @param frame 数传帧数据
     * @param field 数传帧内容配置
     * @return 长整型数据
     */
    public Long getContentAsLong(byte[] frame, DataTransmissionFrameField field) {
        String bin = getContentAsBin(frame, field);
        if (ObjectUtil.isNull(bin)) {
            return null;
        }
        return Long.parseLong(bin, 2);
    }

    /**
     * 根据数传帧内容配置获取内容
     *
     * @param frame 数传帧数据
     * @param field 数传帧内容配置
     * @return 整型数据
     */
    public Integer getContentAsInt(byte[] frame, DataTransmissionFrameField field) {
        String bin = getContentAsBin(frame, field);
        if (ObjectUtil.isNull(bin)) {
            return null;
        }
        return Integer.parseInt(bin, 2);
    }

    /**
     * 根据数传帧内容配置获取内容
     *
     * @param frame 数传帧数据
     * @param field 数传帧内容配置
     * @return 十六进制数据
     */
    public String getContentAsHex(byte[] frame, DataTransmissionFrameField field) {
        String bin = getContentAsBin(frame, field);
        if (ObjectUtil.isNull(bin)) {
            return null;
        }
        return HexUtil.binToHex(bin);
    }

    /**
     * 根据虚拟信道号获取虚拟信道
     */
    public String getChannelName(String channel) {
        return this.channelMap.get(channel);
    }

}
