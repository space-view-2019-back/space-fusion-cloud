package com.sf.basic.service.impl;

import com.sf.basic.model.entity.BUserInfo;
import com.sf.basic.dao.mapper.BUserInfoMapper;
import com.sf.basic.service.IBUserInfoService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 员工信息表，记录岗位、学历、职称、籍贯等信息 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-08-12
 */
@Service
public class BUserInfoServiceImpl extends ServiceImpl<BUserInfoMapper, BUserInfo> implements IBUserInfoService {

}
