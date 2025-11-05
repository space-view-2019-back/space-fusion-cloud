package com.sf.quality.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 条件类型枚举
 * 用于钉钉流程条件节点的类型定义
 * 
 * @author CodeWave
 * @since 2025-01-01
 */
@Getter
@AllArgsConstructor
public enum SatelliteDeviceStatusEnum {

    /**
     * A类设备
     */
    A("A", "A类设备"),

    /**
     * B类设备
     */
    B("B", "B类设备"),

    /**
     * C类设备
     */
    C("C", "C类设备"),

    /**
     * D类设备
     */
    D("D", "D类设备"),

    /**
     * E类设备-A类设备组合
     */
    E_A("E-A", "E类设备-A类设备"),

    /**
     * E类设备-B类设备组合
     */
    E_B("E-B", "E类设备-B类设备"),

    /**
     * E类设备-C类设备组合
     */
    E_C("E-C", "E类设备-C类设备"),

    /**
     * E类设备-D类设备组合
     */
    E_D("E-D", "E类设备-D类设备");
    
    @JsonValue
    private final String code;
    private final String description;
    
    /**
     * 根据代码获取枚举
     * 
     * @param code 代码
     * @return 对应的枚举值
     * @throws IllegalArgumentException 如果代码不存在
     */
    @JsonCreator
    public static SatelliteDeviceStatusEnum fromCode(String code) {
        if (code == null) {
            throw new IllegalArgumentException("条件类型代码不能为空");
        }
        
        for (SatelliteDeviceStatusEnum type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        
        throw new IllegalArgumentException("不支持的条件类型: " + code);
    }
    
    /**
     * 检查代码是否有效
     * 
     * @param code 代码
     * @return 是否有效
     */
    public static boolean isValidCode(String code) {
        if (code == null) {
            return false;
        }
        
        for (SatelliteDeviceStatusEnum type : values()) {
            if (type.code.equals(code)) {
                return true;
            }
        }
        
        return false;
    }
}
