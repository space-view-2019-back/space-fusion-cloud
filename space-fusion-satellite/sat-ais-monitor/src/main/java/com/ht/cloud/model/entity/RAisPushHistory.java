package com.ht.cloud.model.entity;

import cn.hutool.core.date.LocalDateTimeUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ht.cloud.model.enums.AisPushChannelEnum;
import com.ht.cloud.model.enums.AisPushStatusEnum;
import com.sf.core.utils.StrUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-08-01
 */
@Data
@NoArgsConstructor
@TableName("r_ais_push_history")
public class RAisPushHistory implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 文件历史ID
     */
    private Long historyId;

    /**
     * 推送开始索引
     */
    private Integer pushStartIdx;

    /**
     * 推送结束索引
     */
    private Integer pushEndIdx;

    /**
     * 推送状态
     */
    private AisPushStatusEnum pushStatus;

    /**
     * 推送数量
     */
    private Integer pushCount;

    /**
     * 推送文件路径
     */
    private String pushObsPath;

    /**
     * 推送消息详情
     */
    private String pushDetail;

    /**
     * 推送时间
     */
    private LocalDateTime pushTime;

    /**
     * 推送描述
     */
    private String pushDesc;

    private String aisTotalInfo;

    /**
     * 推送类型： 1，船讯网 2，瓯海星
     */
    private AisPushChannelEnum pushChannel;

    /**
     * 异常处理
     */
    private Boolean expHandle = Boolean.FALSE;

    public RAisPushHistory(Long historyId, String pushObsPath) {
        this.historyId = historyId;
        this.pushObsPath = pushObsPath;
        this.pushStartIdx = 0;
        this.pushChannel = AisPushChannelEnum.PUSH_DFH;
        this.pushStatus = AisPushStatusEnum.SUCCESS;
        this.pushTime = LocalDateTime.now();
    }


    public RAisPushHistory(AisPushChannelEnum pushChannel, String aisTotalInfo, Long historyId, Integer pushStartIdx, Integer pushEndIdx, AisPushStatusEnum pushStatus, Integer pushCount, String pushObsPath) {
        this.pushChannel = pushChannel;
        this.historyId = historyId;
        this.pushStartIdx = pushStartIdx;
        this.pushEndIdx = pushEndIdx;
        this.pushStatus = pushStatus;
        this.pushCount = pushCount;
        this.pushObsPath = pushObsPath;
        this.pushTime = LocalDateTime.now();
        this.aisTotalInfo = aisTotalInfo;
    }

    public static RAisPushHistory makeOhx(Long historyId, AisPushStatusEnum pushStatus, String pushObsPath) {
        return new RAisPushHistory(AisPushChannelEnum.PUSH_OHX, StrUtil.EMPTY, historyId, 0, 0, pushStatus, 0, pushObsPath);
    }

    public static RAisPushHistory makeCxw(Long historyId, String aisTotalInfo, Integer pushStartIdx, AisPushStatusEnum pushStatus, String pushObsPath) {
        return new RAisPushHistory(AisPushChannelEnum.PUSH_CXY, aisTotalInfo, historyId, pushStartIdx, pushStartIdx, pushStatus, 0, pushObsPath);
    }

    public void appendDesc(String desc) {
        String append = String.format("==>>【%s】%s%s", LocalDateTimeUtil.formatNormal(LocalDateTime.now()), desc, StrUtil.CRLF);
        if (StrUtil.isBlank(pushDesc)) {
            pushDesc = "";
        }
        pushDesc += append;
    }

    public void putPushCount(Integer pushCount) {
        this.pushCount = pushCount;
        this.pushEndIdx = pushCount;
    }


}
