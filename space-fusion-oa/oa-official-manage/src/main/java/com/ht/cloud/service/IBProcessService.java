package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.process.QueryProcessDTO;
import com.ht.cloud.model.entity.BProcess;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.vo.ProcessNodeVo;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-02-25
 */
public interface IBProcessService extends IService<BProcess> {

    Page<BProcess> listPage(@Valid QueryProcessDTO queryDto);

    void saveProcessInfo(BProcess process, Long templateId, List<ProcessNodeVo> validProcessNodeVos, Long loginId);

    CommonResponse<?> cancel(Long dataId);
}
