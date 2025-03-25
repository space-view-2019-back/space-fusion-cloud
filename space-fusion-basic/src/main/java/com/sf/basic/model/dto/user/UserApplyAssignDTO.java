package com.sf.basic.model.dto.user;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserApplyAssignDTO {


    /**
     * 用户ID
     */
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    /**
     * 卫星列表
     */
    private List<Long> satList = new ArrayList<>();

    /**
     * 添加列表
     */
    private List<String> addList = new ArrayList<>();

    /**
     * 移除列表
     */
    private List<String> removeList = new ArrayList<>();

}
