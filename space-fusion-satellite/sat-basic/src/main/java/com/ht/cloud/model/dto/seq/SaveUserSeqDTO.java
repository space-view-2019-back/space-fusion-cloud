package com.ht.cloud.model.dto.seq;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.BUserSequence;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class SaveUserSeqDTO extends QuerySatelliteDTO {

    /**
     * 主键-雪花算法
     */
    private Long id;

    /**
     * 序列名称
     */
    @NotEmpty
    private String name;

    /**
     * 序列描述
     */
    private String description;

    /**
     * 指令列表
     */
    @NotEmpty
    private List<UserInsSeqDTO> insSeqDTOList;

    private boolean add;

    public BUserSequence transEty(Long userId) {
        if (ObjectUtil.isNull(id)) {
            id = IdUtil.getSnowflakeNextId();
            add = true;
        }
        return new BUserSequence(id, name, description, getSatelliteId(), userId);
    }

}
