package com.ht.cloud.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.rag.QueryRagDatasetDTO;
import com.ht.cloud.model.dto.rag.SaveRagDatasetDTO;
import com.ht.cloud.model.vo.rag.BRagDatasetPageVo;
import com.ht.cloud.service.IBRagDatasetService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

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
}
