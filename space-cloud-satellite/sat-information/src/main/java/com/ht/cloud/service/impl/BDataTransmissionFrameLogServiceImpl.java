package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BDataTransmissionFrameLogMapper;
import com.ht.cloud.model.entity.BDataTransmissionFrameLog;
import com.ht.cloud.model.vo.DataTransFrameLog;
import com.ht.cloud.service.IBDataTransmissionFrameLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2021-11-12
 */
@Service
public class BDataTransmissionFrameLogServiceImpl extends ServiceImpl<BDataTransmissionFrameLogMapper, BDataTransmissionFrameLog> implements IBDataTransmissionFrameLogService {

    @Autowired
    private BDataTransmissionFrameLogMapper dataTransmissionFrameLogMapper;

    @Override
    public List<DataTransFrameLog> queryFrameLogSummary(Long dataTransmissionId, String codeList) {
        return dataTransmissionFrameLogMapper.queryFrameLogSummary(dataTransmissionId, codeList);
    }

    @Override
    public List<BDataTransmissionFrameLog> queryErrorLogs(Long dataTransmissionId, String code, String filePath, int size) {
        return dataTransmissionFrameLogMapper.queryErrorLogs(dataTransmissionId, code, filePath, size);
    }

}
