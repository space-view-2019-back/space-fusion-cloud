package com.sf.basic.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.basic.model.dto.user.QueryRosterUserDTO;
import com.sf.basic.model.entity.RTeamMember;
import com.sf.basic.model.entity.RUserDept;
import com.sf.basic.model.vo.user.RosterSUserVo;
import com.sf.core.model.bo.permission.UserPermissionBO;
import com.sf.basic.model.entity.RTeamPermission;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.dto.user.QueryUserDTO;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2020-06-18
 */
public interface SUserMapper extends BaseMapper<SUser> {

    List<SUser> queryList(@Param("query") QueryUserDTO query);

    List<RosterSUserVo> queryRosterList(@Param("query") QueryRosterUserDTO query);

    @Select("select distinct(source) from s_user ")
    List<String> getUserSourceList();

    /**
     *  按系统进行遍历 1.项目组权限 2.个人权限 3.部门权限
     */
    List<RTeamPermission> commonUserResourcePermission(@Param("userId") Long userId,@Param("deptIds") List<Long> deptIds );


    List<UserPermissionBO> userPermissionList(@Param("userId") Long userId);

    void batchUpdateUser(@Param("dataList") List<SUser> updateList);

    List<RTeamMember> adminTeamMember(@Param("userId") Long userId);

    void updateDeptRootId(@Param("dataList") List<RUserDept> userDeptList);

    List<SUser> queryOnlineNearUser(@Param("currentMonth") String currentMonth, @Param("lastMonth") String lastMonth);

}
