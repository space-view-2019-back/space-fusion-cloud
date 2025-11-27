package com.sf.schedule.model.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class SimpleGetFormInfoListDTO {
    /**
     * 表单id List
     */
    @NotEmpty(message = "表单id List不能为空")
    private List<Long> idList;

    /**
     * 是否需要所有数据
     */
    private Boolean needAllData = false;
}
