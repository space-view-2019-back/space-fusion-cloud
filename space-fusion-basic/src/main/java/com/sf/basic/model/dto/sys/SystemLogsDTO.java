package com.sf.basic.model.dto.sys;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SystemLogsDTO {

    /**
     * 日志内容
     */
    @NotBlank
    private String logData;


}
