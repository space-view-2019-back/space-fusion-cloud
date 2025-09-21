package com.ht.cloud.model.dto.official;

import com.ht.cloud.enums.UrgencyTypeEnum;
import com.ht.cloud.model.entity.BOfficialRelease;
import com.ht.cloud.model.entity.BProcess;
import com.ht.cloud.model.entity.BProcessTemplate;
import com.ht.cloud.model.vo.ProcessNodeVo;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class SaveOfficialReleaseDTO {

    /**
     * 公文标题
     */
    @NotBlank
    private String title;

    /**
     * 文件数
     */
    @NotNull
    private Integer files;

    /**
     * 紧急程度 (0 - 平急, 1 - 加急, 2 - 特急)
     */
    @NotNull
    private UrgencyTypeEnum urgency;

    /**
     * 主送单位
     */
    @NotBlank
    private String mainRecipient;

    /**
     * 抄送单位
     */
    @NotBlank
    private String ccRecipient;

    /**
     * 发文编号
     */
    private String officialNo;

    /**
     * 打印份数
     */
    private Integer printCount;

    /**
     * 节点列表
     */
    @NotEmpty
    private List<SfProcessNodeVo> nodeVos;

    /**
     * 是否发送钉钉消息
     */
    private boolean sendDing;

    /**
     * 文件列表
     */
    @NotEmpty
    private List<String> fileList;

    public BProcess transProcessEty(BProcessTemplate processTemplate, BOfficialRelease officialRelease, Long loginId) {
        BProcess process = new BProcess(officialRelease.getId(), loginId);
        process.setSystemId(processTemplate.getSystemId());
        process.setTemplateId(processTemplate.getId());
        process.setType(processTemplate.getType());
        process.setSubject(officialRelease.getTitle());
        return process;
    }

    public BOfficialRelease transEty(Long loginId) {
        return new BOfficialRelease(title, files, JacksonUtil.toJsonString(fileList), urgency, mainRecipient, ccRecipient, officialNo, printCount, loginId);
    }


}
