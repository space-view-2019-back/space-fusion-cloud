package com.sf.schedule.model.vo;

import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class WaveUserInfoVo {

    /**
     * 头像
     */
    @NotNull
    private Long id;

    /**
     * 节点id
     */
    private Long nodeId;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像
     */
    private String avatar;


    /**
     * 处理时间
     */
    private LocalDateTime handleTime;

    /**
     * 描述
     */
    private String description;

    /**
     * 节点状态：	1-流程中	2-拒绝	3-完成';
     */
    private SfProcessStatusEnum nodeStatus;

    public WaveUserInfoVo(Long id, String nickname, String avatar) {
        this.id = id;
        this.nickname = nickname;
        this.avatar = avatar;
    }

    public static WaveUserInfoVo copy(UserBasicInfoVo infoVo) {
        return new WaveUserInfoVo(infoVo.getId(), infoVo.getNickname(), infoVo.getAvatar());
    }
}
