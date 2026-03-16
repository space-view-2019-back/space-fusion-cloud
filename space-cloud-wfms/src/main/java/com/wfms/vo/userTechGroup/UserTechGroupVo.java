package com.wfms.vo.userTechGroup;

import com.baomidou.mybatisplus.annotation.TableField;
import com.wfms.entity.BUserTechGroup;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class UserTechGroupVo extends BUserTechGroup {

    /**
     * 专业组名称（展示用，由 techGroupId 解析得到）
     */
    @TableField(exist = false)
    private String techGroup;
}
