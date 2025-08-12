package com.sf.core.model.vo.user;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

import java.time.LocalDate;

@Data
public class UserInfoVO {
    /**
     * id
     */
    private Long id;

    /**
     * 身份证号码
     */
    private String idNumber;

    /**
     * 岗位
     */
    private String jobPosition;

    /**
     * 任职时间（字符串，如2018-2022）
     */
    private LocalDate tenurePeriod;

    /**
     * 籍贯
     */
    private String nativePlace;

    /**
     * 出生地
     */
    private String birthplace;

    /**
     * 政治面貌
     */
    private String politicalStatus;

    /**
     * 入党时间
     */
    private LocalDate partyJoinDate;

    /**
     * 参加工作时间
     */
    private LocalDate workStartDate;

    /**
     * 毕业学校（最高学历的）
     */
    private String highestSchool;

    /**
     * 最高学位
     */
    private String highestDegree;

    /**
     * 最高学历
     */
    private String highestEducation;

    /**
     * 毕业时间（最高学历）
     */
    private LocalDate highestGradDate;

    /**
     * 专业（最高学历的）
     */
    private String highestMajor;

    /**
     * 次高学历毕业学校
     */
    private String secondSchool;

    /**
     * 次高学历毕业专业
     */
    private String secondMajor;

    /**
     * 次高学历毕业时间
     */
    private LocalDate secondGradDate;

    /**
     * 职称
     */
    private String professionalTitle;

    /**
     * 职称类别
     */
    private String titleCategory;

    /**
     * 职称系列
     */
    private String titleSeries;

    /**
     * 职称评定时间
     */
    private LocalDate titleEvalDate;

    /**
     * 民族
     */
    private String ethnicity;

    /**
     * 婚否
     */
    private String maritalStatus;

    /**
     * 入公司时间
     */
    private LocalDate joinCompanyDate;

    /**
     * 户口所在地
     */
    private String householdRegistration;

    /**
     * 人员类别1
     */
    private String personnelCategory1;

    /**
     * 人员类别2（细化）
     */
    private String personnelCategory2;

    /**
     * 特殊项标识
     */
    private String specialFlag;

    /**
     * 人员类别
     */
    private String personnelCategory;

    /**
     * 技术级别
     */
    private String technicalLevel;

    /**
     * 座机
     */
    private String landline;

    /**
     * 用户id
     */
    private Long userId;
}
