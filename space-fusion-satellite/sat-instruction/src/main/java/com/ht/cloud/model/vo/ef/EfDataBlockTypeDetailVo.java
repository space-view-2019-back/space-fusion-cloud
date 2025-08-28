package com.ht.cloud.model.vo.ef;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.entity.BDataBlockTypeDetail;
import com.ht.cloud.model.enums.DataBlockValueType;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class EfDataBlockTypeDetailVo {

    /**
     * Id
     */
    private Long id;

    /**
     * 参数描述
     */
    private String description;

    /**
     * 参数类型 1-固定值 2-可选值 3-用户输入值
     */
    private DataBlockValueType valueType;

    /**
     * valueType 1：内容固定值
     * valueType 2：内容可选项
     */
    private String valueOption;

    /**
     * 参数字节长度
     */
    private Integer byteLength;

    private String insContent;

    @JsonIgnore
    private String valueRegex;


    public EfDataBlockTypeDetailVo(Long id, String description, DataBlockValueType valueType, String valueOption, Integer byteLength, String valueRegex) {
        this.id = id;
        this.description = description;
        this.valueType = valueType;
        this.valueOption = valueOption;
        this.byteLength = byteLength;
        this.valueRegex = valueRegex;
    }

    public static EfDataBlockTypeDetailVo makeVo(BDataBlockTypeDetail item) {
        return new EfDataBlockTypeDetailVo(item.getId(), item.getDescription(), item.getValueType(), item.getValueOption(), item.getByteLength(), item.getValueRegex());
    }

}