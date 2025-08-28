package com.sf.basic.model.dto.user;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 批量更改职位DTO
 * 
 * @author Wh
 */
@Data
public class UserChangePositionDTO {

    @NotEmpty(message = "用户ID列表不能为空")
    private List<Long> userIdList;

    @NotBlank(message = "职位不能为空")
    private String position;
} 