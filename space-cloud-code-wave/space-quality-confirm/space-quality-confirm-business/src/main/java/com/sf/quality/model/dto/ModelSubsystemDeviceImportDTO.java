package com.sf.quality.model.dto;

import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;

/**
 * 型号分系统设备导入DTO
 * 用于Excel导入
 * 
 * @author Wh
 * @since 2025-12-25
 */
@Data
public class ModelSubsystemDeviceImportDTO {
    
    /**
     * 型号名称
     */
    @TableField("型号")
    private String modelName;
    
    /**
     * 序号（中文数字表示分系统，如：一、二、三；数字格式表示设备，如：1.1、1.2、2.1）
     */
    @TableField("序号")
    private String sequenceNumber;

    /**
     * 分系统/设备名称
     */
    @TableField("分系统/设备")
    private String name;

    /**
     * 产品代号（分系统代号或设备代号）
     */
    @TableField("产品代号")
    private String productCode;

    /**
     * 数量（台/套）
     */
    @TableField("数量（台/套）")
    private String quantity;

    /**
     * 设备状态
     */
    @TableField("设备状态")
    private String status;
}

