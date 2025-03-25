package com.sf.basic.model.dto.user;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CheckAccountDTO {

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户状态
     */
    @NotEmpty
    private String account;

}
