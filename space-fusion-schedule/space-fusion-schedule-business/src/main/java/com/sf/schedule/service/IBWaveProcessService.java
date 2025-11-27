package com.sf.schedule.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.schedule.model.dto.BWaveProcessSubmitDTO;
import com.sf.schedule.model.dto.QueryWaveProcessCenterDTO;
import com.sf.schedule.model.entity.BWaveProcess;
import com.sf.schedule.model.vo.WaveProcessVO;
import org.apache.ibatis.annotations.Param;

/**
 * 流程表 服务类
 *
 * @author system
 * @since 2025-01-15
 */
public interface IBWaveProcessService extends IService<BWaveProcess> {

    /**
     * 提交流程
     * 将前端筛选过的节点转换为流程和节点数据并保存
     *
     * @param submitDTO 流程提交数据
     * @return 流程ID
     */
    Long submitProcess(BWaveProcessSubmitDTO submitDTO);

    /**
     * 根据ID获取流程信息
     *
     * @param processId 流程ID
     * @return 流程信息
     */
    BWaveProcess getProcessById(Long processId);

    /**
     * 更新流程状态
     *
     * @param processId 流程ID
     * @param status 状态
     * @param handleSequence 处理节点序号
     */
    void updateProcessStatus(Long processId, SfProcessStatusEnum status, Integer handleSequence);

    Page<WaveProcessVO> centerPage(QueryWaveProcessCenterDTO queryDto);

    BWaveProcess getDetail(@Param("dataId") Long dataId, @Param("refId") Long refId);

    CommonResponse<?> cancelProcess(Long processId);

    Integer handApplyCount(Long loginId);
}
