package com.sf.biz.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.ding.DingProcessDTO;
import com.sf.biz.model.entity.BDingProcessInstances;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 钉钉审批流程实例 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-09-22
 */
public interface BDingProcessInstancesMapper extends BaseMapper<BDingProcessInstances> {

    List<BDingProcessInstances> getJoinList(@Param("dataId") Long id,@Param("processCode")  String processCode);

    RContractsSubjectNodes getJoinEty(@Param("dataId")  Long dataId);

    Page<BDingProcessInstances> listPage(DingProcessDTO dingProcessDTO);
}
