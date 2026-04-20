package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.meeting.MeetingRefInfoDTO;
import com.ht.cloud.model.dto.process.QueryProcessCenterDTO;
import com.ht.cloud.model.dto.process.QueryProcessDTO;
import com.ht.cloud.model.entity.BProcess;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.vo.ProcessNodeVo;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.process.SubmitProcessBO;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import jakarta.validation.Valid;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-02-25
 */
public interface IBProcessService extends IService<BProcess> {

    Page<BProcess> listPage(@Valid QueryProcessDTO queryDto);

    CommonResponse<Long> submitProcess(SubmitProcessBO submitProcessBO);

    void saveProcessInfo(BProcess process, Long templateId, List<SfProcessNodeVo> validProcessNodeVos, Long loginId);

    void saveProcessInfo(BProcess process, Long templateId, List<SfProcessNodeVo> validProcessNodeVos, Long loginId, Map<String, List<Long>> userMaps);

    void saveEmptyProcess(BProcess process, Long templateId,Long loginId, Map<String, List<Long>> userMaps);

    void cancel(Long dataId, boolean isNeedCancelMeetingData);

    BProcess getDetail(Long dataId, Long refId);

    void updateProcessInfo(Long processId, MeetingRefInfoDTO meetingProcessRefInfoDTO, boolean isNeedUpdateCalendar, Map<Long, UserBasicInfoVo> userBasicInfoVoMap);

    Page<BProcess> centerPage(QueryProcessCenterDTO queryDto);

    Integer handApplyCount(Long loginId);
}
