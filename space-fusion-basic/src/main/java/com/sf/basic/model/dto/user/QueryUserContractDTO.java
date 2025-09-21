package com.sf.basic.model.dto.user;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 合同档案DTO
 * 
 * @author Wh
 */
@Data
public class QueryUserContractDTO extends Page<Object> {
    /**
     * 员工名称
     */
    private String nickname;

    /**
     * 合同开始时间
     */
    private LocalDate startDate;

    /**
     * 合同结束时间
     */
    private LocalDate endDate;


    /**
     * 合同签订日期开始
     */
    private LocalDate signDateStart;

    /**
     * 合同签订日期结束
     */
    private LocalDate signDateEnd;

    /**
     * 合同终止日期开始
     */
    private LocalDate terminationDateStart;

    /**
     * 合同终止日期结束
     */
    private LocalDate terminationDateEnd;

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

    /**
     * 是否查出即将过期的合同
     */
    private Boolean whetherQueryWillExpire;
} 