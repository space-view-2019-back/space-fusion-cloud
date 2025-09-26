package com.sf.biz.service.feign;


import com.sf.biz.model.dto.model.QueryModelSelectVO;
import com.sf.biz.model.vo.contract.ContractPlanVO;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.dto.rag.AddNewRagAssistantDTO;
import com.sf.core.model.vo.VueSelectVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;


@FeignClient("space-fusion-production-planning")
public interface SpaceFusionProductionPlanningFeignService {

    /**
     * 型号下拉列表
     * @return
     */
    @PostMapping("/model/getModelNameSelect")
    CommonResponse<List<VueSelectVO>> getModelSelect();

    @PostMapping("/assessment-plans/contractPlanList")
    CommonResponse<List<ContractPlanVO>> contractPlanList(@RequestBody QueryModelSelectVO selectVO);
}
