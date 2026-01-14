package com.ht.cloud.model.vo.meeting;

import com.ht.cloud.model.entity.BMeetingUserGroup;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;

/**
 * 会议用户群组VO
 *
 * @author Claude
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
public class MeetingUserGroupVo extends BMeetingUserGroup implements Serializable {

    private static final long serialVersionUID = 1L;

    // 此处为空Vo，继承实体类所有字段
    // 如需扩展字段，可在此添加

    /**
     * 群组用户idList
     */
    private List<Long> groupUserIdList;
}
