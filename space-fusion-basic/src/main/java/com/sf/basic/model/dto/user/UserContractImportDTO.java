package com.sf.basic.model.dto.user;

import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;

@Data
public class UserContractImportDTO {
    
    @TableField("姓名")
    private String nickname;

    @TableField("合同公司")
    private String companyName;

    @TableField("合同类型")
    private String contractTypeDesc;

    @TableField("合同开始日期")
    private String startDate;

    @TableField("合同结束日期")
    private String endDate;

    @TableField("合同签订日期")
    private String signDate;

    @TableField("合同终止日期")
    private String terminationDate;

    @TableField("合同编号")
    private String contractNo;
} 