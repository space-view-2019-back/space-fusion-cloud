package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2023-04-10
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false)
public class BDataTransmissionQualityLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 日志类型，1-连续帧日志 2-缺失帧日志 3-错误日志
     */
    private TypeEnum type;

    /**
     * 重传标志，true-重传日志 false-实时日志
     */
    private Boolean retransmitFlag;

    /**
     * 虚拟信道代号
     */
    private String channelCode;

    /**
     * 分组描述
     */
    private String description;

    /**
     * 帧开始地址
     */
    private String startAddress;

    /**
     * 帧开始计数
     */
    private Long startCount;

    /**
     * 帧结束地址
     */
    private String endAddress;

    /**
     * 帧结束计数
     */
    private Long endCount;

    /**
     * 计数差值
     */
    private Long differentValue;

    /**
     * 日志插入时间
     */
    private LocalDateTime insertTime;

    /**
     * 日志计数（各group独立计数）
     */
    private Long sort;

    /**
     * 数传任务id，对应b_data_transmission_task表
     */
    private Long dataTransmissionTaskId;


    @AllArgsConstructor
    public enum TypeEnum {
        CONTINUOUS(1, "计数连续"),
        DISCONTINUOUS(2, "计数不连续"),
        ERROR(3, "计数异常");

        @Setter
        @EnumValue
        private Integer type;

        @Getter
        @Setter
        private String desc;

        @JsonCreator
        public static TypeEnum getEnumByType(Integer type) {
            TypeEnum[] enums = TypeEnum.values();
            for (TypeEnum temp : enums) {
                if (temp.type.equals(type)) {
                    return temp;
                }
            }
            return null;
        }

        @JsonValue
        public Integer getType() {
            return type;
        }
    }


}
