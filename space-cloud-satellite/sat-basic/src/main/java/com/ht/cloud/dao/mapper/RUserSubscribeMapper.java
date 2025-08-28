package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.RUserSubscribe;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-29
 */
public interface RUserSubscribeMapper extends BaseMapper<RUserSubscribe> {
    @Select("SELECT DISTINCT\n" +
            "\tuser_id,\n" +
            "\tsatellite_id \n" +
            "FROM\n" +
            "\tr_user_subscribe \n" +
            "WHERE\n" +
            "\tsatellite_id = #{satelliteId}")
    List<RUserSubscribe> queryUserSat(Long satelliteId);

    @Select("SELECT DISTINCT satellite_id from r_user_subscribe where user_id = #{userId}")
    List<Long> querySatelliteIds(Long userId);

    @Select("<script> select bpm.para_code,bpm.id,bpm.para_name,rus.group_id  , rus.group_id as fromPackage, 3 as type,rus.id as aliasId,bpm.satellite_id from " +
            "r_user_subscribe  rus " +
            "inner join b_param bpm " +
            "on rus.param_id = bpm.id where rus.user_id = #{userId} " +
            "<if test='null != satelliteIds'>" +
            " and rus.satellite_id in <foreach collection='satelliteIds' item='id' open='(' separator=',' close=')'> #{id} </foreach>" +
            "</if> </script>")
    List<BParam> getUserSubscribeParam(@Param("userId") Long userId, @Param("satelliteIds") List<Long> satelliteIds);

}
