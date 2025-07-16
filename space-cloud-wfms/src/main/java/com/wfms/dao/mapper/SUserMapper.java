package com.wfms.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wfms.dto.user.QueryUserDTO;
import com.wfms.entity.SUser;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2023-01-03
 */
public interface SUserMapper extends BaseMapper<SUser> {

    @Select("<script> select * from s_user <where>" +
            "<if test='query.nickname != null'>" +
            "  and nickname like '%'|| #{query.nickname} ||'%' " +
            "</if>" +
            "<if test='query.mobile != null'>" +
            "  and mobile like '%'|| #{query.mobile} ||'%' " +
            "</if>" +
            "<if test='query.likeTechGroup != null'>" +
            "  and tech_group ~ #{query.likeTechGroup}" +
            "</if>" +
            "<if test='query.status != null'>" +
            "  and  status = #{query.status} " +
            "</if>" +
            "<if test='query.role != null'>" +
            "  and  role = #{query.role} " +
            "</if>" +
            "<if test='query.deptId != null'>" +
            "  and  dept_id = #{query.deptId} " +
            "</if>" +
            "<if test='query.roleIds != null'>" +
            " and role in" +
            "<foreach collection='query.roleIds' item='id' open='(' separator=',' close=')'>" +
            " #{id}" +
            "</foreach> " +
            "</if>" +
            "<if test='query.techGroupList != null'>" +
            " and tech_group in" +
            "<foreach collection='query.techGroupList' item='id' open='(' separator=',' close=')'>" +
            " #{id}" +
            "</foreach> " +
            "</if>" +
            "</where>" +
            "</script>")
    Page<SUser> listPage(@Param("query") QueryUserDTO query);
}
