package com.wfms.service.impl;

import com.wfms.entity.BDingAttendanceException;
import com.wfms.dao.mapper.BDingAttendanceExceptionMapper;
import com.wfms.service.IBDingAttendanceExceptionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 钉钉考勤异常记录表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-02-05
 */
@Service
public class BDingAttendanceExceptionServiceImpl extends ServiceImpl<BDingAttendanceExceptionMapper, BDingAttendanceException> implements IBDingAttendanceExceptionService {

}
