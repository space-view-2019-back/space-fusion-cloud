package com.ht.cloud.model.dto.region;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.entity.BTargetRegion;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class SaveTargetRegionDTO {

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 名称
     */
    private String name;

    /**
     * 类型
     */
    private String type;

    /**
     * 面积
     */
    private Double area;

    /**
     * 描述
     */
    private String description;

    /**
     * 点位信息
     */
    private String regionInfo;


    public BTargetRegion transEty() {
        return new BTargetRegion(id, name, type, area, description, regionInfo);
    }

}
