package com.ht.cloud.controller;


import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.forest.ragflow.client.DatasetManagementClient;
import com.ht.cloud.forest.ragflow.model.DatasetManagementResponse;
import com.ht.cloud.model.dto.rag.QueryRagDatasetDTO;
import com.ht.cloud.model.dto.rag.QueryRagUserViewDatasetDTO;
import com.ht.cloud.model.dto.rag.SaveRagDatasetDTO;
import com.ht.cloud.model.entity.BRagDataset;
import com.ht.cloud.model.vo.rag.BRagDatasetPageVo;
import com.ht.cloud.service.IBRagDatasetService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 知识库数据集管理控制器
 * @author Claude
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "知识库数据集管理控制器", satellite = false)
@RequestMapping("/ragDataset")
public class RagDatasetController {

    @Autowired
    private IBRagDatasetService ragDatasetService;

    @Autowired
    private DatasetManagementClient datasetManagementClient;

    /**
     * 数据集新增编辑
     */
    @SatPermission(apiDesc = "数据集新增编辑", satellite = false)
    @PostMapping("/save")
    public CommonResponse<?> save(@RequestBody @Valid SaveRagDatasetDTO saveRagDatasetDTO) {
        return ragDatasetService.save(saveRagDatasetDTO);
    }

    /**
     * 删除知识库
     */
    @SatPermission(apiDesc = "删除知识库", satellite = false)
    @PostMapping("/delete")
    public CommonResponse<?> delete(@RequestBody List<Long> id) {
        return ragDatasetService.deleteData(id);
    }

    /**
     * 列表
     * @param queryRagDatasetDTO
     * @return CommonResponse<Page<BRagDatasetPageVo>>
     */
    @SatPermission(apiDesc = "列表", satellite = false)
    @PostMapping("/listPage")
    public CommonResponse<Page<BRagDatasetPageVo>> listPage(@RequestBody QueryRagDatasetDTO queryRagDatasetDTO) {
        return ragDatasetService.listPage(queryRagDatasetDTO);
    }

    /**
     * 获取可用的知识库列表
     * 过滤掉chunk_count和document_count小于等于0的数据集
     *
     * @param keywords 关键词搜索
     * @param page 页码
     * @param pageSize 每页大小
     * @return 可用的知识库列表
     */
    @SatPermission(apiDesc = "获取可用的知识库列表", satellite = false)
    @PostMapping("/listAvailableDatasets")
    public CommonResponse<List<DatasetManagementResponse.ListDatasetsResponseData>> listAvailableDatasets(
            @RequestParam(value = "keywords", required = false) String keywords,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", required = false, defaultValue = "50") Integer pageSize) {
        try {
            // 创建查询参数Map
            Map<String, Object> queryParams = new HashMap<>();
            
            // 设置查询参数
            if (keywords != null && !keywords.isEmpty()) {
                queryParams.put("keywords", keywords);
            }
            queryParams.put("page", page);
            queryParams.put("page_size", pageSize);
            
            // 调用远程API获取数据集列表
            log.info("获取数据集列表，参数: {}", queryParams);
            DatasetManagementResponse response = datasetManagementClient.listDatasets(queryParams);
            
            // 如果获取失败，返回错误信息
            if (!response.isSuccess()) {
                log.error("获取数据集列表失败: {}", response.getMessage());
                return CommonResponse.error("获取数据集列表失败: " + response.getMessage());
            }
            
            // 从响应中获取数据集列表
            List<DatasetManagementResponse.ListDatasetsResponseData> datasets = 
                    response.getDataList(DatasetManagementResponse.ListDatasetsResponseData.class);
            
            if (datasets == null) {
                log.warn("数据集列表为空");
                return CommonResponse.success(new ArrayList<>());
            }

            List<String> datasetOutIdList = datasets.stream().map(DatasetManagementResponse.ListDatasetsResponseData::getId).collect(Collectors.toList());
            QueryRagUserViewDatasetDTO queryDto = new QueryRagUserViewDatasetDTO(SpaceFusionStpUtil.getLoginId(), datasetOutIdList);
            List<BRagDataset> ragDatasetList = ragDatasetService.userViewDatasetList(queryDto);
            if(CollectionUtil.isEmpty(ragDatasetList)){
                return CommonResponse.success(new ArrayList<>());
            }

            List<String> userCanViewDatasetOutIdList = ragDatasetList.stream().map(BRagDataset::getDatasetOutId).collect(Collectors.toList());

            // 过滤掉chunk_count和document_count小于等于0的数据集
            // 并且过滤数据库没查出来的数据，也就是没有权限看到的数据
            List<DatasetManagementResponse.ListDatasetsResponseData> filteredDatasets = datasets.stream()
                    .filter(dataset -> 
                        (dataset.getChunk_count() != null && dataset.getChunk_count() > 0) ||
                        (dataset.getDocument_count() != null && dataset.getDocument_count() > 0))
                    .filter(dataset -> userCanViewDatasetOutIdList.contains(dataset.getId()))
                    .collect(Collectors.toList());
            
            log.info("过滤前数据集数量: {}, 过滤后数据集数量: {}", datasets.size(), filteredDatasets.size());
            
            return CommonResponse.success(filteredDatasets);
        } catch (Exception e) {
            log.error("获取可用数据集列表失败", e);
            return CommonResponse.error("获取可用数据集列表失败: " + e.getMessage());
        }
    }
}
