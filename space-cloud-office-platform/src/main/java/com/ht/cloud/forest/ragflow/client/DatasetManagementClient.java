package com.ht.cloud.forest.ragflow.client;

import com.dtflys.forest.annotation.*;
import com.ht.cloud.forest.ragflow.model.DatasetManagementRequest;
import com.ht.cloud.forest.ragflow.model.DatasetManagementResponse;

import java.util.List;
import java.util.Map;

/**
 * @program: space-fusion-cloud
 * @description: 管理RagFlow数据集
 * @author: Jason
 * @create: 2025-05-06
 */
@BaseRequest(
    baseURL = "${ragFlowBaseUrl}",
    headers = {
        "Content-Type: application/json",
        "Authorization: Bearer ${ragFlowApiKey}"
    }
)
public interface DatasetManagementClient {
    
    /**
     * 创建数据集
     * @param request 创建数据集请求体
     * @return 创建数据集响应
     */
    @Post("/api/v1/datasets")
    DatasetManagementResponse createDataset(@JSONBody DatasetManagementRequest.CreateDatasetRequest request);
    
    /**
     * 删除数据集
     * 
     * 使用示例:
     * DatasetManagementRequest.DeleteDatasetsRequest request = new DatasetManagementRequest.DeleteDatasetsRequest();
     * List<String> ids = Arrays.asList("datasetId1", "datasetId2");
     * request.setIds(ids);
     * DatasetManagementResponse response = client.deleteDatasets(request);
     * 
     * @param request 删除数据集请求体，包含要删除的数据集ID列表
     * @return 基础响应
     */
    @Delete("/api/v1/datasets")
    DatasetManagementResponse deleteDatasets(@JSONBody DatasetManagementRequest.DeleteDatasetsRequest request);
    
    /**
     * 更新数据集
     * 
     * 使用示例:
     * DatasetManagementRequest.UpdateDatasetRequest request = new DatasetManagementRequest.UpdateDatasetRequest();
     * request.setName("新的数据集名称");
     * request.setDescription("更新后的数据集描述");
     * DatasetManagementResponse response = client.updateDataset("datasetId", request);
     * 
     * @param datasetId 数据集ID（路径参数）
     * @param request 更新数据集请求体
     * @return 基础响应
     */
    @Put("/api/v1/datasets/{dataset_id}")
    DatasetManagementResponse updateDataset(
        @Var("dataset_id") String datasetId,
        @JSONBody DatasetManagementRequest.UpdateDatasetRequest request
    );
    
    /**
     * 查询数据集列表（带所有可选参数）
     * 
     * @param keywords 关键词，用于匹配数据集名称（可选）
     * @param page 页码，默认为1（可选）
     * @param pageSize 每页数量，默认为30（可选）
     * @param orderby 排序字段，可选值：create_time(默认)、update_time（可选）
     * @param desc 是否降序排序，默认为true（可选）
     * @param id 数据集ID筛选（可选）
     * @param name 数据集名称筛选（可选）
     * @return 数据集列表响应
     */
    @Get("/api/v1/datasets")
    DatasetManagementResponse listDatasets(
        @Query("keywords") String keywords,
        @Query("page") Integer page,
        @Query("page_size") Integer pageSize,
        @Query("orderby") String orderby,
        @Query("desc") Boolean desc,
        @Query("id") String id,
        @Query("name") String name
    );
    
    /**
     * 简化版查询数据集列表（使用Map传递可选参数）
     * 可用参数:
     * - keywords: 关键词，用于匹配数据集名称
     * - page: 页码，默认为1
     * - page_size: 每页数量，默认为30
     * - orderby: 排序字段，可选值：create_time(默认)、update_time
     * - desc: 是否降序排序，默认为true
     * - id: 数据集ID筛选
     * - name: 数据集名称筛选
     * 
     * 使用示例:
     * Map<String, Object> params = new HashMap<>();
     * params.put("page", 1);
     * params.put("page_size", 10);
     * DatasetManagementResponse response = client.listDatasets(params);
     * List<DatasetInfo> datasets = response.getDataList(ListDatasetsResponseData.class).getDatasets();
     * 
     * @param queryParams 查询参数Map
     * @return 数据集列表响应
     */
    @Get("/api/v1/datasets")
    DatasetManagementResponse listDatasets(@Query Map<String, Object> queryParams);
}


