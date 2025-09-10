package com.ht.cloud.model.entity;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.ht.cloud.enums.ProcessStatusEnum;
import com.ht.cloud.enums.TemplateTypeEnum;
import com.sf.core.model.bo.ding.CustomCardDataDTO;
import com.sf.core.model.bo.process.SubmitProcessBO;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * <p>
 *
 * </p>
 *
 * @author Wh
 * @since 2025-02-25
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_process")
public class BProcess implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 系统ID（缓存）
     */
    private Long systemId;

    /**
     * 模板ID（缓存）
     */
    private Long templateId;

    /**
     * 流程类型（缓存）
     */
    private TemplateTypeEnum type;

    /**
     * 关联流程节点信息
     */
    private String refInfo;

    /**
     * 流程主题
     */
    private String subject;

    /**
     * 关联流程节点ID
     */
    private Long refId;

    /**
     * 流程状态:	0-撤销	1-流程中	2-拒绝	3-完成
     */
    private ProcessStatusEnum processStatus;

    /**
     * 创建时间
     */
    private LocalDateTime createAt;

    /**
     * 待处理序列
     */
    private Integer handleSequence;

    /**
     * 创建人
     */
    private Long createBy;

    /**
     * 更新时间
     */
    private LocalDateTime updateAt;

    /**
     * 更新人
     */
    private Long updateBy;

    /**
     * 回调信息
     */
    private String callbackInfo;

    /**
     * 卡片信息
     */
    private String cardData;

    /*============自定义字段==========*/

    /**
     * 系统名称
     */
    @TableField(exist = false)
    private String systemName;

    /**
     * 标题
     */
    @TableField(exist = false)
    private String title;

    /**
     * 待处理节点名称
     */
    @TableField(exist = false)
    private String handleNode;

    /**
     * 待处理节点ID
     */
    @TableField(exist = false)
    private Long nodeId;

    /**
     * 提交人
     */
    @TableField(exist = false)
    private UserBasicInfoVo submitUser;

    /**
     * 卡片信息
     */
    @TableField(exist = false)
    private List<CustomCardDataDTO> cardDataDTOS;

    /**
     * 自定义传参
     */
    @TableField(exist = false)
    private Map<String,String> customParamMap = new HashMap<>();

    public BProcess(Long refId, Long createBy) {
        this.id = IdUtil.getSnowflakeNextId();
        this.refId = refId;
        this.refInfo = StrUtil.EMPTY;
        this.processStatus = ProcessStatusEnum.IN_PROGRESS;
        this.createAt = LocalDateTime.now();
        this.createBy = createBy;
    }

    public static BProcess makeCallProcess(SubmitProcessBO submitProcessBO,Long loginId) {
        BProcess process = new BProcess(submitProcessBO.getDataId(),loginId);
        process.setRefInfo(submitProcessBO.getCacheData());
        process.setCallbackInfo(JacksonUtil.toJsonString(submitProcessBO));
        return process;
    }

    public Map<String, String> generateCardParamMap() {
        Map<String, String> cardParamsMap = new HashMap<>();
        cardParamsMap.put("status", getProcessStatus().getDesc());
        cardParamsMap.put("statusImage", getProcessStatus().imageName());
        return cardParamsMap;
    }
    public void putProcessTemplate(BProcessTemplate processTemplate) {
        setSystemId(processTemplate.getSystemId());
        setTemplateId(processTemplate.getId());
        setType(processTemplate.getType());
    }
}
