package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.ins.QueryApplyCenterInsDTO;
import com.ht.cloud.model.entity.SInstructionUpdateLog;
import com.ht.cloud.model.vo.ins.InstructionApplyLog;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wang
 * @since 2023-03-02
 */
public interface SInstructionUpdateLogMapper extends BaseMapper<SInstructionUpdateLog> {


    List<SInstructionUpdateLog> getLastLogList(@Param("updateIdList") List<Long> updateIdList, @Param("operateType") Integer operateType);

    List<SInstructionUpdateLog> getLastVersionList(@Param("versionIdList") List<Long> versionIdList);

    Page<InstructionApplyLog> myApplyList(@Param("query") QueryApplyCenterInsDTO query);

    List<InstructionApplyLog> lastApplyList(@Param("versionIdList") List<Long> versionIdList);
}
