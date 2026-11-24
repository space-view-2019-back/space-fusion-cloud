package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.template.QueryProcessTemplateDTO;
import com.ht.cloud.model.dto.template.QueryProcessTemplateDetailDTO;
import com.ht.cloud.model.dto.template.QueryProcessTemplatePageDTO;
import com.ht.cloud.model.dto.template.ProcessTemplateNodeDTO;
import com.ht.cloud.model.dto.template.SaveProcessTemplateDTO;
import com.ht.cloud.model.dto.template.SaveProcessTemplateDetailDTO;
import com.ht.cloud.model.entity.BProcessTemplate;
import com.ht.cloud.model.entity.RProcessNodeTemplate;
import com.ht.cloud.dao.mapper.BProcessTemplateMapper;
import com.ht.cloud.model.vo.ProcessNodeVo;
import com.ht.cloud.model.vo.ProcessTemplatePageVo;
import com.ht.cloud.service.DynamicServiceCaller;
import com.ht.cloud.service.IBProcessTemplateService;
import com.ht.cloud.service.IRProcessNodeTemplateService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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
     * 流程模板节点服务
     */
    @Autowired
    private IRProcessNodeTemplateService processNodeTemplateService;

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

    /**
     * 流程模板分页列表
     *
     * @param dto 查询条件（分页参数 + 系统/模板名称检索）
     * @return 分页模板列表
     */
    @Override
    public Page<ProcessTemplatePageVo> listPage(QueryProcessTemplatePageDTO dto) {
        return processTemplateMapper.listPage(dto);
    }

    /**
     * 流程模板详情
     * 返回模板的节点配置，节点按 sequence 升序
     *
     * @param dto 查询条件（模板ID）
     * @return 模板节点配置列表
     */
    @Override
    public List<ProcessNodeVo> templateDetail(QueryProcessTemplateDetailDTO dto) {
        BProcessTemplate template = processTemplateMapper.selectById(dto.getTemplateId());
        if (ObjectUtil.isNull(template)) {
            throw new InvalidParamException("流程模板不存在");
        }
        return   processTemplateMapper.getTemplateConfigById(dto.getTemplateId(), null);
    }

    /**
     * 新增流程模板
     *
     * @param dto 模板参数（含初始节点配置）
     * @return 新增模板ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveTemplate(SaveProcessTemplateDTO dto) {
        // 同一系统下模板名称唯一
        BProcessTemplate template = new BProcessTemplate();
        template.setSystemId(dto.getSystemId());
        template.setSystemName(dto.getSystemName());
        template.setName(dto.getName());
        template.setType(dto.getType());
        template.setSubType(dto.getSubType());
        template.setCardId(dto.getCardId());
        template.setCardData(dto.getCardData());
        template.setDescription(dto.getDescription());
        processTemplateMapper.insert(template);
        // 保存初始节点配置
        saveNodes(template.getId(), dto.getNodes());
        return template.getId();
    }

    /**
     * 保存流程模板详情
     * 模板基本信息按提交内容更新，节点配置按全量覆盖方式保存
     *
     * @param dto 模板详情参数（含节点配置）
     * @return 是否保存成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean saveTemplateDetail(SaveProcessTemplateDetailDTO dto) {
        BProcessTemplate template = processTemplateMapper.selectById(dto.getTemplateId());
        if (ObjectUtil.isNull(template)) {
            throw new InvalidParamException("流程模板不存在");
        }
        // 保存节点配置
        saveNodes(dto.getTemplateId(), dto.getNodes());
        return Boolean.TRUE;
    }


    /**
     * 保存模板节点配置（按提交内容全量覆盖）
     * 有节点ID的更新，无节点ID的新增，库中存在但未提交的删除
     *
     * @param templateId 模板ID
     * @param nodeDtos   节点配置列表
     */
    private void saveNodes(Long templateId, List<ProcessTemplateNodeDTO> nodeDtos) {
        if (ObjectUtil.isNull(nodeDtos)) {
            // 未传节点配置时不改动节点
            return;
        }
        // 校验节点序号不重复
        Set<Integer> sequenceSet = new HashSet<>();
        for (ProcessTemplateNodeDTO nodeDto : nodeDtos) {
            if (!sequenceSet.add(nodeDto.getSequence())) {
                throw new InvalidParamException("节点序号重复");
            }
        }
        List<RProcessNodeTemplate> dbNodes = processNodeTemplateService.lambdaQuery()
                .eq(RProcessNodeTemplate::getTemplateId, templateId).list();
        Map<Long, RProcessNodeTemplate> dbNodeMap = dbNodes.stream()
                .collect(Collectors.toMap(RProcessNodeTemplate::getId, Function.identity()));
        // 校验提交的节点归属，防止跨模板篡改
        List<ProcessTemplateNodeDTO> submitNodes = nodeDtos.stream()
                .filter(node -> ObjectUtil.isNotNull(node.getId())).toList();
        submitNodes.forEach(node -> {
            if (!dbNodeMap.containsKey(node.getId())) {
                throw new InvalidParamException("节点数据异常");
            }
        });
        // 删除库中存在但本次未提交的节点
        List<Long> submitIds = submitNodes.stream().map(ProcessTemplateNodeDTO::getId).toList();
        List<Long> deleteIds = dbNodes.stream().map(RProcessNodeTemplate::getId)
                .filter(id -> !submitIds.contains(id)).toList();
        if (CollectionUtil.isNotEmpty(deleteIds)) {
            processNodeTemplateService.removeByIds(deleteIds);
        }
        // 新增/更新节点
        List<RProcessNodeTemplate> saveList = new ArrayList<>();
        for (ProcessTemplateNodeDTO nodeDto : nodeDtos) {
            RProcessNodeTemplate entity = ObjectUtil.isNotNull(nodeDto.getId())
                    ? dbNodeMap.get(nodeDto.getId()) : new RProcessNodeTemplate();
            entity.setTemplateId(templateId);
            entity.setNodeName(nodeDto.getNodeName());
            entity.setNodeType(nodeDto.getNodeType());
            entity.setApplyType(nodeDto.getApplyType());
            entity.setSequence(nodeDto.getSequence());
            entity.setRequired(nodeDto.getRequired());
            entity.setUserIds(CollectionUtil.isEmpty(nodeDto.getUserIds())
                    ? null : JacksonUtil.toJsonString(nodeDto.getUserIds()));
            entity.setConfirmInfo(nodeDto.getConfirmInfo());
            entity.setApplyKey(nodeDto.getApplyKey());
            entity.setAutoApply(nodeDto.getAutoApply());
            entity.setGroupKey(nodeDto.getGroupKey());
            saveList.add(entity);
        }
        if (CollectionUtil.isNotEmpty(saveList)) {
            processNodeTemplateService.saveOrUpdateBatch(saveList);
        }
    }

}
