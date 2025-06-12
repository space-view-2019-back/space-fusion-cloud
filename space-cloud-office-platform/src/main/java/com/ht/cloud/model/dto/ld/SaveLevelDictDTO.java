package com.ht.cloud.model.dto.ld;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.enums.LevelDictTypeEnum;
import com.ht.cloud.model.entity.BLevelDict;
import com.sf.core.utils.MenuUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;


@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class SaveLevelDictDTO {

    /**
     * ID（传值为修改）
     */
    private Long id;

    /**
     * 父节点
     */
    private Long parentId;

    /**
     * 名称(2-20)
     */
    @NotBlank(message = "名称")
    @Size(min = 2, max = 20)
    private String name;

    /**
     *  描述
     */
    private String description;

    /**
     * 字典类型
     */
    @NotNull(message = "字典类型不能为空！")
    private LevelDictTypeEnum dictType;

    public BLevelDict transEty(Long loginId) {
        parentId = ObjectUtil.isNull(parentId) ? MenuUtil.DEF_PARENT_ID : parentId;
        return new BLevelDict(id, parentId, name,dictType,loginId,description);
    }

}
