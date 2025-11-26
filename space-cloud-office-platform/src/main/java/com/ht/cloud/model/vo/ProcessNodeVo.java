package com.ht.cloud.model.vo;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.enums.ProcessStatusEnum;
import com.ht.cloud.model.entity.RProcessNode;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.enums.SfNodeInputEnum;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.StrUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
public class ProcessNodeVo extends SfProcessNodeVo {

    /**
     * 节点状态：	1-流程中	2-拒绝	3-完成';
     */
    private ProcessStatusEnum nodeStatus;

    /**
     * 处理人
     */
    @JsonIgnore
    private String handleBy;

    /**
     * 节点确认信息[Json]
     */
    @JsonIgnore
    private String confirmInfo;

    public boolean isFirstSeq(){
        return sequence == 1;
    }

    public void handleJoinInfo( Map<Long, UserBasicInfoVo> userBasicInfoVoMap,Map<String, List<Long>> userMaps){
        // 自定义用户关联
        if(StrUtil.isNotBlank(applyKey) &&  !SfNodeInputEnum.REMOTE_SERVICE_APPLY_NOTIFY.equals(nodeType)){
            getHandleInfos().clear();
            List<Long> users =  userMaps.get(applyKey);
            if(CollectionUtil.isNotEmpty(users)){
                users .forEach(userId -> {
                    UserBasicInfoVo userBasicInfoVo =  userBasicInfoVoMap.get(userId);
                    if(ObjectUtil.isNull(userBasicInfoVo)){
                        throw  new InvalidParamException("流程节点用户ID传参错误！！"+ nodeName+",userId:"+userId);
                    }
                    getHandleInfos().add(userBasicInfoVo);
                });
            }
        }
        // 如果节点类型为输入类型，验证必填项并设置处理信息
        if (required) {
            EntityValidateUtil.valid(getHandleInfos());
        }
    }

    public RProcessNode tranEty(boolean isApply, Long processId, Long loginId) {
        RProcessNode processNode =  new RProcessNode(processId, nodeName,applyType, sequence, loginId);
        processNode.setSendCard(SfNodeInputEnum.CUSTOM_JOIN_APPLY_NOTIFY.equals(nodeType)
                || (!isApply &&  processNode.isFirstSeq() &&  "auto".equals(confirmInfo)));
        processNode.setConfirmInfo(confirmInfo);
        processNode.setAutoApply(autoApply);
        processNode.setDescription(description);
        return processNode;
    }

}
