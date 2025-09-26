package com.sf.suite.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 信号添加基本信息
 */
@Getter
@AllArgsConstructor
public enum FileHandleStatusEnum {

    /**
     * 0: 文件内容分析中
     */
    ANALYZING(0, "文件内容分析中"),

    /**
     * 1: 文件超大，文件回传
     */
    FILE_TOO_LARGE(1, "文件超大，【文件回传】======="),

    /**
     * 2: 文件初步监测异常，文件回传
     */
    PRELIMINARY_CHECK_FAILED(2, "文件初步监测异常，【待文件回传】======="),

    /**
     * 3: 文件回传完成，结果待确认
     */
    UPLOAD_COMPLETED_PENDING_CONFIRMATION(3, "文件回传完成，【结果待确认】@@@@@"),

    /**
     * 4: 文件内容正常
     */
    CONTENT_NORMAL(4, "文件内容【正常】"),

    /**
     * 5: 文件内容异常
     */
    CONTENT_ABNORMAL(5, "文件内容【异常】！！！！！");


    /**
     *  模板子类型
     */
    @JsonValue
    @EnumValue
    private final Integer status;

    /**
     * 描述
     */
    private final String desc;
    /**
     * 根据数据库中的值查找对应的枚举实例。
     *
     * @param status 数据库存储的值
     * @return 对应的 PlanType 枚举实例，如果找不到则返回 null
     */
    @JsonCreator
    public static FileHandleStatusEnum fromValue(Integer status) {
        for (FileHandleStatusEnum type : values()) {
            if (type.status.equals(status)) {
                return type;
            }
        }
        return null;
    }

}
