package com.sf.basic.model.dto.user;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 用户扩展信息
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserInfoEduDTO {

    /**
     * 主键id
     */
    private Long id;

    /**
     * 毕业学校
     */
    private String school;

    /**
     * 最高学位
     */
    private String degree;

    /**
     * 最高学历
     */
    private String education;

    /**
     * 毕业时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate gradDate;

    /**
     * 专业
     */
    private String major;

    /**
     * 用户id
     */
    @NotNull(message = "用户id不能为空")
    private Long userId;
}
