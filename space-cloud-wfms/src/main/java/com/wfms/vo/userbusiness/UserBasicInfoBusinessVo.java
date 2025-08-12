package com.wfms.vo.userbusiness;

import com.baomidou.mybatisplus.annotation.TableField;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.Data;

@Data
public class UserBasicInfoBusinessVo extends UserBasicInfoVo {
    /**
     * WBS3级做标记用
     */
    private Integer index;

    /**
     * 专业组
     */
    private String techGroup;
}
