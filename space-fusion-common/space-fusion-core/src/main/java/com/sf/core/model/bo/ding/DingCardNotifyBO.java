package com.sf.core.model.bo.ding;

import cn.hutool.core.util.ObjectUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.enums.DingCardRedirectEnum;
import com.sf.core.model.enums.DingCardTypeEnum;
import com.sf.core.model.enums.SystemCodeEnum;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.StrUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DingCardNotifyBO {

    /**
     * 卡片类型
     */
    @NotNull
    private DingCardTypeEnum cardType;

    /**
     * 卡片信息Map
     */
    @NotEmpty
    private Map<String, String> cardInfoMap;


    /**
     * JSON MAP
     */
    private Map<String, Object> cardJsonParamsMap = new HashMap<>();

    /**
     * 接收人的用户ID
     */
    @NotEmpty
    private List<Long> receiverUserIds;

    /**
     * 这个考虑后面直接从配置文件读取，现在先写死
     */
    @NotNull
    private SystemCodeEnum systemCode;

    /**
     * 当前数据的ID
     */
    @NotNull
    private Long dataId;

    /**
     * 卡片ID
     */
    private Long cardId;

    /**
     * 页面重定向类型
     */
    @NotNull
    private DingCardRedirectEnum redirect;

    /**
     * 系统ID
     */
    private Long systemId;

    public DingCardNotifyBO(DingCardTypeEnum cardType,Map<String, String> cardInfoMap, Long dataId) {
        this.cardType = cardType;
        this.cardInfoMap = cardInfoMap;
        this.dataId = dataId;
    }

    public DingCardNotifyBO(DingCardTypeEnum cardType, Map<String, String> cardInfoMap, Map<String, Object> cardJsonParamsMap, List<Long> receiverUserIds, SystemCodeEnum systemCode, Long dataId, DingCardRedirectEnum redirect) {
        this.cardType = cardType;
        this.cardInfoMap = cardInfoMap;
        this.cardJsonParamsMap = cardJsonParamsMap;
        this.receiverUserIds = receiverUserIds;
        this.systemCode = systemCode;
        this.dataId = dataId;
        this.redirect = redirect;
    }

    public DingCardNotifyBO(DingCardTypeEnum cardType, Map<String, String> cardInfoMap, List<Long> receiverUserIds, SystemCodeEnum systemCode, Long dataId, DingCardRedirectEnum redirect) {
        this.cardType = cardType;
        this.cardInfoMap = cardInfoMap;
        this.receiverUserIds = receiverUserIds;
        this.systemCode = systemCode;
        this.dataId = dataId;
        this.redirect = redirect;
    }

    public DingCardNotifyBO(DingCardTypeEnum cardType, Map<String, String> cardInfoMap, List<Long> receiverUserIds, SystemCodeEnum systemCode, Long dataId, Long cardId) {
        this.cardType = cardType;
        this.cardInfoMap = cardInfoMap;
        this.receiverUserIds = receiverUserIds;
        this.systemCode = systemCode;
        this.dataId = dataId;
        this.cardId = cardId;
    }

    public DingCardNotifyBO(DingCardTypeEnum cardType, Map<String, String> cardInfoMap, Map<String, Object> cardJsonParamsMap, List<Long> receiverUserIds, SystemCodeEnum systemCode, Long dataId, Long cardId) {
        this.cardType = cardType;
        this.cardInfoMap = cardInfoMap;
        this.cardJsonParamsMap = cardJsonParamsMap;
        this.receiverUserIds = receiverUserIds;
        this.systemCode = systemCode;
        this.dataId = dataId;
        this.cardId = cardId;
    }

    /**
     * 普通通知
     * @param systemCode
     * @param content
     * @param receiverDingIds
     * @param dataId
     * @return
     */
    public static DingCardNotifyBO makeNotify(SystemCodeEnum systemCode, String content, List<Long> receiverDingIds, Long dataId,DingCardRedirectEnum redirect) {
        DingCardNotifyBO dingCardNotifyBO = new DingCardNotifyBO(DingCardTypeEnum.NOTIFY_CARD, Map.of("content", content,"title","星融联合平台","show_dtl",content.contains("已取消")?"false":"true"), receiverDingIds, systemCode, dataId,redirect);
        EntityValidateUtil.valid(dingCardNotifyBO);
        return dingCardNotifyBO;
    }


    public static DingCardNotifyBO makeStatusNotify(SystemCodeEnum systemCode, String notifyTitle, String status, String statusColor,List<CustomCardDataDTO> cardDataDTOS, List<Long> receiverUserIds,DingCardRedirectEnum redirect,Long dataId) {
        Map<String, String> cardInfoMap = new HashMap<>();
        cardInfoMap.put("status", status);
        cardInfoMap.put("status_color", statusColor);
        return makeStatusNotify(systemCode,notifyTitle,cardDataDTOS,receiverUserIds,redirect,dataId);
    }

    public static DingCardNotifyBO makeStatusNotify(SystemCodeEnum systemCode, String notifyTitle,List<CustomCardDataDTO> cardDataDTOS, List<Long> receiverUserIds,DingCardRedirectEnum redirect,Long dataId) {
        return makeStatusNotify(StrUtil.EMPTY,systemCode,notifyTitle,cardDataDTOS,receiverUserIds,redirect,dataId);
    }

    public static DingCardNotifyBO makeStatusNotify(String customSystemName, SystemCodeEnum systemCode, String notifyTitle,List<CustomCardDataDTO> cardDataDTOS, List<Long> receiverUserIds,DingCardRedirectEnum redirect,Long dataId) {
        Map<String, String> cardInfoMap = new HashMap<>();
        cardInfoMap.put("notify_title", notifyTitle);
        if(StrUtil.isNotBlank(customSystemName)){
            cardInfoMap.put("system", customSystemName);
        }
        return makeStatusNotify(cardInfoMap,Map.of("data_list",cardDataDTOS), receiverUserIds, systemCode, dataId,redirect);
    }

    public static DingCardNotifyBO makeStatusNotify( Map<String, String> cardInfoMap, Map<String, Object> cardJsonParamsMap, List<Long> receiverUserIds, SystemCodeEnum systemCode, Long dataId, DingCardRedirectEnum redirect) {
        DingCardNotifyBO dingCardNotifyBO = new DingCardNotifyBO(DingCardTypeEnum.STATUS_NOTIFY_CARD,cardInfoMap, cardJsonParamsMap, receiverUserIds, systemCode, dataId,redirect);
        EntityValidateUtil.valid(dingCardNotifyBO);
        return dingCardNotifyBO;
    }

    public static DingCardNotifyBO makeStatusNotifyForWave(String customSystemName, String processTitle, String status, String statusImage, SystemCodeEnum systemCode, String notifyTitle,List<CustomCardDataDTO> cardDataDTOS, List<Long> receiverUserIds,DingCardRedirectEnum redirect,Long dataId, Long systemId) {
        Map<String, String> cardInfoMap = new HashMap<>();
        cardInfoMap.put("notify_title", notifyTitle);
        if(StrUtil.isNotBlank(status)){
            cardInfoMap.put("status", status);
        }
        if(StrUtil.isNotBlank(statusImage)){
            cardInfoMap.put("status_image", statusImage);
        }
        // 流程id
        cardInfoMap.put("out_id", String.valueOf(dataId));
        // 系统名称
        cardInfoMap.put("system", customSystemName);
        // 流程名称
        cardInfoMap.put("notify_type", processTitle);
        DingCardNotifyBO dingCardNotifyBO = makeStatusNotifyForWave(cardInfoMap, Map.of("data_list", cardDataDTOS), receiverUserIds, systemCode, dataId, redirect);
        dingCardNotifyBO.setSystemId(systemId);
        return dingCardNotifyBO;
    }

    public static DingCardNotifyBO makeStatusNotifyForWave( Map<String, String> cardInfoMap, Map<String, Object> cardJsonParamsMap, List<Long> receiverUserIds, SystemCodeEnum systemCode, Long dataId, DingCardRedirectEnum redirect) {
        DingCardNotifyBO dingCardNotifyBO = new DingCardNotifyBO(DingCardTypeEnum.PROCESS_CARD,cardInfoMap, cardJsonParamsMap, receiverUserIds, systemCode, dataId,redirect);
        EntityValidateUtil.valid(dingCardNotifyBO);
        return dingCardNotifyBO;
    }

    /**
     * 流程通知
     *
     * @param systemCode
     * @param cardInfoMap
     * @param receiverUserIds
     * @param dataId
     * @return
     */
    public static DingCardNotifyBO makeProcess(SystemCodeEnum systemCode, Map<String, String> cardInfoMap, List<Long> receiverUserIds, Long dataId) {
        DingCardNotifyBO dingCardNotifyBO = new DingCardNotifyBO(DingCardTypeEnum.PROCESS_CARD, cardInfoMap, receiverUserIds, systemCode, dataId,DingCardRedirectEnum.DEFAULT);
        EntityValidateUtil.valid(dingCardNotifyBO);
        return dingCardNotifyBO;
    }


    public static DingCardNotifyBO makeCustom(SystemCodeEnum systemCode, Map<String, String> cardInfoMap, List<Long> receiverUserIds, Long dataId, Long cardId) {
        if (ObjectUtil.isNull(cardId)) {
           throw new InvalidParamException("cardId 错误，当前值：" + cardId);
        }
        DingCardNotifyBO dingCardNotifyBO = new DingCardNotifyBO(DingCardTypeEnum.CUSTOM_ID_CARD, cardInfoMap, receiverUserIds, systemCode, dataId, cardId);
        EntityValidateUtil.valid(dingCardNotifyBO);
        return dingCardNotifyBO;
    }

    /**
     * 自定义ID卡片,会根据ID自动映射值
     * @param systemCode
     * @param cardInfoMap
     * @param cardJsonParamsMap
     * @param receiverUserIds
     * @param dataId
     * @param cardId
     * @return
     */
    public static DingCardNotifyBO makeCustom(SystemCodeEnum systemCode, Map<String, String> cardInfoMap, Map<String, Object> cardJsonParamsMap, List<Long> receiverUserIds, Long dataId, Long cardId) {
        if (ObjectUtil.isNull(cardId)) {
           throw new InvalidParamException("cardId 错误，当前值：" + cardId);
        }
        DingCardNotifyBO dingCardNotifyBO = new DingCardNotifyBO(DingCardTypeEnum.CUSTOM_ID_CARD, cardInfoMap,cardJsonParamsMap, receiverUserIds, systemCode, dataId, cardId,DingCardRedirectEnum.DEFAULT, null);
        EntityValidateUtil.valid(dingCardNotifyBO);
        return dingCardNotifyBO;
    }

    /**
     * 卡片更新
     * @param cardInfoMap
     * @param dataId
     * @return
     */
    public static DingCardNotifyBO makeUpdate(Map<String, String> cardInfoMap,Long dataId) {
        return new DingCardNotifyBO(DingCardTypeEnum.UPDATE_NOTIFY_CARD, cardInfoMap,dataId);
    }

}
