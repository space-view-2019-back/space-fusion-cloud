package com.sf.basic.model.dto.user;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.basic.model.enums.UserExtContractTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

/**
 * 合同管理档案DTO
 * 
 * @author Wh
 */
@Data
public class UserContractDTO {
    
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
     * 合同公司
     */
    @NotBlank(message = "合同公司不能为空")
    private String companyName;
    
    /**
     * 合同类型
     */
    @NotNull(message = "合同类型不能为空")
    private UserExtContractTypeEnum contractType;
    
    /**
     * 合同开始日期
     */
    @NotNull(message = "合同开始日期不能为空")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate startDate;
    
    /**
     * 合同结束日期
     */
    private LocalDate endDate;
    
    /**
     * 合同签订日期
     */
    @NotNull(message = "合同签订日期不能为空")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate signDate;
    
    /**
     * 合同终止日期
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate terminationDate;


    /**
     * 合同编号
     */
    private String contractNo;

    /**
     * 是否无固定期限劳动合同
     */
    private Boolean whetherOpenEnded;
} 