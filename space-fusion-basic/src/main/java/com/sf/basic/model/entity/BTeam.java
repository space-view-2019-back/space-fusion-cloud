package com.sf.basic.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;

/**
 * <p>
 *
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-09-13
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
public class BTeam implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-雪花算法
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 项目组名称
     */
    private String name;

    /**
     * 项目组id，对应本表数据
     */
    private Long parentId;

    private Integer level = 1;

    /**
     * 项目关联的卫星ID，使用JSON格式存储多个卫星ID，对应b_satellite表
     */
    private String satelliteIds;

    /**
     * 分组ID
     */
    private Long groupId;

    /**
     * 系统ID
     */
    private Long systemId;

    public List<Long> transSatellitedList() {
        return JacksonUtil.jsonToList(satelliteIds, Long.class);
    }

    public BTeam(Long id, String name) {
        this.id = id;
        this.name = name;
    }

    public BTeam(Long id, String name, Long parentId, Integer level) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.level = level;
    }

    public static BTeam makeTeam(Long id, String name, String satelliteIds) {
        BTeam team = new BTeam(id, name);
        team.setSatelliteIds(satelliteIds);
        return team;
    }

    public static BTeam makeTeam(Long id, String name,BTeam parentTeam) {
        return  new BTeam(id, name,parentTeam.getId(),parentTeam.getLevel()+1);
    }


    public static BTeam makeChildTeam(Long id, Long parentId, String name, String leaderIds) {
        BTeam team = new BTeam(id, name);
        team.setParentId(parentId);
        return team;
    }

}
