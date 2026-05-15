package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.enums.MeetingUserGroupViewTypeEnum;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 保存会议用户群组DTO
 *
 * @author Claude
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaveMeetingUserGroupDTO {

    /**
     * 主键id（编辑时传入）
     */
    private Long id;

    /**
     * 查看类型（1-个人，2-所有人）
     */
    @NotNull(message = "查看类型不能为空")
    private MeetingUserGroupViewTypeEnum viewType;

    /**
     * 群组名称
     */
    @NotBlank(message = "群组名称不能为空")
    @Size(max = 255, message = "群组名称不能超过255个字符")
    private String groupName;

    /**
     * 群组用户idList
     */
    @NotEmpty(message = "群组成员不能为空")
    @Size(min = 1, message = "至少选择一个群组成员")
    private List<Long> groupUserIdList;

    /**
     * 群组用户ids（前端不传）
     */
    private String groupUserIds;

    public void makeParam(){
        if(CollectionUtil.isNotEmpty(this.groupUserIdList)){
            // 转换成String List
            this.groupUserIds = JacksonUtil.toJsonString(this.groupUserIdList.stream().map(String::valueOf).collect(Collectors.toList()));
        } else {
            this.groupUserIds = JacksonUtil.toJsonString(new ArrayList<>());
        }
    }
}
