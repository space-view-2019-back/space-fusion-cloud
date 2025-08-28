package com.ht.cloud.model.bo;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;


@Data
public class DingTalkMessage implements Serializable {

    /**
     *
     */
    private static final long serialVersionUID = 1L;

    /**
     * 卫星ID
     */
    private Long satelliteId;
    /**
     * 标题
     */
    private String title;
    /**
     * 内容
     */
    private String content;

    /**
     * 见DingTalkLogEnum
     */
    private DingTalkLogEnum type;

    /**
     * 是否在 title 增加 时间
     * 默认true
     */
    private Boolean isAddTitleAndTime = true;

    /**
     * 需要@ 的联系人
     */
    private List<String> mobileList;

    private Boolean showMobileList = true;

    /**
     * 异常报警时，需要星时
     */
    private LocalDateTime satelliteTime;


    /**
     * 关联ID(按类型不同，关联的表不同)
     */
    private Long refId;

    public DingTalkMessage() {
    }

    public DingTalkMessage(Long satelliteId, String title, String content, DingTalkLogEnum type) {
        super();
        this.satelliteId = satelliteId;
        this.title = title;
        this.content = content;
        this.type = type;
    }

    public DingTalkMessage(Long satelliteId, String content, DingTalkLogEnum type) {
        super();
        this.satelliteId = satelliteId;
        this.title = type.getDesc();
        this.content = content;
        this.type = type;
    }


    public DingTalkMessage(Long satelliteId, String title, String content, DingTalkLogEnum type, LocalDateTime satelliteTime, Long refId) {
        super();
        this.satelliteId = satelliteId;
        this.title = title;
        this.content = content;
        this.type = type;
        this.satelliteTime = satelliteTime;
        this.refId = refId;
    }

    public boolean isErrorMessage() {
        return ObjectUtil.isNull(satelliteId)
                || ObjectUtil.isNull(type)
                || StrUtil.isEmpty(title)
                || StrUtil.isEmpty(content);
    }

    public String msgKey() {
        return String.format("%s_%s", satelliteId, title);
    }

}
