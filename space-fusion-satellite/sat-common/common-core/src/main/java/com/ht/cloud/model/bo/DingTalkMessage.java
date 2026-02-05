package com.ht.cloud.model.bo;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.dslplatform.json.CompiledJson;
import com.ht.cloud.model.enums.DingTalkLogEnum;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;


@CompiledJson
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

    /**
     * 异常报警时，需要星时
     */
    private LocalDateTime satelliteTime;

    /**
     * 关联ID(按类型不同，关联的表不同)
     */
    private Long refId;

    private Long messageId;

    private String refInfo;

    public DingTalkMessage() {

    }

    public DingTalkMessage(Long satelliteId, String title, String content, DingTalkLogEnum type) {
        super();
        this.messageId = IdUtil.getSnowflakeNextId();
        this.satelliteId = satelliteId;
        this.title = title;
        this.content = content;
        this.type = type;
    }



    public DingTalkMessage(Long satelliteId, String title, String content, DingTalkLogEnum type, LocalDateTime satelliteTime, Long refId) {
        super();
        this.messageId = IdUtil.getSnowflakeNextId();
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

    public Long getSatelliteId() {
        return satelliteId;
    }

    public void setSatelliteId(Long satelliteId) {
        this.satelliteId = satelliteId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public DingTalkLogEnum getType() {
        return type;
    }

    public void setType(DingTalkLogEnum type) {
        this.type = type;
    }

    public Boolean getAddTitleAndTime() {
        return isAddTitleAndTime;
    }

    public void setAddTitleAndTime(Boolean addTitleAndTime) {
        isAddTitleAndTime = addTitleAndTime;
    }

    public List<String> getMobileList() {
        return mobileList;
    }

    public void setMobileList(List<String> mobileList) {
        this.mobileList = mobileList;
    }
    public LocalDateTime getSatelliteTime() {
        return satelliteTime;
    }

    public void setSatelliteTime(LocalDateTime satelliteTime) {
        this.satelliteTime = satelliteTime;
    }

    public Long getRefId() {
        return refId;
    }

    public void setRefId(Long refId) {
        this.refId = refId;
    }

    public String getRefInfo() {
        return refInfo;
    }

    public void setRefInfo(String refInfo) {
        this.refInfo = refInfo;
    }

    public Long getMessageId() {
        return messageId;
    }

    public void setMessageId(Long messageId) {
        this.messageId = messageId;
    }
}
