package com.sf.basic.model.dto.user;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 荣誉奖励档案DTO
 * 
 * @author Wh
 */
@Data
public class QueryUserAwardDTO extends Page<Object> {
    /**
     * 用户名称
     */
    private String nickname;

    /**
     * 奖励名称
     */
    private String awardName;

    /**
     * 奖励类别
     */
    private String awardType;

    /**
     * 获奖日期开始
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate awardDateStart;

    /**
     * 获奖日期结束
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate awardDateEnd;

    /**
     * 颁发机构
     */
    private String issueOrg;

    /**
     * 部门id List
     */
    private List<Long> deptIdList;

    /**
     * 用户id List（前端不传）
     */
    private List<Long> userIdList;

    /**
     * 用户id
     */
    private Long userId;
} 