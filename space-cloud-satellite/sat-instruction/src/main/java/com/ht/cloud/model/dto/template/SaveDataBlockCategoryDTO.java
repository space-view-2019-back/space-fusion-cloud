package com.ht.cloud.model.dto.template;

import com.baomidou.mybatisplus.annotation.TableField;
import com.ht.cloud.model.entity.BInstructionBlockCategoryDetail;
import com.ht.cloud.model.entity.RDataBlockInstructionCategoryType;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;


@Data
@EqualsAndHashCode(callSuper = false)
public class SaveDataBlockCategoryDTO extends SaveBlockCategoryDTO {

    /**
     * 某一指令块类型中的数据块内容类型详情
     */
    @NotEmpty
    private List<SaveDataBlockCategoryDetailDTO> dataBlockInstructionCategoryTypeList;

    public List<RDataBlockInstructionCategoryType> transListEty() {
        return dataBlockInstructionCategoryTypeList.stream().map(item -> item.transEty(getId())).toList();
    }

}
