package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.enums.DataBlockValueType;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-06
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BDataBlockTypeDetail implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 参数描述
     */
    private String description;

    /**
     * 参数类型 1-固定值 2-可选值 3-用户输入值  4-数据块  5 角度转换
     */
    private DataBlockValueType valueType;

    /**
     * 参数值类型，1-Double 2-Float 3-Integer 4-Long1
     */
    private Integer valueDataType;

    /**
     * valueType 1：内容固定值
     * valueType 2：内容可选项
     */
    private String valueOption;

    /**
     * valueType=2：可选值默认值
     * valueType=3：用户输入值默认值
     */
    private String valueDefault;

    /**
     * 参数值校验正则
     */
    private String valueRegex;

    /**
     * 参数值单位
     */
    private String valueUnit;

    /**
     * 参数字节偏移量
     */
    private Integer byteOffset;

    /**
     * 参数字节长度
     */
    private Integer byteLength;

    /**
     * 数据块类型表id，对应b_data_block_type表id
     */
    private Long dataBlockTypeId;

    /**
     * 对外开放API
     */
    private boolean openApi;


    public BDataBlockTypeDetail(Long id, String description, DataBlockValueType valueType, Integer valueDataType, String valueOption, String valueDefault, String valueRegex, String valueUnit, Integer byteOffset, Integer byteLength, Long dataBlockTypeId, boolean openApi) {
        this.id = id;
        this.description = description;
        this.valueType = valueType;
        this.valueDataType = valueDataType;
        this.valueOption = valueOption;
        this.valueDefault = valueDefault;
        this.valueRegex = valueRegex;
        this.valueUnit = valueUnit;
        this.byteOffset = byteOffset;
        this.byteLength = byteLength;
        this.dataBlockTypeId = dataBlockTypeId;
        this.openApi = openApi;
    }
}
