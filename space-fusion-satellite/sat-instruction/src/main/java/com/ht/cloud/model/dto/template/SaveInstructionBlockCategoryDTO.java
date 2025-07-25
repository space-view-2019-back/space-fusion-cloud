package com.ht.cloud.model.dto.template;

import com.ht.cloud.model.entity.BInstructionBlockCategoryDetail;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;


@Data
@EqualsAndHashCode(callSuper = false)
public class SaveInstructionBlockCategoryDTO extends SaveBlockCategoryDTO {
    /**
     * 某一数据块类型中的指令详情
     */
    @NotEmpty
    private List<SaveInstructionBlockCategoryDetailDTO> instructionBlockCategoryDetailList;

    public List<BInstructionBlockCategoryDetail> transListEty() {
        return instructionBlockCategoryDetailList.stream().map(item -> item.transEty(getId())).toList();
    }

}
