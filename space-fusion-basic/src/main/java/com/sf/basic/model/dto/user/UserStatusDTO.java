package com.sf.basic.model.dto.user;

import com.sf.basic.model.enums.UserStatusEnum;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserStatusDTO {


    /**
     * 用户ID
     */
    @NotNull
    private Long userId;

    /**
     * 用户状态
     */
    @NotNull
    private UserStatusEnum status;

}
