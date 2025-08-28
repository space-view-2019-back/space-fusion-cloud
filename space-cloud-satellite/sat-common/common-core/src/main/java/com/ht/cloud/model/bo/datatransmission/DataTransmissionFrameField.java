package com.ht.cloud.model.bo.datatransmission;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.enums.DataTransmissionFieldTypeEnum;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * @program: sat-manager-cloud-data-transmission
 * @description: 数传帧字段内容
 * @author: JiachengLai
 * @create: 2022-11-13
 **/

@Data
@NoArgsConstructor
public class DataTransmissionFrameField {

    /**
     * 字段名称
     */
    private String name;

    /**
     * 位偏移量
     */
    private Integer bitOffset;

    /**
     * 位长度
     */
    private Integer bitLength;

    /**
     * 字段类型
     */
    private DataTransmissionFieldTypeEnum type;

    /**
     * 字段详情
     */
    private String detail;

    /**
     * 字段详情Map
     */
    private Map<String, String> detailMap;

    public void setDetail(String detail) {
        this.detail = detail;
        if (ObjectUtil.isNotNull(type)) {
            switch (type) {
                case CHANNEL:
                case ERROR_CONTROL_CODE:
                    this.detailMap = JacksonUtil.jsonToMap(this.detail, String.class, String.class);
                    break;
            }
        }
    }

    public DataTransmissionFrameField(String name, Integer bitLength, DataTransmissionFieldTypeEnum type, String detail) {
        this.name = name;
        this.bitLength = bitLength;
        this.type = type;
        setDetail(detail);
    }
}
