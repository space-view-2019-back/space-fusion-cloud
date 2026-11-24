package com.sf.biz.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.bo.DiffJsonData;
import com.sf.biz.model.dto.process.RemoveProcessDTO;
import com.sf.biz.model.dto.revenue.SchemeCreateDTO;
import com.sf.biz.model.dto.revenue.SchemeQueryDTO;
import com.sf.biz.model.dto.revenue.SchemeUpdateDTO;
import com.sf.biz.model.entity.BDataVersion;
import com.sf.biz.model.entity.BRevenueScheme;
import com.sf.biz.dao.mapper.BRevenueSchemeMapper;
import com.sf.biz.model.entity.RRevenueSchemeNode;
import com.sf.biz.model.enums.DataProcessTypeEnum;
import com.sf.biz.model.enums.DataVersionEnum;
import com.sf.biz.model.enums.OperationTypeEnum;
import com.sf.biz.model.vo.revenue.SchemeQueryVO;
import com.sf.biz.service.IBDataVersionService;
import com.sf.biz.service.IBRevenueSchemeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.service.IRDataProcessService;
import com.sf.biz.service.IRRevenueSchemeNodeService;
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
 * 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-10-20
 */
@Slf4j
@Service
public class BRevenueSchemeServiceImpl extends ServiceImpl<BRevenueSchemeMapper, BRevenueScheme> implements IBRevenueSchemeService {

    @Autowired
    private IRRevenueSchemeNodeService revenueSchemeNodeService;

    @Autowired
    private IRDataProcessService dataProcessService;

    @Autowired
    private IBDataVersionService dataVersionService;

    @Autowired
    private BRevenueSchemeMapper revenueSchemeMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(SchemeCreateDTO createDTO, LoginUserInfo currentUser) {
        List<BDataVersion> versionList = new ArrayList<>();
        log.info("开始收入计划：{}，创建人：{}", createDTO.getSchemeName(), currentUser.getUsername());

        // 1. 创建合同主记录
        BRevenueScheme revenueScheme = BeanUtil.copyProperties(createDTO, BRevenueScheme.class);
        revenueScheme.setCreatedAt(LocalDateTime.now());
        // 设置创建人和更新人
        revenueScheme.setCreatedBy(currentUser.getUserId());
        revenueScheme.setRequestId(IdUtil.getSnowflakeNextId());
        revenueScheme.resetRequestId();
        revenueScheme.resetVersion();
        revenueScheme.setId(IdUtil.getSnowflakeNextId());

        DiffJsonData diffJsonData = ServiceUtil.getDiffObjData(null, revenueScheme);
        versionList.add(BDataVersion.createVersionEty(revenueScheme.getVersionId(), revenueScheme.getRequestId(), DataVersionEnum.REVENUE_SCHEME,
                revenueScheme.getId(), revenueScheme, currentUser));

        this.save(revenueScheme);
        log.info("合同主记录创建成功，合同ID：{}", revenueScheme.getId());
        revenueScheme.getDiffJsonData().put(revenueScheme.getId(), diffJsonData);
        createDTO.getContractNodes()
                .forEach(nodeDTO -> {
                    RRevenueSchemeNode node = nodeDTO.transEty(revenueScheme.getId(), currentUser.getUserId());
                    revenueScheme.getNodeList().add(node);

                    DiffJsonData nodeJsonData = ServiceUtil.getDiffObjData(null, node);
                    revenueScheme.getDiffJsonData().put(node.getId(), nodeJsonData);

                    versionList.add(BDataVersion.createVersionEty(node.getVersionId(), revenueScheme.getRequestId(), DataVersionEnum.REVENUE_SCHEME_NODE,
                            node.getId(), node, currentUser));
                });
        revenueSchemeNodeService.saveBatch(revenueScheme.getNodeList());
        log.info("合同节点创建成功，节点数量：{}", revenueScheme.getNodeList().size());
        dataVersionService.saveBatch(versionList);

        //发起审批
        dataProcessService.generateCallBack(DataProcessTypeEnum.REVENUE_SCHEME, OperationTypeEnum.CREATE
                , currentUser, revenueScheme.getId(), revenueScheme.getRequestId(), revenueScheme, revenueScheme.getDiffJsonData()
                , getCardData(revenueScheme), createDTO.getNodeVos());

        return revenueScheme.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long updateScheme(SchemeUpdateDTO createDTO, LoginUserInfo loginInfo) {
        // 1. 校验主记录是否存在
        BRevenueScheme cacheData = validProcess(createDTO.getId());
        BRevenueScheme revenueScheme = BeanUtil.copyProperties(createDTO, BRevenueScheme.class);
        DiffJsonData diffJsonData = ServiceUtil.getDiffObjData(cacheData, revenueScheme);
        List<BDataVersion> versionList = new ArrayList<>();
        List<DiffJsonData> diffJsonDataList = new ArrayList<>();

        // 3. 查询数据库已有的所有节点
        List<RRevenueSchemeNode> dbNodes = revenueSchemeNodeService.lambdaQuery()
                .eq(RRevenueSchemeNode::getSchemeId, cacheData.getId())
                .list();
        revenueScheme.setNodeList(dbNodes);

        Map<Long, RRevenueSchemeNode> dbNodeMap = dbNodes.stream().collect(Collectors.toMap(RRevenueSchemeNode::getId, Function.identity()));

        // 4. 处理前端传来的节点: 分辨新增、更新和待删除
        List<SchemeUpdateDTO.SchemeNodeUpdateDTO> reqNodeDTOs = createDTO.getContractNodes();

        //编辑的节点
        Set<Long> reqIds = reqNodeDTOs.stream()
                .filter(n -> ObjectUtil.isNotNull(n.getId()))
                .map(SchemeUpdateDTO.SchemeNodeUpdateDTO::getId)
                .collect(Collectors.toSet());
        // 4.2 需要新增/更新的节点
        List<RRevenueSchemeNode> toSave = new ArrayList<>();
        List<RRevenueSchemeNode> toUpdate = new ArrayList<>();

        dbNodes.stream()
                .filter(x -> !reqIds.contains(x.getId()))
                .forEach(node -> {
                    node.resetVersion();
                    DiffJsonData nodeDiffJsonData =  DiffJsonData.makeDelete();
                    diffJsonDataList.add(nodeDiffJsonData);
                    cacheData.getDiffJsonData().put(node.getId(), nodeDiffJsonData);
                    versionList.add(BDataVersion.removeVersionEntity(node.getVersionId(), cacheData.getRequestId(), DataVersionEnum.REVENUE_SCHEME_NODE,
                            node.getId(), node, loginInfo));
                });

        for (SchemeUpdateDTO.SchemeNodeUpdateDTO nodeDTO : reqNodeDTOs) {
            RRevenueSchemeNode node = nodeDTO.transEty(cacheData.getId(), loginInfo.getUserId());
            if (nodeDTO.getId() == null) {
                // 新增
                toSave.add(node);
                DiffJsonData nodeDiffJsonData = ServiceUtil.getDiffObjData(null, node);
                diffJsonDataList.add(nodeDiffJsonData);
                cacheData.getDiffJsonData().put(node.getId(), nodeDiffJsonData);
                versionList.add(BDataVersion.createVersionEty(node.getVersionId(), cacheData.getRequestId(), DataVersionEnum.REVENUE_SCHEME_NODE,
                        node.getId(), node, loginInfo));
            } else {
                // 更新
                RRevenueSchemeNode exist = dbNodeMap.get(nodeDTO.getId());
                if (exist != null) {
                    toUpdate.add(node);
                    DiffJsonData nodeDiffJsonData = ServiceUtil.getDiffObjData(exist, node);
                    diffJsonDataList.add(nodeDiffJsonData);
                    cacheData.getDiffJsonData().put(node.getId(), nodeDiffJsonData);
                    versionList.add(BDataVersion.updateVersionEty(node.getVersionId(), cacheData.getRequestId(), DataVersionEnum.REVENUE_SCHEME_NODE,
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
            versionList.add(BDataVersion.updateVersionEty(cacheData.getVersionId(), cacheData.getRequestId(), DataVersionEnum.REVENUE_SCHEME_NODE,
                    cacheData.getId(), cacheData, diffJsonData, loginInfo));
        }
        if (!toSave.isEmpty()) {
            cacheData.getNodeList().addAll(toSave);
            revenueSchemeNodeService.saveBatch(toSave);
        }
        if (!toUpdate.isEmpty()) {
            revenueSchemeNodeService.updateBatchById(toUpdate);
        }
        if (!versionList.isEmpty()) {
            dataVersionService.saveBatch(versionList);
        }
        // 5. 审批流回调（按需，如果有的话），类似 create
        dataProcessService.generateCallBack(
                DataProcessTypeEnum.REVENUE_SCHEME,
                OperationTypeEnum.UPDATE,
                loginInfo,
                cacheData.getId(),
                cacheData.getRequestId(),
                cacheData,
                cacheData.getDiffJsonData(),
                getCardData(cacheData),
                createDTO.getNodeVos()
        );
        return cacheData.getId();
    }

    @Override
    public void removeScheme(RemoveProcessDTO removeProcessDTO, LoginUserInfo loginInfo) {
        BRevenueScheme revenueScheme = validProcess(removeProcessDTO.getDataId());

        List<BDataVersion> versionList = new ArrayList<>();
        revenueScheme.getDiffJsonData().put(revenueScheme.getId(), DiffJsonData.makeDelete());
        revenueScheme.resetVersion();
        revenueScheme.resetRequestId();
        versionList.add(BDataVersion.removeVersionEntity(revenueScheme.getVersionId(), revenueScheme.getRequestId(), DataVersionEnum.REVENUE_SCHEME,
                revenueScheme.getId(), revenueScheme, loginInfo));
        List<RRevenueSchemeNode> dbNodes = revenueSchemeNodeService.lambdaQuery()
                .eq(RRevenueSchemeNode::getSchemeId, revenueScheme.getId())
                .list();
        dbNodes.forEach(node -> {
            node.resetVersion();
            node.setDelFlag(DeleteFlagEnum.REMOVE);
            revenueScheme.getNodeList().add(node);
            revenueScheme.getDiffJsonData().put(node.getId(), DiffJsonData.makeDelete());
            versionList.add(BDataVersion.removeVersionEntity(node.getVersionId(), revenueScheme.getRequestId(), DataVersionEnum.REVENUE_SCHEME_NODE,
                    node.getId(), node, loginInfo));
        });
        revenueSchemeNodeService.updateBatchById(revenueScheme.getNodeList());
        dataVersionService.saveBatch(versionList);

        revenueScheme.resetRequestId();
        // 5. 审批流回调（按需，如果有的话），类似 create
       /* dataProcessService.generateCallBack(
                DataProcessTypeEnum.REVENUE_SCHEME,
                OperationTypeEnum.DELETE,
                loginInfo,
                revenueScheme.getId(),
                revenueScheme.getRequestId(),
                revenueScheme,
                revenueScheme.getDiffJsonData(),
                getCardData(revenueScheme),
                removeProcessDTO.getNodeVos()
        );*/
    }

    @Override
    public Page<SchemeQueryVO> listPage(SchemeQueryDTO queryDTO) {
        Page<SchemeQueryVO> listPage = revenueSchemeMapper.listPage(queryDTO);
//        if (CollectionUtil.isNotEmpty(listPage.getRecords())) {
//            List<Long> queryIds = listPage.getRecords().stream().map(SchemeQueryVO::getId).toList();
//            Map<Long, List<RRevenueSchemeNode>> groupMap = revenueSchemeNodeService.lambdaQuery().in(RRevenueSchemeNode::getSchemeId, queryIds)
//                    .eq(RRevenueSchemeNode::getDelFlag, DeleteFlagEnum.NORMAL).list().stream().collect(Collectors.groupingBy(RRevenueSchemeNode::getSchemeId));
//            listPage.getRecords().forEach(item -> {
//                item.setContractNodes(groupMap.getOrDefault(item.getId(), new ArrayList<>()).stream().map(SchemeQueryVO::makeNodeVo).toList());
//            });
//        }
        return listPage;
    }

    public Map<String, String> getCardData(BRevenueScheme revenueScheme) {
        Map<String, String> cardData = new HashMap<>();
        cardData.put("scheme_name", revenueScheme.getSchemeName());
        cardData.put("scheme_date_range", String.format("%s~%s", LocalDateTimeUtil.format(revenueScheme.getSchemeStartDate(), "yyyy年MM月"), LocalDateTimeUtil.format(revenueScheme.getSchemeEndDate(), "yyyy年MM月")));
        return cardData;
    }

    public BRevenueScheme validProcess(Long dataId) {
        BRevenueScheme cacheData = this.getById(dataId);
        if (Objects.isNull(cacheData)) {
            throw new InvalidParamException("收入计划不存在");
        }
        dataProcessService.validProcess(cacheData.getRequestId());
        return cacheData;
    }

}
