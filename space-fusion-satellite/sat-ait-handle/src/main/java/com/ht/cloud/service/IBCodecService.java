package com.ht.cloud.service;

import com.ht.cloud.model.entity.BCodec;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author wh
 * @since 2026-04-24
 */
public interface IBCodecService extends IService<BCodec> {


     void initFrameByteOffset(String sateCode);

}
