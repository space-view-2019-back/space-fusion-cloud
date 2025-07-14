package com.wfms.dto.work;

import com.wfms.entity.SWorkTimeRecord;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class WorkModelRecordDTO {

    @ApiModelProperty(value = "类型ID(传流程ID)")
    @NotNull(message = "类型ID")
    private Long typeId;

    @ApiModelProperty(value = "型号ID")
    @NotNull(message = "型号ID")
    private Long styleId;

    @ApiModelProperty(value = "描述(2-20)")
    @Size(min = 2, max = 20)
    private String description;

    @ApiModelProperty(value = "填报时间(YYYY-MM-DD)")
    @NotNull(message = "填报时间")
    private LocalDate workDate;

    public SWorkTimeRecord transEty() {
        return new SWorkTimeRecord(typeId, styleId, workDate, description);
    }

}
