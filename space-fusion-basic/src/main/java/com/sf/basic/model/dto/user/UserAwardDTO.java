package com.sf.basic.model.dto.user;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

/**
 * 荣誉奖励档案DTO
 * 
 * @author Wh
 */
@Data
public class UserAwardDTO {
    
    /**
     * 主键id
     */
    private Long id;

    /**
     * 用户ID（逻辑外键）
     */
    @NotNull(message = "用户ID不能为空")
    private Long userId;
    
    /**
     * 奖励名称
     */
    @NotBlank(message = "奖励名称不能为空")
    private String awardName;
    
    /**
     * 奖励类别
     */
    private String awardType;
    
    /**
     * 获奖日期
     */
    @NotNull(message = "获奖日期不能为空")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate awardDate;
    
    /**
     * 颁发机构
     */
    @NotBlank(message = "颁发机构不能为空")
    private String issueOrg;
    
    /**
     * 奖励描述
     */
    private String description;

    /**
     * 附件
     */
    private String attachments;
} 