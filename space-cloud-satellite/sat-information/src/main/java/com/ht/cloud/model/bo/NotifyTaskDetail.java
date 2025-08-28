package com.ht.cloud.model.bo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.enums.TaskAddTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class NotifyTaskDetail implements Serializable {

    private static final long serialVersionUID = 1L;


    @NotNull(message = "id必填")
    private Long id;

    /**
     * 类型
     */
    @NotNull(message = "任務类型必填")
    private TaskAddTypeEnum type;

    /**
     * 卫星代号
     */
    @NotBlank(message = "卫星代号必填")
    private String satelliteCode;

    /**
     * 圈号
     */
    @NotNull(message = "圈号必填")
    private Integer periodNum;

    /**
     * 预计开始时间
     */
    @NotNull(message = "开始时间必填")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;

    /**
     * 预计结束时间
     */
    @NotNull(message = "结束时间必填")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;

    /**
     * 地面站标识
     */
    @NotBlank(message = "地面站标识必填")
    private String stationCode;


    /**
     * 地面站名称
     */
    private String stationName;


    /**
     * 最高仰角
     */
    @NotNull(message = "最高仰角必填")
    private Float maxElevation;

    /**
     * 最低仰角
     */
    @NotNull(message = "最低仰角必填")
    private Float minElevation;

}
