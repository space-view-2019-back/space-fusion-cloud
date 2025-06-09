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
public class QueryLevelDictDTO {

    /**
     * 字典类型
     */
    @NotNull
    private LevelDictTypeEnum dictType;

}
