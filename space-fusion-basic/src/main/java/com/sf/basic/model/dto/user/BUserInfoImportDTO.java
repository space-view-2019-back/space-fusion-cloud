package com.sf.basic.model.dto.user;

import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;

/**
 * 用户扩展信息导入DTO
 */
@Data
public class BUserInfoImportDTO {

    @TableField("部门")
    private String deptName;

    @TableField("室")
    private String deptNameLast;
    
    @TableField("姓名")
    private String nickname;

    @TableField("身份证号码")
    private String idNumber;

    @TableField("岗位")
    private String jobPosition;

    @TableField("任职时间")
    private String tenurePeriod;

    @TableField("籍贯")
    private String nativePlace;

    @TableField("出生地")
    private String birthplace;

    @TableField("政治面貌")
    private String politicalStatus;

    @TableField("入党时间")
    private String partyJoinDate;

    @TableField("参加工作时间")
    private String workStartDate;

    @TableField("毕业学校（最高学历的）")
    private String highestSchool;

    @TableField("最高学位")
    private String highestDegree;

    @TableField("最高学历")
    private String highestEducation;

    @TableField("毕业时间")
    private String highestGradDate;

    @TableField("专业（最高学历的）")
    private String highestMajor;

    @TableField("次高学历毕业学校")
    private String secondSchool;

    @TableField("次高学历毕业专业")
    private String secondMajor;

    @TableField("次高学历毕业时间")
    private String secondGradDate;

    @TableField("职称")
    private String professionalTitle;

    @TableField("职称类别")
    private String titleCategory;

    @TableField("职称系列")
    private String titleSeries;

    @TableField("职称评定时间")
    private String titleEvalDate;

    @TableField("民族")
    private String ethnicity;

    @TableField("婚否")
    private String maritalStatus;

    @TableField("入公司时间")
    private String joinCompanyDate;

    @TableField("户口所在地")
    private String householdRegistration;

    @TableField("人员类别1")
    private String personnelCategory1;

    @TableField("人员类别2")
    private String personnelCategory2;

    @TableField("特殊项标识")
    private String specialFlag;

    @TableField("类别")
    private String personnelCategory;

    @TableField("技术级别")
    private String technicalLevel;

    @TableField("座机")
    private String landline;

    @TableField("具体分类")
    private String specificCategory;
} 