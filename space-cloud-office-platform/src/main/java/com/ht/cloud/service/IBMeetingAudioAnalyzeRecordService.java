package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.meeting.extract.UpdateMeetingContentDTO;
import com.ht.cloud.model.entity.BMeetingAudioAnalyzeRecord;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-05-29
 */
public interface IBMeetingAudioAnalyzeRecordService extends IService<BMeetingAudioAnalyzeRecord> {

    void replaceContent(UpdateMeetingContentDTO contentDTO);
}
