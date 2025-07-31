package com.sf.basic.model.vo.user;

import com.sf.basic.constant.SystemGlobalConstant;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
public class UserBuExtVO {
    /**
     * 用户id
     */
    private Long userId;

    /**
     * 专业组
     */
    private String techGroup;
}
