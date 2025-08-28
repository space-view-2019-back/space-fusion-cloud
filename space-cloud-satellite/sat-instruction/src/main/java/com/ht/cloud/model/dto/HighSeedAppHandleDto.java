package com.ht.cloud.model.dto;

import com.ht.cloud.model.enums.HighSpeedHandle;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class HighSeedAppHandleDto {

    /**
     * 数据ID
     */
    @NotNull
    private Long dataId;
    /**
     * 描述
     */
    @NotBlank
    private String description;

    /**
     * 处理状态：
     * UPLOAD_ERROR(4, "上注失败"),
     * UPLOAD_SUCCESS(5, "上注成功"),
     * CANCEL(6, "取消");
     */
    @NotNull
    private HighSpeedHandle status;

}
