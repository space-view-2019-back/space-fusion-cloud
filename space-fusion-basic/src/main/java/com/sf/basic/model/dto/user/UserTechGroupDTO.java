package com.sf.basic.model.dto.user;

import com.sf.basic.model.entity.SUserExt;
import com.sf.basic.model.enums.UserExtContractTypeEnum;
import com.sf.basic.model.enums.UserExtEmployeeTypeEnum;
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
public class UserTechGroupDTO {

    /**
     * 用户id
     */
    @NotNull(message = "用户id不能为空")
    private Long userId;

    /**
     * 专业组
     */
    @NotBlank(message = "专业组不能为空")
    private String techGroup;

}
