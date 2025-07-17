package com.sf.basic.model.dto.user;

import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.entity.SUserExt;
import com.sf.basic.model.enums.GenderEnum;
import com.sf.basic.model.enums.UserExtContractTypeEnum;
import com.sf.basic.model.enums.UserExtEmployeeTypeEnum;
import com.sf.core.model.enums.UserRoleEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 用户扩展信息
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserExtDTO {

    /**
     * id
     */
    private Long id;

    /**
     * 用户id
     */
    @NotNull(message = "用户id不能为空")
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

    /**
     * 专业组
     */
    private String techGroup;

    public SUserExt transEty() {
        return new SUserExt()
                .setUserId(userId)
                .setIdNumber(idNumber)
                .setHireDate(hireDate)
                .setContractType(contractType)
                .setEmployeeType(employeeType);
    }

    public SUserExt transUpdateEty() {
        return new SUserExt()
                .setId(id)
                .setUserId(userId)
                .setIdNumber(idNumber)
                .setHireDate(hireDate)
                .setContractType(contractType)
                .setEmployeeType(employeeType);
    }

}
