package com.ht.cloud.model.dto.seq;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.BUserSequence;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "保存用户遥测序列请求参数")
public class SaveUserSeqDTO extends QuerySatelliteDTO {

    /**
     * 主键-雪花算法
     */
    @Schema(description = "序列ID，新增时为空，更新时必填")
    private Long id;

    /**
     * 序列名称
     */
    @NotEmpty
    @Schema(description = "序列名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    /**
     * 序列描述
     */
    @Schema(description = "序列描述")
    private String description;

    /**
     * 指令列表
     */
    @NotEmpty
    @Schema(description = "序列关联指令列表", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<UserInsSeqDTO> insSeqDTOList;

    @Schema(description = "是否新增标记")
    private boolean add;

    public BUserSequence transEty(Long userId) {
        if (ObjectUtil.isNull(id)) {
            id = IdUtil.getSnowflakeNextId();
            add = true;
        }
        return new BUserSequence(id, name, description, getSatelliteId(), userId);
    }

}
