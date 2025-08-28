package com.sf.basic.model.dto.user;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.basic.model.enums.UserCertificateSideTypeEnum;
import com.sf.basic.model.enums.UserCertificateTypeEnum;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 员工证书档案DTO
 * 
 * @author Wh
 */
@Data
public class UserCertificateDTO {
    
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
     * 证书名称
     */
    @NotBlank(message = "证书名称不能为空")
    private String certificateName;
    
    /**
     * 证书编号
     */
    private String certificateNo;
    
    /**
     * 发证机构
     */
    @NotBlank(message = "发证机构不能为空")
    private String issueOrg;
    
    /**
     * 发证日期
     */
    @NotNull(message = "发证日期不能为空")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate issueDate;
    
    /**
     * 到期日期
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate expireDate;
    
    /**
     * 证书描述
     */
    private String description;
    
    /**
     * 证照类型
     */
    @NotNull(message = "证照类型不能为空")
    private UserCertificateTypeEnum type;

    /**
     * 附件列表
     */
    private List<String> attachmentList;

    /**
     * 附件(前端不传)
     */
    private String attachments;

    /**
     * 内外部类型
     */
    private UserCertificateSideTypeEnum sideType;

    /**
     * 是否需要复审
     */
    private Boolean whetherNeedReview;

    public void makeData(){
        this.attachments = null;
        if(CollectionUtil.isNotEmpty(attachmentList)){
            // 转换成json
            this.attachments = JacksonUtil.toJsonString(attachmentList);
        } else {
            this.attachments = JacksonUtil.toJsonString(new ArrayList<>());
        }
    }
} 