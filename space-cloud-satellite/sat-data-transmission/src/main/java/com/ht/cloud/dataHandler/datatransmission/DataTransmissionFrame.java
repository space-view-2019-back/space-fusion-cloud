package com.ht.cloud.dataHandler.datatransmission;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.exception.FrameException;
import com.ht.cloud.model.bo.datatransmission.DataTransmissionFrameField;
import com.ht.cloud.model.bo.datatransmission.DataTransmissionParseConfig;
import com.ht.cloud.model.bo.datatransmission.ErrorControlValidator;
import com.ht.cloud.model.enums.DataTransmissionFieldTypeEnum;
import com.ht.cloud.utils.ByteUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2021-04-12
 **/

@Slf4j
@Data
public class DataTransmissionFrame {

    /**
     * 虚拟信道类型
     */
    private String channel;

    /**
     * 帧计数
     */
    private Long channelCount;

    /**
     * 回放标志 0：回放 1：直传
     */
    private Integer retransmitFlag;

    /**
     * 回放地址 当传输实时遥测数据和空帧时，此处填充“0xAAAAAAAA”
     * 当传输其它数传帧时，则填充对应数传帧的回放地址，长度不足时，高位填充0；
     */
    private String address;

    /**
     * 帧内容(整一帧的内容)
     */
    private byte[] data;

    /**
     * 虚拟信道内容
     */
    private byte[] channelData;

    /**
     * 卫星id
     */
    private Long satelliteId;

    /**
     * 数传帧是否正确
     */
    private Boolean valid;

    /**
     * 数传帧解析配置
     */
    DataTransmissionParseConfig parseConfig;

    /**
     * 差错控制域校验器
     */
    private ErrorControlValidator errorControlValidator;

    /**
     * For testing only
     */
    public DataTransmissionFrame(String address, Long channelCount) {
        this.address = address;
        this.channelCount = channelCount;
        this.valid = true;
    }

    /**
     * For testing only
     */
    public DataTransmissionFrame(Long satelliteId, String channel, String address, Long channelCount) {
        this.satelliteId = satelliteId;
        this.channel = channel;
        this.address = address;
        this.channelCount = channelCount;
        this.valid = true;
    }

    /**
     * 构造器
     *
     * @param satelliteId 卫星id
     * @param data        数传帧数据
     * @param parseConfig 数传帧格式配置
     */
    public DataTransmissionFrame(Long satelliteId,
                                 byte[] data,
                                 DataTransmissionParseConfig parseConfig) {
        this.satelliteId = satelliteId;
        this.data = data;
        this.parseConfig = parseConfig;
        this.errorControlValidator = parseConfig.getErrorControlValidator();
        /* 获取虚拟信道标识符 */
        this.channel = parseConfig.getChannel(data);
        /* 获取虚拟信道帧计数 */
        this.channelCount = parseConfig.getChannelCount(data);
        /* 获取回放地址 */
        this.address = parseConfig.getAddress(data);
        /* 获取虚拟信道数据 */
        this.channelData = parseConfig.getChannelData(data);
        /* 获取回放标志 */
        this.retransmitFlag = parseConfig.getRetransmitFlag(data);
        /* 校验当前帧正确性 */
        this.valid = validateFrame(this.channel, data);
    }

    /**
     * 数传帧校验
     *
     * @param channelCode 虚拟信道标识符
     * @param buf         数传帧数据
     */
    private boolean validateFrame(String channelCode, byte[] buf) {
        /* 判断这个虚拟信道是否存在,不存在直接丢弃*/
        if (ObjectUtil.isNull(parseConfig.getChannelMap().get(channelCode))) {
            throw new FrameException(String.format("出现未知虚拟信道 [%s],数据内容[%s],直接丢弃", channelCode, ByteUtil.toHex(buf)));
        }
        /* 白名单的数传虚拟信道直接放行 */
        if (parseConfig.getValidateWhiteList().contains(channelCode)) {
            return true;
        }

        /* 校验固定位 */
        Boolean valid = this.checkFixedValue(parseConfig.getTypeFieldsMap().get(DataTransmissionFieldTypeEnum.FIXED_VALUE), buf);
        if (!valid) {
            return false;
        }

        /* 校验CRC，CRC白名单直接放行 */
        if (parseConfig.getCrcWhiteList().contains(channelCode)) {
            return true;
        }
        return errorControlValidator.validate(buf);
    }


    /**
     * 校验遥测帧中固定值
     */
    public Boolean checkFixedValue(List<DataTransmissionFrameField> fields, byte[] bytes) {
        for (DataTransmissionFrameField field : fields) {
            String beCheckedValue = ByteUtil.getBits(bytes, field.getBitOffset(), field.getBitLength());
            if (!field.getDetail().equals(beCheckedValue)) {
                return false;
            }
        }
        return true;
    }
}
