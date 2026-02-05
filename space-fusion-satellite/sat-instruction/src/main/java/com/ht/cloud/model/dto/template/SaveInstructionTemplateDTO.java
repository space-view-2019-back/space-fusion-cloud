package com.ht.cloud.model.dto.template;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.BInstructionTemplate;
import com.ht.cloud.model.entity.RTemplateBlockCategory;
import com.ht.cloud.model.enums.InstructionTemplateType;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-06
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class SaveInstructionTemplateDTO extends QuerySatelliteDTO {

    /**
     * 主键-int8雪花算法
     */
    private Long id;

    /**
     * 模板名称
     */
    @NotEmpty
    private String name;

    /**
     * 模板描述
     */
    private String description;


    /**
     * 模板类型，1-数传 2-成像
     */
    @NotNull
    private InstructionTemplateType type;

    /**
     * 任务模板中含有的块种类数据
     */
    @NotEmpty
    private List<SaveTemplateBlockCategoryDTO> blockCategoryList;

    /**
     * 对外开放API
     */
    private boolean openApi;

    public BInstructionTemplate transEty(Long currentId) {
        Long gid = ObjectUtil.isNull(id) ? IdUtil.getSnowflakeNextId() : id;
        BInstructionTemplate instructionTemplate = new BInstructionTemplate(gid, name, description, satelliteId, type);
        instructionTemplate.setOpenApi(openApi);
        if (ObjectUtil.isNull(id)) {
            instructionTemplate.setCreateTime(LocalDateTime.now());
            instructionTemplate.setCreateUserId(currentId);
        } else {
            instructionTemplate.setUpdateTime(LocalDateTime.now());
            instructionTemplate.setUpdateUserId(currentId);
        }
        return instructionTemplate;
    }

    public List<RTemplateBlockCategory> transList() {
        AtomicInteger atomicInteger = new AtomicInteger(0);
        return blockCategoryList.stream().map(item -> new RTemplateBlockCategory(id, item.getId(), atomicInteger.incrementAndGet())).toList();
    }
}
