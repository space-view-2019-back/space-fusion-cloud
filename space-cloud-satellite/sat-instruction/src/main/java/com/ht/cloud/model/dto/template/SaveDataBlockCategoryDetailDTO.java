package com.ht.cloud.model.dto.template;

import cn.hutool.core.util.IdUtil;
import com.ht.cloud.model.entity.BInstructionBlockCategoryDetail;
import com.ht.cloud.model.entity.RDataBlockInstructionCategoryType;
import com.ht.cloud.model.enums.InstructionInputType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;


@Data
@EqualsAndHashCode(callSuper = false)
public class SaveDataBlockCategoryDetailDTO {

    /**
     * 数据块类型id，对应b_data_block_type表id
     */
    @NotNull
    private Long typeId;

    /**
     * 1-时间偏移基于任务开始时间 2-时间偏移基于任务结束时间
     */
    @NotNull
    private Integer offsetTimeType;

    /**
     * 数据块中内容相对于星时的偏移量
     */
    @NotNull
    private Integer offsetTime;

    /**
     * 数据块中各内容描述
     */
    @NotBlank
    private String description;

    /**
     * 数据块中内容的虚拟信道识别字，十六进制
     */
    @NotBlank
    private String channelCode;

    /**
     * 数据块中各类型内容排序
     */
    private Integer sort;

    public RDataBlockInstructionCategoryType transEty(Long categoryId) {
        Long id = IdUtil.getSnowflakeNextId();
        return new RDataBlockInstructionCategoryType(id, categoryId, typeId, offsetTimeType, offsetTime, description, channelCode, sort);
    }

}
