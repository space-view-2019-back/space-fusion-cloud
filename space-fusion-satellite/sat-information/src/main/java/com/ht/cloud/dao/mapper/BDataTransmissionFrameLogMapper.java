package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BDataTransmissionFrameLog;
import com.ht.cloud.model.vo.DataTransFrameLog;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2021-11-12
 */
public interface BDataTransmissionFrameLogMapper extends BaseMapper<BDataTransmissionFrameLog> {


    @Select("select "
            + " count(1) as count,"
            + " type,"
            + " virtual_channel_code as code,"
            + " dat_file_path as filePath"
            + " from b_data_transmission_frame_log "
            + " where data_transmission_task_id = #{id}"
            + " and virtual_channel_code in(${codeList})"
            + " group by dat_file_path,virtual_channel_code, type ")
    List<DataTransFrameLog> queryFrameLogSummary(@Param("id") Long dataTransmissionId, @Param("codeList") String codeList);


    @Select("select  "
            + " pre_frame_address as preFrameAddress,"
            + " next_frame_address as nextFrameAddress,"
            + " pre_frame_count as preFrameCount,"
            + " next_frame_count as nextFrameCount,"
            + " frame_count_different_value as frameCountDifferentValue"
            + " from b_data_transmission_frame_log where data_transmission_task_id = #{id}"
            + " and  virtual_channel_code = #{code} and type = 2 "
            + " and  dat_file_path = #{filePath} "
            + " order by sort asc limit #{size}  offset 0")
    List<BDataTransmissionFrameLog> queryErrorLogs(@Param("id") Long dataTransmissionId, @Param("code") String code, @Param("filePath") String filePath, @Param("size") int size);

}
