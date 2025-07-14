package com.wfms.dto.work;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class RemoveWorkRecordDTO {

    @ApiModelProperty(value = "类型ID(传流程ID)")
    @NotNull(message = "类型ID")
    private Long typeId;

    @ApiModelProperty(value = "填报时间(YYYY-MM-DD)")
    @NotNull(message = "填报时间")
    private LocalDate workDate;

}
