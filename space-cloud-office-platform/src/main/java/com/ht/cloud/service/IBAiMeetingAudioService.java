package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.meeting.extract.AiMeetingReExtDTO;
import com.ht.cloud.model.dto.meeting.extract.JoinMeetingRecordDTO;
import com.ht.cloud.model.dto.meeting.extract.QueryAiMeetingDTO;
import com.ht.cloud.model.dto.meeting.extract.UpdateMeetingContentDTO;
import com.ht.cloud.model.entity.BAiMeetingAudio;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-05-21
 */
public interface IBAiMeetingAudioService extends IService<BAiMeetingAudio> {

    void saveAudio(BAiMeetingAudio aiMeetingAudio);

    void extractAudio(BAiMeetingAudio aiMeetingAudio);

    void reExtract(AiMeetingReExtDTO extDTO);

    String generateMeetingSummaryMd(BAiMeetingAudio meetingAudio);

    Page<BAiMeetingAudio> listPage(@Valid QueryAiMeetingDTO queryDto);

    CommonResponse<?> updateContent(@Valid UpdateMeetingContentDTO contentDTO);

    void joinMeetingRecord(JoinMeetingRecordDTO joinMeetingRecordDTO);
}
