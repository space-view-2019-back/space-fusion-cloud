package com.ht.cloud.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.forest.ragflow.client.DatasetManagementClient;
import com.ht.cloud.forest.ragflow.model.DatasetManagementRequest;
import com.ht.cloud.forest.ragflow.model.DatasetManagementResponse;
import com.ht.cloud.model.dto.rag.QueryRagDatasetDTO;
import com.ht.cloud.model.dto.rag.SaveRagDatasetDTO;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.model.entity.BRagDataset;
import com.ht.cloud.dao.mapper.BRagDatasetMapper;
import com.ht.cloud.model.entity.RMeetingJoinUser;
import com.ht.cloud.model.entity.RRagDatasetCollaborators;
import com.ht.cloud.model.entity.RRagDatasetViewers;
import com.ht.cloud.model.vo.rag.BRagDatasetPageVo;
import com.ht.cloud.service.IBRagDatasetService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IRRagDatasetCollaboratorsService;
import com.ht.cloud.service.IRRagDatasetViewersService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * <p>
 * 知识库主表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-05-12
 */
@Slf4j
@Service
public class BRagDatasetServiceImpl extends ServiceImpl<BRagDatasetMapper, BRagDataset> implements IBRagDatasetService {

    @Autowired
    private IRRagDatasetCollaboratorsService datasetCollaboratorsService;

    @Autowired
    private IRRagDatasetViewersService datasetViewersService;

    @Resource
    private DatasetManagementClient datasetManagementClient;
    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public CommonResponse<?> save(SaveRagDatasetDTO saveRagDatasetDTO) {

        // 转换必要数据
        saveRagDatasetDTO.transData();

        // 判断是创建还是更新
        boolean isCreate = Objects.isNull(saveRagDatasetDTO.getId());

        if(isCreate){
            addData(saveRagDatasetDTO);
        } else {
            updateData(saveRagDatasetDTO);
        }

        return CommonResponse.success();
    }

    @Override
    public CommonResponse<?> deleteData(List<Long> ids) {
        // 先查询外部id
        List<BRagDataset> ragDatasetList = this.lambdaQuery().in(BRagDataset::getId, ids).list();
        if(CollectionUtil.isEmpty(ragDatasetList)){
            throw new InvalidParamException("删除知识库失败，请检查参数！");
        }
        List<String> datasetOutIdList = ragDatasetList.stream().map(BRagDataset::getDatasetOutId).collect(Collectors.toList());

        boolean remove = this.lambdaUpdate().in(BRagDataset::getId, ids).remove();
        if(!remove){
            throw new InvalidParamException("删除知识库失败！");
        }
        DatasetManagementRequest.DeleteDatasetsRequest request = new DatasetManagementRequest.DeleteDatasetsRequest();
        request.setIds(datasetOutIdList);
        DatasetManagementResponse datasetManagementResponse = datasetManagementClient.deleteDatasets(request);
        if (!datasetManagementResponse.isSuccess()) {
            log.error(String.format("删除知识库失败，原因:%s", datasetManagementResponse.getMessage()));
            throw new InvalidParamException(datasetManagementResponse.getErrorDescription(datasetManagementResponse.getCode()));
        }
        return CommonResponse.success();
    }

    @Override
    public CommonResponse<Page<BRagDatasetPageVo>> listPage(QueryRagDatasetDTO queryRagDatasetDTO) {
        // 构建分页查询条件
        QueryWrapper<BRagDataset> queryWrapper = new QueryWrapper<>();

        // name不为空时添加过滤条件
        if (StrUtil.isNotBlank(queryRagDatasetDTO.getName())) {
            queryWrapper.like("name", queryRagDatasetDTO.getName());
        }

        // 执行分页查询
        Page<BRagDataset> page = this.page(queryRagDatasetDTO, queryWrapper);

        // 转换分页结果
        IPage<BRagDatasetPageVo> resultIPage = page.convert(ragDataset ->
                BeanUtil.copyProperties(ragDataset, BRagDatasetPageVo.class)
        );
        Page<BRagDatasetPageVo> resultPage = (Page<BRagDatasetPageVo>)resultIPage;
        return CommonResponse.success(resultPage);
    }

    private void updateData(SaveRagDatasetDTO saveRagDatasetDTO) {
        // 查询知识库信息
        BRagDataset ragDatasetOld = this.lambdaQuery().eq(BRagDataset::getId, saveRagDatasetDTO.getId()).one();
        //先更新数据
        BRagDataset bRagDataset = new BRagDataset();
        bRagDataset.setId(saveRagDatasetDTO.getId());
        bRagDataset.setName(saveRagDatasetDTO.getName());
        bRagDataset.setRemark(saveRagDatasetDTO.getRemark());
        bRagDataset.setUpdateUserId(SpaceFusionStpUtil.getLoginId());
        bRagDataset.setUpdateTime(LocalDateTime.now());
        boolean update = this.lambdaUpdate().eq(BRagDataset::getId, saveRagDatasetDTO.getId()).update(bRagDataset);
        if(!update){
            throw new InvalidParamException("更新数据失败");
        }

        // 先删除再添加
        datasetCollaboratorsService.lambdaUpdate().eq(RRagDatasetCollaborators::getDatasetId, saveRagDatasetDTO.getId()).remove();
        // 保存协作人
        saveCollaboratorIds(bRagDataset, saveRagDatasetDTO.getCollaboratorIdList());

        // 先删除再添加
        datasetViewersService.lambdaUpdate().eq(RRagDatasetViewers::getDatasetId, saveRagDatasetDTO.getId()).remove();
        // 保存查看人
        saveViewerIds(bRagDataset, saveRagDatasetDTO.getViewerIdList());

        DatasetManagementRequest.UpdateDatasetRequest updateDatasetRequest = new DatasetManagementRequest.UpdateDatasetRequest();
        updateDatasetRequest.setName(saveRagDatasetDTO.getName());
        updateDatasetRequest.setDescription(saveRagDatasetDTO.getRemark());
        DatasetManagementResponse datasetManagementResponse = datasetManagementClient.updateDataset(ragDatasetOld.getDatasetOutId(), updateDatasetRequest);
        if (!datasetManagementResponse.isSuccess()) {
            log.error(String.format("更新知识库失败，原因:%s", datasetManagementResponse.getMessage()));
            throw new InvalidParamException(datasetManagementResponse.getErrorDescription(datasetManagementResponse.getCode()));
        }
    }

    public void addData(SaveRagDatasetDTO saveRagDatasetDTO){

        // 先保存
        BRagDataset bRagDataset = new BRagDataset();
        bRagDataset.setName(saveRagDatasetDTO.getName());
        bRagDataset.setRemark(saveRagDatasetDTO.getRemark());
        bRagDataset.setCollaboratorIds(saveRagDatasetDTO.getCollaboratorIds());
        bRagDataset.setViewerIds(saveRagDatasetDTO.getViewerIds());
        bRagDataset.setCreateUserId(SpaceFusionStpUtil.getLoginId());
        bRagDataset.setCreateTime(LocalDateTime.now());
        bRagDataset.setFileNum(0);
        // 保存
        this.save(bRagDataset);

        // 保存协作人
        saveCollaboratorIds(bRagDataset, saveRagDatasetDTO.getCollaboratorIdList());

        // 保存查看人
        saveViewerIds(bRagDataset, saveRagDatasetDTO.getViewerIdList());

        // 再请求远程
        DatasetManagementRequest.CreateDatasetRequest createDatasetRequest = new DatasetManagementRequest.CreateDatasetRequest();
        createDatasetRequest.setName(saveRagDatasetDTO.getName());
        createDatasetRequest.setDescription(saveRagDatasetDTO.getRemark());
        createDatasetRequest.setEmbedding_model("BAAI/bge-large-zh-v1.5@BAAI");
        DatasetManagementResponse datasetManagementResponse = datasetManagementClient.createDataset(createDatasetRequest);
        if (datasetManagementResponse.isSuccess()) {
            DatasetManagementResponse.CreateDatasetResponseData datasetManagementResponseData = datasetManagementResponse.getData(DatasetManagementResponse.CreateDatasetResponseData.class);
            String datasetOutId = datasetManagementResponseData.getId();
            // 更新外部id
            this.lambdaUpdate().eq(BRagDataset::getId, bRagDataset.getId()).set(BRagDataset::getDatasetOutId, datasetOutId).update();
        } else {
            log.error(String.format("创建知识库失败，原因:%s", datasetManagementResponse.getMessage()));
            throw new InvalidParamException(datasetManagementResponse.getErrorDescription(datasetManagementResponse.getCode()));
        }
    }

    private void saveCollaboratorIds(BRagDataset bRagDataset, List<Long> collaboratorIdList) {
        if(Objects.isNull(collaboratorIdList) || collaboratorIdList.isEmpty()){
            return;
        }
        List<RRagDatasetCollaborators> collaboratorsList = collaboratorIdList.stream().map(id -> {
            RRagDatasetCollaborators datasetCollaborators = new RRagDatasetCollaborators();
            datasetCollaborators.setUserId(id);
            datasetCollaborators.setDatasetId(bRagDataset.getId());
            return datasetCollaborators;
        }).collect(Collectors.toList());
        boolean saveBatch = datasetCollaboratorsService.saveBatch(collaboratorsList);
        if(!saveBatch){
            throw new InvalidParamException("保存协作人信息失败！");
        }
    }

    private void saveViewerIds(BRagDataset bRagDataset, List<Long> viewerIdList) {
        if(Objects.isNull(viewerIdList) || viewerIdList.isEmpty()){
            return;
        }
        List<RRagDatasetViewers> datasetViewersList = viewerIdList.stream().map(id -> {
            RRagDatasetViewers datasetViewers = new RRagDatasetViewers();
            datasetViewers.setUserId(id);
            datasetViewers.setDatasetId(bRagDataset.getId());
            return datasetViewers;
        }).collect(Collectors.toList());
        boolean saveBatch = datasetViewersService.saveBatch(datasetViewersList);
        if(!saveBatch){
            throw new InvalidParamException("保存查看人信息失败！");
        }
    }
}
