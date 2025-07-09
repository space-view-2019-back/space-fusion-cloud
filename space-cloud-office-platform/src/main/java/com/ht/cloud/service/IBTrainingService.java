package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.training.QueryTrainingDTO;
import com.ht.cloud.model.dto.training.SaveTrainingDTO;
import com.ht.cloud.model.entity.BTraining;
import com.baomidou.mybatisplus.extension.service.IService;
import jakarta.validation.Valid;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-26
 */
public interface IBTrainingService extends IService<BTraining> {

    void saveAssignInfo(BTraining training,Long loginId);

    void saveData(@Valid SaveTrainingDTO trainingDTO, List<Long> removeIds);

    Page<BTraining> listPage(@Valid QueryTrainingDTO queryDto);
}
