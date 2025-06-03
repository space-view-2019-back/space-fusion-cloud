package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BMeetingAudioAnalyzeRecordMapper;
import com.ht.cloud.model.dto.meeting.extract.UpdateMeetingContentDTO;
import com.ht.cloud.model.entity.BMeetingAudioAnalyzeRecord;
import com.ht.cloud.service.IBMeetingAudioAnalyzeRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-05-29
 */
@Service
public class BMeetingAudioAnalyzeRecordServiceImpl extends ServiceImpl<BMeetingAudioAnalyzeRecordMapper, BMeetingAudioAnalyzeRecord> implements IBMeetingAudioAnalyzeRecordService {

    @Autowired
    private BMeetingAudioAnalyzeRecordMapper bMeetingAudioAnalyzeRecordMapper;


    @Override
    public void replaceContent(UpdateMeetingContentDTO contentDTO) {
        bMeetingAudioAnalyzeRecordMapper.replaceContent(contentDTO);
    }
}
