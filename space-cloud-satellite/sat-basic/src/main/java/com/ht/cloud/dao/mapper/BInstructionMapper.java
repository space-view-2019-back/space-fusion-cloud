package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.ins.OperateInsDTO;
import com.ht.cloud.model.dto.ins.QueryApplyInsDTO;
import com.ht.cloud.model.entity.BInstruction;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2021-04-25
 */
public interface BInstructionMapper extends BaseMapper<BInstruction> {

    Page<BInstruction> getManageList(@Param("query") QueryApplyInsDTO query);

    List<BInstruction> getOperateInsList(@Param("query") OperateInsDTO dataDto);

    void updateBatchApply(@Param("dataList") List<BInstruction> batchUpdateInsList, @Param("updateVersion") Boolean updateVersion);

    Long manageCount(@Param("query") QueryApplyInsDTO query);

}
