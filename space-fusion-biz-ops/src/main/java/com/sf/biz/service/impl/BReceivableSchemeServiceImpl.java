package com.sf.biz.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.bo.DiffJsonData;
import com.sf.biz.model.dto.process.RemoveProcessDTO;
import com.sf.biz.model.dto.receivable.SchemeCreateDTO;
import com.sf.biz.model.dto.receivable.SchemeNodeDTO;
import com.sf.biz.model.dto.receivable.SchemeQueryDTO;
import com.sf.biz.model.dto.receivable.SchemeUpdateDTO;
import com.sf.biz.model.entity.*;
import com.sf.biz.dao.mapper.BReceivableSchemeMapper;
import com.sf.biz.model.enums.DataProcessTypeEnum;
import com.sf.biz.model.enums.DataVersionEnum;
import com.sf.biz.model.enums.OperationTypeEnum;
import com.sf.biz.model.vo.receivable.SchemeQueryVO;
import com.sf.biz.service.*;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.util.ServiceUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-10-24
 */
@Slf4j
@Service
public class BReceivableSchemeServiceImpl extends ServiceImpl<BReceivableSchemeMapper, BReceivableScheme> implements IBReceivableSchemeService {


    @Autowired
    private IRReceivableSchemeNodeService receivableSchemeNodeService;

    @Autowired
    private IBDataVersionService dataVersionService;

    @Autowired
    private IRDataProcessService dataProcessService;

    @Autowired
    private IBProjectsService projectsService;

    @Autowired
    private IBContractsService contractsService;

    @Autowired
    private IRContractsSubjectNodesService contractNodesService;

    @Autowired
    private BReceivableSchemeMapper receivableSchemeMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(SchemeCreateDTO createDTO, LoginUserInfo currentUser) {
        List<BDataVersion> versionList = new ArrayList<>();
        log.info("开始收款计划：{}，创建人：{}", createDTO.getSchemeName(), currentUser.getUsername());

        // 1. 创建合同主记录
        BReceivableScheme saveData = BeanUtil.copyProperties(createDTO, BReceivableScheme.class);
        saveData.setCreatedAt(LocalDateTime.now());
        // 设置创建人和更新人
        saveData.setCreatedBy(currentUser.getUserId());
        saveData.setRequestId(IdUtil.getSnowflakeNextId());
        saveData.resetRequestId();
        saveData.resetVersion();
        saveData.setId(IdUtil.getSnowflakeNextId());

        DiffJsonData diffJsonData = ServiceUtil.getDiffObjData(null, saveData);
        versionList.add(BDataVersion.createVersionEty(saveData.getVersionId(), saveData.getRequestId(), DataVersionEnum.RECEIVABLE_SCHEME,
                saveData.getId(), saveData, currentUser));

        this.save(saveData);
        log.info("合同主记录创建成功，合同ID：{}", saveData.getId());
        saveData.getDiffJsonData().put(saveData.getId(), diffJsonData);


        Set<Long> projectIds =  createDTO.getContractNodes().stream().map(SchemeNodeDTO::getProjectId).collect(Collectors.toSet());
        Set<Long> contractIds =   createDTO.getContractNodes().stream().map(SchemeNodeDTO::getContractId).collect(Collectors.toSet());
        Set<Long> contractNodeIds =   createDTO.getContractNodes().stream().map(SchemeNodeDTO::getContractNodeId).collect(Collectors.toSet());

        Map<Long, String> projects = projectsService.getProjects(Boolean.FALSE, projectIds);
        if(projects.size() != projectIds.size()){
            throw new InvalidParamException("项目ID异常");
        }

        Map<Long, String> contracts = contractsService.getContracts(Boolean.FALSE, contractIds);

        if(contractIds.size() != contracts.size()){
            throw new InvalidParamException("合同ID异常");
        }

        Map<Long, RContractsSubjectNodes> contractNodes = contractNodesService.getContractNodes(Boolean.FALSE, contractNodeIds);
        if(contractNodeIds.size() != contractNodes.size()){
            throw new InvalidParamException("合同节点ID异常");
        }

        createDTO.getContractNodes()
                .forEach(nodeDTO -> {
                    RReceivableSchemeNode node = nodeDTO.transEty(saveData.getId(), currentUser.getUserId(),contractNodes,contracts,projects);
                    saveData.getNodeList().add(node);

                    DiffJsonData nodeJsonData = ServiceUtil.getDiffObjData(null, node);
                    saveData.getDiffJsonData().put(node.getId(), nodeJsonData);

                    versionList.add(BDataVersion.createVersionEty(node.getVersionId(), saveData.getRequestId(), DataVersionEnum.RECEIVABLE_SCHEME_NODE,
                            node.getId(), node, currentUser));
                });

        receivableSchemeNodeService.saveBatch(saveData.getNodeList());
        log.info("合同节点创建成功，节点数量：{}", saveData.getNodeList().size());
        dataVersionService.saveBatch(versionList);

        //发起审批
/*        dataProcessService.generateCallBack(DataProcessTypeEnum.RECEIVABLE_PLAN, OperationTypeEnum.CREATE
                , currentUser, saveData.getId(), saveData.getRequestId(), saveData, saveData.getDiffJsonData()
                , getCardData(saveData), createDTO.getNodeVos());*/

        return saveData.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long updateScheme(SchemeUpdateDTO createDTO, LoginUserInfo loginInfo) {
        // 1. 校验主记录是否存在
        BReceivableScheme cacheData = validProcess(createDTO.getId());
        BReceivableScheme revenueScheme = BeanUtil.copyProperties(createDTO, BReceivableScheme.class);

        List<DiffJsonData> diffJsonDataList = new ArrayList<>();
        DiffJsonData diffJsonData = ServiceUtil.getDiffObjData(cacheData, revenueScheme);
        List<BDataVersion> versionList = new ArrayList<>();
        diffJsonDataList.add(diffJsonData);



        // 3. 查询数据库已有的所有节点
        List<RReceivableSchemeNode> dbNodes = receivableSchemeNodeService.lambdaQuery()
                .eq(RReceivableSchemeNode::getSchemeId, cacheData.getId())
                .list();
        revenueScheme.setNodeList(dbNodes);

        Map<Long, RReceivableSchemeNode> dbNodeMap = dbNodes.stream().collect(Collectors.toMap(RReceivableSchemeNode::getId, Function.identity()));

        // 4. 处理前端传来的节点: 分辨新增、更新和待删除
        List<SchemeNodeDTO> reqNodeDTOs = createDTO.getContractNodes();

        //编辑的节点
        Set<Long> reqIds = reqNodeDTOs.stream()
                .filter(n -> ObjectUtil.isNotNull(n.getId()))
                .map(SchemeNodeDTO::getId)
                .collect(Collectors.toSet());
        // 4.2 需要新增/更新的节点
        List<RReceivableSchemeNode> toSave = new ArrayList<>();
        List<RReceivableSchemeNode> toUpdate = new ArrayList<>();

        dbNodes.stream()
                .filter(x -> !reqIds.contains(x.getId()))
                .forEach(node -> {
                    node.resetVersion();
                    node.setDelFlag(DeleteFlagEnum.REMOVE);
                    DiffJsonData nodeDiffJsonData =  DiffJsonData.makeDelete();
                    diffJsonDataList.add(nodeDiffJsonData);
                    cacheData.getDiffJsonData().put(node.getId(), nodeDiffJsonData);
                    versionList.add(BDataVersion.removeVersionEntity(node.getVersionId(), cacheData.getRequestId(), DataVersionEnum.RECEIVABLE_SCHEME_NODE,
                            node.getId(), node, loginInfo));
                });

        Set<Long> projectIds =  createDTO.getContractNodes().stream().map(SchemeNodeDTO::getProjectId).collect(Collectors.toSet());
        Set<Long> contractIds =   createDTO.getContractNodes().stream().map(SchemeNodeDTO::getContractId).collect(Collectors.toSet());
        Set<Long> contractNodeIds =   createDTO.getContractNodes().stream().map(SchemeNodeDTO::getContractNodeId).collect(Collectors.toSet());

        Map<Long, String> projects = projectsService.getProjects(Boolean.FALSE, projectIds);
        if(projects.size() != projectIds.size()){
            throw new InvalidParamException("项目ID异常");
        }

        Map<Long, String> contracts = contractsService.getContracts(Boolean.FALSE, contractIds);

        if(contractIds.size() != contracts.size()){
            throw new InvalidParamException("合同ID异常");
        }

        Map<Long, RContractsSubjectNodes> contractNodes = contractNodesService.getContractNodes(Boolean.FALSE, contractNodeIds);
        if(contractNodeIds.size() != contractNodes.size()){
            throw new InvalidParamException("合同节点ID异常");
        }

        for (SchemeNodeDTO nodeDTO : reqNodeDTOs) {
            RReceivableSchemeNode node = nodeDTO.transEty(cacheData.getId(), loginInfo.getUserId(),contractNodes,contracts,projects);
            if (nodeDTO.getId() == null) {
                // 新增
                toSave.add(node);
                DiffJsonData nodeDiffJsonData = ServiceUtil.getDiffObjData(null, node);
                diffJsonDataList.add(nodeDiffJsonData);
                cacheData.getDiffJsonData().put(node.getId(), nodeDiffJsonData);
                versionList.add(BDataVersion.createVersionEty(node.getVersionId(), cacheData.getRequestId(), DataVersionEnum.RECEIVABLE_SCHEME_NODE,
                        node.getId(), node, loginInfo));
            } else {
                // 更新
                RReceivableSchemeNode exist = dbNodeMap.get(nodeDTO.getId());
                if (exist != null) {
                    toUpdate.add(node);
                    DiffJsonData nodeDiffJsonData = ServiceUtil.getDiffObjData(exist, node);
                    diffJsonDataList.add(nodeDiffJsonData);
                    cacheData.getDiffJsonData().put(node.getId(), nodeDiffJsonData);
                    versionList.add(BDataVersion.updateVersionEty(node.getVersionId(), cacheData.getRequestId(), DataVersionEnum.RECEIVABLE_SCHEME_NODE,
                            node.getId(), JacksonUtil.toJsonString(cacheData), nodeDiffJsonData, loginInfo));

                }
            }
        }
        diffJsonDataList.removeIf(item->ObjectUtil.equals(OperationTypeEnum.NORMAL, item.getOperationType()));
        if(CollectionUtil.isNotEmpty(diffJsonDataList)){
            throw new InvalidParamException("数据未改动过，禁止发起审批");
        }
        if (!ObjectUtil.equals(OperationTypeEnum.NORMAL, diffJsonData.getOperationType())) {
            ServiceUtil.mergeCopyProperties(createDTO,cacheData);
            cacheData.setUpdatedAt(LocalDateTime.now());
            cacheData.setUpdatedBy(loginInfo.getUserId());
            cacheData.resetRequestId();
            cacheData.resetVersion();
            this.updateById(cacheData);
            cacheData.getDiffJsonData().put(revenueScheme.getId(), diffJsonData);
            versionList.add(BDataVersion.updateVersionEty(cacheData.getVersionId(), cacheData.getRequestId(), DataVersionEnum.RECEIVABLE_SCHEME,
                    cacheData.getId(), cacheData, diffJsonData, loginInfo));
        }

        if (!toSave.isEmpty()) {
            cacheData.getNodeList().addAll(toSave);
            receivableSchemeNodeService.saveBatch(toSave);
        }
        if (!toUpdate.isEmpty()) {
            receivableSchemeNodeService.updateBatchById(toUpdate);
        }
        if (!versionList.isEmpty()) {
            dataVersionService.saveBatch(versionList);
        }
        // 5. 审批流回调（按需，如果有的话），类似 create
      /*  dataProcessService.generateCallBack(
                DataProcessTypeEnum.RECEIVABLE_PLAN,
                OperationTypeEnum.UPDATE,
                loginInfo,
                cacheData.getId(),
                cacheData.getRequestId(),
                cacheData,
                cacheData.getDiffJsonData(),
                getCardData(cacheData),
                createDTO.getNodeVos()
        );*/
        return cacheData.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeScheme(RemoveProcessDTO removeProcessDTO, LoginUserInfo loginInfo) {
        BReceivableScheme revenueScheme = validProcess(removeProcessDTO.getDataId());

        List<BDataVersion> versionList = new ArrayList<>();
        revenueScheme.getDiffJsonData().put(revenueScheme.getId(), DiffJsonData.makeDelete());
        revenueScheme.resetVersion();
        revenueScheme.resetRequestId();
        versionList.add(BDataVersion.removeVersionEntity(revenueScheme.getVersionId(), revenueScheme.getRequestId(), DataVersionEnum.RECEIVABLE_SCHEME,
                revenueScheme.getId(), revenueScheme, loginInfo));
        List<RReceivableSchemeNode> dbNodes = receivableSchemeNodeService.lambdaQuery()
                .eq(RReceivableSchemeNode::getSchemeId, revenueScheme.getId())
                .list();
        dbNodes.forEach(node -> {
            node.resetVersion();
            node.setDelFlag(DeleteFlagEnum.REMOVE);
            revenueScheme.getNodeList().add(node);
            revenueScheme.getDiffJsonData().put(node.getId(), DiffJsonData.makeDelete());
            versionList.add(BDataVersion.removeVersionEntity(node.getVersionId(), revenueScheme.getRequestId(), DataVersionEnum.RECEIVABLE_SCHEME_NODE,
                    node.getId(), node, loginInfo));
        });
        receivableSchemeNodeService.updateBatchById(revenueScheme.getNodeList());
        dataVersionService.saveBatch(versionList);

        revenueScheme.resetRequestId();
        // 5. 审批流回调（按需，如果有的话），类似 create
/*        dataProcessService.generateCallBack(
                DataProcessTypeEnum.RECEIVABLE_PLAN,
                OperationTypeEnum.DELETE,
                loginInfo,
                revenueScheme.getId(),
                revenueScheme.getRequestId(),
                revenueScheme,
                revenueScheme.getDiffJsonData(),
                getCardData(revenueScheme),
                removeProcessDTO.getNodeVos()
        );*/
        updateById(revenueScheme);
    }

    @Override
    public Page<SchemeQueryVO> listPage(SchemeQueryDTO queryDTO) {
        return receivableSchemeMapper.listPage(queryDTO);
    }

    public Map<String, String> getCardData(BReceivableScheme revenueScheme) {
        Map<String, String> cardData = new HashMap<>();
        cardData.put("scheme_name", revenueScheme.getSchemeName());
        return cardData;
    }

    public BReceivableScheme validProcess(Long dataId) {
        BReceivableScheme cacheData = this.getById(dataId);
        if (Objects.isNull(cacheData)) {
            throw new InvalidParamException("收入计划不存在");
        }
//        dataProcessService.validProcess(cacheData.getRequestId());
        return cacheData;
    }

}
