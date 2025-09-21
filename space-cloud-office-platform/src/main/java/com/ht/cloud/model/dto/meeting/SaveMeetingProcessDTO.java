package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.ht.cloud.enums.UrgencyTypeEnum;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.model.entity.BOfficialRelease;
import com.ht.cloud.model.entity.BProcess;
import com.ht.cloud.model.entity.BProcessTemplate;
import com.ht.cloud.model.vo.ProcessNodeVo;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class SaveMeetingProcessDTO {


    /**
     * 节点列表
     */
    private List<SfProcessNodeVo> nodeVos;

    /**
     * 是否发送钉钉消息
     */
    private boolean sendDing;


    public BProcess transProcessEty(BProcessTemplate processTemplate, BMeeting meeting, Long loginId) {
        BProcess process = new BProcess(meeting.getId(), loginId);
        process.setSystemId(processTemplate.getSystemId());
        process.setTemplateId(processTemplate.getId());
        process.setType(processTemplate.getType());
        process.setSubject(meeting.getSubject());
        process.getCustomParamMap().put("time", LocalDateTimeUtil.format(meeting.getUnionDebugTime(), DatePattern.NORM_DATETIME_PATTERN));
        return process;
    }

/*    public BOfficialRelease transEty(Long loginId) {
        return new BOfficialRelease(title, files, JacksonUtil.toJsonString(fileList), urgency, mainRecipient, ccRecipient, officialNo, printCount, loginId);
    }*/


}
