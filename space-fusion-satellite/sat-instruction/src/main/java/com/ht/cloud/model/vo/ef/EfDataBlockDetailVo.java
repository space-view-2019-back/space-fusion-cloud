package com.ht.cloud.model.vo.ef;

import com.ht.cloud.model.entity.RDataBlockInstructionCategoryType;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class EfDataBlockDetailVo {


    private Long id;

    /**
     * 数据块中各内容描述
     */
    private String description;


    /**
     * 数据块中内容相对于星时的偏移量
     */
    private Integer offsetTime;

    /**
     * 数据块类型
     */
    private EfDataBlockTypeVo dataBlockType;

    public EfDataBlockDetailVo(Long id, String description, Integer offsetTime) {
        this.id = id;
        this.description = description;
        this.offsetTime = offsetTime;
    }

    public static EfDataBlockDetailVo makeVo(RDataBlockInstructionCategoryType categoryType) {
        return new EfDataBlockDetailVo(categoryType.getId(), categoryType.getDescription(), categoryType.getOffsetTime());
    }
}