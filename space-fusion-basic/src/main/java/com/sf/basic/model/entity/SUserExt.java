package com.sf.basic.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDate;

import com.sf.basic.model.enums.UserExtContractTypeEnum;
import com.sf.basic.model.enums.UserExtEmployeeTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 用户表扩展表
 * </p>
 *
 * @author Wh
 * @since 2025-06-25
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("s_user_ext")
public class SUserExt implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-雪花算法
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 身份证号
     */
    private String idNumber;

    /**
     * 入职日期
     */
    private LocalDate hireDate;

    /**
     * 合同类型
     */
    private UserExtContractTypeEnum contractType;

    /**
     * 员工类型
     */
    private UserExtEmployeeTypeEnum employeeType;
}
