package com.sf.basic.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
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

    @Select("select distinct(source) from s_user ")
    List<String> getUserSourceList();

    /**
     * 用户权限+用户组权限
     *
     * @param userId
     * @return
     */
    List<RTeamPermission> userResourcePermissionList(@Param("userId") Long userId);


    List<UserPermissionBO> userPermissionList(@Param("userId") Long userId);

    void batchUpdateUser(@Param("dataList") List<SUser> updateList);
}
