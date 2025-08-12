package com.wfms.dto.work;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.wfms.entity.SWorkTimeRecord;
import com.wfms.enums.WorkRecordType;
import com.sf.core.exception.InvalidParamException;
import com.wfms.util.TimeNumberConverUtil;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class WorkRecordDTO {

    @ApiModelProperty(value = "ID（传值为修改）", hidden = true)
    private Long id;

    /**
     * 记录类型（1-节点耗时，2-其他任务耗时）
     */
    @ApiModelProperty(value = "记录类型（1.流程节点 2 流程自定义 0 工作类型）", example = "1")
    @NotNull(message = "记录类型")
    private WorkRecordType recordType;

    /**
     * 类型ID
     */
    @ApiModelProperty(value = "类型ID")
    @NotNull(message = "类型ID")
    private Long typeId;


    @ApiModelProperty(value = "型号ID")
    @NotNull(message = "型号ID")
    private Long styleId;

    /**
     * 工作时长
     */
    @ApiModelProperty(value = "工作时长(小数)")
    @NotNull(message = "工作时长")
    @DecimalMin(value = "0.0", inclusive = true, message = "时长不能小于0")
    @Digits(integer = 10, fraction = 1, message = "小数位最多1位") // 整数部分最多10位，小数部分最多1位
    private BigDecimal workTime;


    /**
     * 填报时间
     */
    @ApiModelProperty(value = "填报时间(YYYY-MM-DD)")
    @NotNull(message = "填报时间")
    private LocalDate workDate;

    @ApiModelProperty(value = "签名（填写记录时提交，避免参数篡改）")
    @NotBlank(message = "签名")
    private String signKey;

    public SWorkTimeRecord transEty() {
        // 工作时长小时（含小数）转换成分钟存储
        Integer workTimeMinutes = TimeNumberConverUtil.hoursConvertToMinutes(workTime).intValue();
        SWorkTimeRecord timeRecord = new SWorkTimeRecord(id, recordType, typeId, workTimeMinutes, workDate);
        timeRecord.setStyleId(styleId);
        return timeRecord;
    }

    public void validSignKey(Long userId) {
        if (!signKey.equals(DigestUtil.md5Hex(String.format("%s_%s_%s", typeId, StrUtil.EMPTY_JSON, userId)))) {
            throw new InvalidParamException("签名错误，禁止添加工时");
        }
    }

}
