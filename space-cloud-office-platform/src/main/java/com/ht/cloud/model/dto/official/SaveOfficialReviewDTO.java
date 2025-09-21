package com.ht.cloud.model.dto.official;

import com.ht.cloud.model.entity.BOfficialRelease;
import com.ht.cloud.model.entity.BOfficialReview;
import com.ht.cloud.model.entity.BProcess;
import com.ht.cloud.model.entity.BProcessTemplate;
import com.ht.cloud.model.vo.ProcessNodeVo;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class SaveOfficialReviewDTO {

    /**
     * 公文ID
     */
    @NotNull
    private Long releaseId;

    /**
     * 节点列表
     */
    @NotEmpty
    private List<SfProcessNodeVo> nodeVos;

    /**
     * 是否发送钉钉消息
     */
    private boolean sendDing;

    public BProcess transProcessEty(BProcessTemplate processTemplate, BOfficialReview officialReview, BOfficialRelease officialRelease, Long loginId) {
        BProcess process = new BProcess(officialReview.getId(), loginId);
        process.setSystemId(processTemplate.getSystemId());
        process.setTemplateId(processTemplate.getId());
        process.setType(processTemplate.getType());
        process.setSubject(officialRelease.getTitle() + "[传阅]");
        return process;
    }


    public BOfficialReview transEty(BOfficialRelease officialRelease, Long loginId) {
        return new BOfficialReview(officialRelease.getId(), officialRelease.getTitle(), officialRelease.getFiles(), loginId);
    }

}
