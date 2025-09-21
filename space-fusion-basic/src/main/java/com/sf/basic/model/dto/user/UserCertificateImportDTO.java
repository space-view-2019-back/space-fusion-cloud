package com.sf.basic.model.dto.user;

import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;

@Data
public class UserCertificateImportDTO {
    
    @TableField("姓名")
    private String nickname;

    @TableField("证书名称")
    private String certificateName;

    @TableField("证书编号")
    private String certificateNo;

    @TableField("发证机构")
    private String issueOrg;

    @TableField("发证日期")
    private String issueDate;

    @TableField("到期日期")
    private String expireDate;

    @TableField("证书描述")
    private String description;

    @TableField("证照类型")
    private String typeDesc;
} 