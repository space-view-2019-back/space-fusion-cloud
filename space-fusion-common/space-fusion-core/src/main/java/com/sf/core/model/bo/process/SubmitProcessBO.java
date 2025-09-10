package com.sf.core.model.bo.process;

import com.sf.core.model.vo.process.SfProcessNodeVo;
import com.sf.core.utils.StrUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
public class SubmitProcessBO {

    /**
     * 模板类型
     */
    @NotNull
    private  Integer templateType;

    /**
     * 登录的用户ID
     */
    @NotNull
    private Long loginId;

    /**
     * 数据ID
     */
    @NotNull
    private  Long dataId;

    /**
     * 模板子类型
     */
    @NotNull
    private  Integer templateSubType;

    /**
     * 回调地址 ==>>>服务名 + 路由地址 (sat-information/tcpService/test2)
     */
    @NotBlank
    private String successCallbackUrl;

    /**
     * 回调地址 ==>>>服务名 + 路由地址 (sat-information/tcpService/test2/dataId)
     */
    @NotBlank
    private String failCallbackUrl;

    /**
     * 回调地址 ==>>>服务名 + 路由地址 (sat-information/tcpService/test2/dataId)
     */
    @NotBlank
    private String cancelCallbackUrl;

    /**
     * 审批节点信息
     */
    @NotEmpty
    private List<SfProcessNodeVo> nodeVos;


    /**
     * 卡片信息Map
     */
    @NotEmpty
    private Map<String,String> cardInfoMap;

    /**
     * 缓存数据
     */
    @NotBlank
    private String cacheData;


    /**
     * 回调数据(不做处理)
     */
    @NotBlank
    private String callbackData = StrUtil.EMPTY_JSON;

    /**
     * 用户审批来源映射（映射apply_key）
     */
    private Map<String, List<Long>> userMaps;

    public SubmitProcessBO(Integer templateType, Integer templateSubType, List<SfProcessNodeVo> nodeVos) {
        this.templateType = templateType;
        this.templateSubType = templateSubType;
        this.nodeVos = nodeVos;
    }
}
