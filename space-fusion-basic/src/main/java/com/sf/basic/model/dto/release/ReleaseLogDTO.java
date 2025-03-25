package com.sf.basic.model.dto.release;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;


@Data
public class ReleaseLogDTO {

    /**
     * 主键-雪花算法
     */
    private Long id;

    /**
     * 标题
     */
    @NotBlank(message = "标题不能为空")
    private String title;

    /**
     * 内容
     */
    @NotBlank(message = "内容不能为空")
    private String content;

    /**
     * 发布时间
     */
    @NotNull(message = "发布时间不能为空")
    private LocalDate releaseTime;

}
