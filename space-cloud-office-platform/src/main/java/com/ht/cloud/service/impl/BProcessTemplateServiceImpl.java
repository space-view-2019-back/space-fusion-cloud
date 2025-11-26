package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.template.QueryProcessTemplateDTO;
import com.ht.cloud.model.entity.BProcessTemplate;
import com.ht.cloud.dao.mapper.BProcessTemplateMapper;
import com.ht.cloud.model.vo.ProcessNodeVo;
import com.ht.cloud.service.DynamicServiceCaller;
import com.ht.cloud.service.IBProcessTemplateService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-02-25
 */
@Service
public class BProcessTemplateServiceImpl extends ServiceImpl<BProcessTemplateMapper, BProcessTemplate> implements IBProcessTemplateService {

    @Autowired
    private BProcessTemplateMapper processTemplateMapper;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    /**
     * 获取并初始化流程模板配置
     *
     * @param templateDTO 包含模板查询参数和登录信息的DTO对象
     * @return 返回已初始化配置的流程节点列表
     */
    @Override
    public List<ProcessNodeVo> getTemplateConfig(QueryProcessTemplateDTO templateDTO) {
        List<ProcessNodeVo> processNodeVos = processTemplateMapper.getTemplateConfig(templateDTO);
        initTemplate(processNodeVos, templateDTO.getLoginId());
        return processNodeVos;
    }

    /**
     * 初始化模板，为不同类型的节点设置用户信息
     *
     * @param processNodeVos 需要初始化的流程节点列表
     * @param loginId        当前登录用户的ID
     */
    private Map<Long, UserBasicInfoVo> initTemplate(List<ProcessNodeVo> processNodeVos, Long loginId) {
        // 从基础服务获取用户信息映射
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        processNodeVos.forEach(processNodeVo -> {
            switch (processNodeVo.getNodeType()) {
                case SUBMITTER -> {
                    // 将登录用户添加为提交者
                    processNodeVo.getHandleInfos().add(userBasicInfoVoMap.get(loginId));
                }
                case APPLY_DEFAULT,APPLY_MULTIPLE,APPLY_SINGLE -> {
                    // 从handle_by配置中添加默认审批人
                    if(StrUtil.isNotBlank(processNodeVo.getHandleBy())){
                        List<Long> userIds =  JacksonUtil.jsonToList(processNodeVo.getHandleBy(), Long.class);
                        if(CollectionUtil.isNotEmpty(userIds)){
                            userIds.forEach(userId -> {
                                processNodeVo.getHandleInfos().add(userBasicInfoVoMap.get(userId));
                            });
                        }
                    }
                }
            }
        });
        return  userBasicInfoVoMap;
    }

    /**
     * 验证流程模板配置
     *
     * @param templateId     模板ID
     * @param processNodeVos 待验证的流程节点列表
     * @param loginId        当前登录用户的ID
     * @return 返回验证后的流程节点列表
     */
    @Override
    public List<ProcessNodeVo> validTemplateConfig(Long templateId, List<SfProcessNodeVo> processNodeVos, Long loginId) {
        return validTemplateConfig(templateId,processNodeVos,loginId,new HashMap<>());
    }

    @Override
    public List<ProcessNodeVo> validTemplateConfig(Long templateId, List<SfProcessNodeVo> processNodeVos, Long loginId, Map<String, List<Long>> userMaps) {
        Integer groupKey = null;
        List<SfProcessNodeVo> groupVos =   processNodeVos.stream().filter(item-> ObjUtil.isNotNull(item.getGroupKey())).toList();
        if(CollectionUtil.isNotEmpty(groupVos)){
            groupKey = groupVos.getFirst().getGroupKey();;
        }
        // 获取原始模板配置
        List<ProcessNodeVo> processNodeVoConfig = processTemplateMapper.getTemplateConfigById(templateId,groupKey);
        if (processNodeVos.size() != processNodeVoConfig.size() ) {
            throw new InvalidParamException("流程节点配置异常");
        }
        // 重置默认配置，避免传入错误值
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = initTemplate(processNodeVoConfig, loginId);
        // 将待验证的节点转换为Map形式，方便查找
        Map<Long, SfProcessNodeVo> processNodeVoMap = processNodeVos.stream().collect(Collectors.toMap(SfProcessNodeVo::getId, Function.identity()));
        processNodeVoConfig.getFirst().setDescription( processNodeVos.getFirst().getDescription());
        processNodeVoConfig.stream().filter(item->item.getNodeType().isInput()).forEach(nodeCfg -> {
            SfProcessNodeVo processNodeVo = processNodeVoMap.get(nodeCfg.getId());
            if (ObjectUtil.isNull(processNodeVo)) {
                throw new InvalidParamException(processNodeVo.getNodeName() + "节点配置异常");
            }
            nodeCfg.setDescription(processNodeVo.getDescription());
            nodeCfg.setHandleInfos(processNodeVo.getHandleInfos());
            nodeCfg.handleJoinInfo(userBasicInfoVoMap,userMaps);
        });
        return processNodeVoConfig.stream().filter(item-> CollectionUtil.isNotEmpty(item.getHandleInfos())).toList();
    }

    @Override
    public List<ProcessNodeVo> emptyTemplateConfig(Long templateId,Long loginId, Map<String, List<Long>> userMaps) {
        List<ProcessNodeVo> processNodeVoConfig = processTemplateMapper.getTemplateConfigById(templateId,null)
                .stream().filter(item->item.getSequence() == 1 || userMaps.containsKey(item.getApplyKey())).toList();
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap =  initTemplate(processNodeVoConfig, loginId);
        processNodeVoConfig.forEach(item->item.handleJoinInfo(userBasicInfoVoMap,userMaps));
        return processNodeVoConfig;
    }

}
