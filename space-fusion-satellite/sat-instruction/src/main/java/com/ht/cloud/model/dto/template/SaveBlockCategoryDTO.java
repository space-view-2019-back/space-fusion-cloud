package com.ht.cloud.model.dto.template;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.BBlockCategory;
import com.ht.cloud.model.entity.BInstructionBlockCategoryDetail;
import com.ht.cloud.model.entity.RDataBlockInstructionCategoryType;
import com.ht.cloud.model.enums.BlockCategoryTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.util.List;


@EqualsAndHashCode(callSuper = true)
@Data
public class SaveBlockCategoryDTO extends QuerySatelliteDTO {


    /**
     * 主键-int8雪花算法
     */
    private Long id;

    /**
     * 1-指令块 2-数据块
     */
    @NotNull
    private BlockCategoryTypeEnum type;

    /**
     * 块种类名称
     */
    private String name;

    /**
     * 块种类描述
     */
    private String description;

    /**
     * 块种类显示顺序
     */
    private Integer sort;

    public BBlockCategory transEty() {
        Long gid = ObjectUtil.isNull(id) ? IdUtil.getSnowflakeNextId() : id;
        return new BBlockCategory(gid, type, name, description, satelliteId, sort);
    }
}
