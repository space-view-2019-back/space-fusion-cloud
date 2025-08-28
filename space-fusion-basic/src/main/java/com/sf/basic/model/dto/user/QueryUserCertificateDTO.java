package com.sf.basic.model.dto.user;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.basic.model.enums.UserCertificateTypeEnum;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 证书档案DTO
 * 
 * @author Wh
 */
@Data
public class QueryUserCertificateDTO extends Page<Object> {
    /**
     * 用户名称
     */
    private String nickname;

    /**
     * 证书名称
     */
    private String certificateName;

    /**
     * 证书编号
     */
    private String certificateNo;

    /**
     * 发证机构
     */
    private String issueOrg;

    /**
     * 发证日期开始
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate issueDateStart;

    /**
     * 发证日期结束
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate issueDateEnd;

    /**
     * 到期日期开始
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate expireDateStart;

    /**
     * 到期日期结束
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate expireDateEnd;

    /**
     * 证照类型
     */
    private UserCertificateTypeEnum type;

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