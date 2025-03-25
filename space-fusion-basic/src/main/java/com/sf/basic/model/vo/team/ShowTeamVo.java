package com.sf.basic.model.vo.team;

import com.sf.basic.model.entity.BTeam;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ShowTeamVo {

    /**
     * 主键
     */
    private Long id;

    /**
     * 项目的名称，必须唯一且不可为空
     */
    private String name;

    /**
     * 卫星集合
     */
    private List<Long> satelliteList;

    /**
     * 主任设计师列表
     */
    private List<UserBasicInfoVo> chiefDesignerList;

    public static ShowTeamVo makeVo(BTeam team) {
        return new ShowTeamVo(team.getId(), team.getName(), team.transSatellitedList());
    }

    public ShowTeamVo(Long id, String name, List<Long> satelliteList) {
        this.id = id;
        this.name = name;
        this.satelliteList = satelliteList;
    }
}
