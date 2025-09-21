package com.ht.cloud.model.dto.meeting.extract;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class MeetingContentExtractDTO {

    /**
     * 全文概要
     */
    @JsonProperty(value = "SUMMARY")
    private String summary;

    /**
     * 关键词提取
     */
    @JsonProperty(value = "KEYWORDS")
    private List<String> keywords;

    /**
     * 章节速览
     */
    @JsonProperty(value = "CHAPTER_OVERVIEWS")
    private List<ExtractChapterOverviewDTO> chapterOverviews;

    /**
     * 发言总结
     */
    @JsonProperty(value = "DISCUSSION_POINTS")
    private List<ExtractDiscussionPointDTO> discussionPoints;

    /**
     * 待办事项
     */
    @JsonProperty(value = "ACTION_ITEMS")
    private List<ExtractActionItemDTO> actionItems;

    /**
     * 要点回顾
     */
    @JsonProperty(value = "IMPORTANT_INSIGHTS")
    private List<ExtractImportantInsightsDTO> importantInsights;

    /**
     * 会议纪要
     */
    @JsonProperty(value = "MEETING_SUMMARY")
    private ExtractMeetingSummaryDTO meetingSummary;

    private String subject;

    @NotNull
    private Long dataId;

    private String meetingSummaryMd;

}
