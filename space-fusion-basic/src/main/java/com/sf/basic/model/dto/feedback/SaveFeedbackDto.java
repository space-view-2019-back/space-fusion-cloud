package com.sf.basic.model.dto.feedback;

import com.sf.basic.model.entity.BFeedback;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class SaveFeedbackDto {

    /**
     * 标题
     */
    @NotBlank
    private String title;

    /**
     * 标签
     */
    @NotBlank
    private String tags;

    /**
     * 反馈内容
     */
    @NotBlank
    private String content;

    /**
     * 图片列表 img标签
     */
    private String images;

    /**
     * 资源ID
     */
    private Long resourceId;

    public BFeedback makeEntity(Long loginId) {
        return new BFeedback(title, tags, content, resourceId, loginId);
    }


}
