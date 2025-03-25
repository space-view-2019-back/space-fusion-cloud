package com.sf.basic.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.basic.model.entity.RProjectGroupMember;
import com.sf.core.model.vo.VueSelectVO;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-09-13
 */
public interface IRProjectGroupMemberService extends IService<RProjectGroupMember> {

    List<VueSelectVO> projectGroupMemberList(Long projectGroupId);

}
