package com.ht.cloud.model.dto.template;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.entity.BDataBlockTypeDetail;
import com.ht.cloud.model.entity.BInstructionBlockCategoryDetail;
import com.ht.cloud.model.enums.DataBlockValueType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;


@Data
@EqualsAndHashCode(callSuper = false)
public class SaveDataBlockTypeDetailDTO implements Serializable {


    /**
     * 参数描述
     */
    private String description;

    /**
     * 参数类型 1-固定值 2-可选值 3-用户输入值  4-数据块  5 角度转换
     */
    @NotNull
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
    @NotNull
    private Integer byteLength;

    /**
     * 对外开放API
     */
    private boolean openApi;

    public BDataBlockTypeDetail transEty(Long dataBlockTypeId) {
        Long id = IdUtil.getSnowflakeNextId();
        return new BDataBlockTypeDetail(id, description, valueType, valueDataType, valueOption, valueDefault, valueRegex, valueUnit, byteOffset, byteLength, dataBlockTypeId, openApi);
    }

}
