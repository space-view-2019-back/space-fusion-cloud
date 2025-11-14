package com.sf.quality.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.quality.dao.mapper.BWaveModelMapper;
import com.sf.quality.model.entity.BWaveModel;
import com.sf.quality.service.IBWaveModelService;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 型号主表，存储卫星等型号信息 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-10-24
 */
@Service
public class BWaveModelServiceImpl extends ServiceImpl<BWaveModelMapper, BWaveModel> implements IBWaveModelService {

}
