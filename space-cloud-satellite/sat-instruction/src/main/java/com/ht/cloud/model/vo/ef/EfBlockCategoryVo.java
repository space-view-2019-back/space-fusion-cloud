package com.ht.cloud.model.vo.ef;

import com.ht.cloud.model.entity.BBlockCategory;
import com.ht.cloud.model.enums.BlockCategoryTypeEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class EfBlockCategoryVo {

    /**
     * 1-指令块
     * 2-数据块
     */
    private BlockCategoryTypeEnum type;

    /**
     * 块种类名称
     */
    private String name;

    /**
     * 某一数据块类型中的指令详情
     */
    private List<EfInstructionBlockVo> instructionBlockList;

    /**
     * 某一指令块类型中的数据块内容类型详情
     */
    private List<EfDataBlockDetailVo> dataBlockList;


    public EfBlockCategoryVo(BlockCategoryTypeEnum type, String name) {
        this.type = type;
        this.name = name;
    }

    public static boolean isInsBlock(BlockCategoryTypeEnum type) {
        return BlockCategoryTypeEnum.INSTRUCTION_BLOCK.equals(type);
    }

    public static EfBlockCategoryVo makeVo(BBlockCategory blockCategory) {
        EfBlockCategoryVo blockCategoryVo = new EfBlockCategoryVo(blockCategory.getType(), blockCategory.getName());
        if (EfBlockCategoryVo.isInsBlock(blockCategoryVo.getType())) {
            blockCategoryVo.setInstructionBlockList(new ArrayList<>());
        } else {
            blockCategoryVo.setDataBlockList(new ArrayList<>());
        }
        return blockCategoryVo;
    }

}