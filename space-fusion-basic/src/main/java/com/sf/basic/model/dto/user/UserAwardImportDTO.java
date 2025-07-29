package com.sf.basic.model.dto.user;

import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;
import java.time.LocalDate;

@Data
public class UserAwardImportDTO {
    @TableField("姓名")
    private String nickname;

    @TableField("奖励名称")
    private String awardName;

    @TableField("奖励类别")
    private String awardType;

    @TableField("获奖日期")
    private LocalDate awardDate;

    @TableField("颁发机构")
    private String issueOrg;

    @TableField("奖励描述")
    private String description;
} 