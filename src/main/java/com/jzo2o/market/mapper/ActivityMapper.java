package com.jzo2o.market.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jzo2o.market.model.domain.Activity;
import com.jzo2o.market.model.dto.request.ActivityQueryForPageReqDTO;
import com.jzo2o.market.model.dto.response.ActivityInfoResDTO;

import java.util.List;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author itcast
 * @since 2023-09-16
 */
public interface ActivityMapper extends BaseMapper<Activity> {

    /**
     * 分页查询活动
     * @param reqDTO
     * @return
     */
    List<ActivityInfoResDTO> queryActivityPage(ActivityQueryForPageReqDTO reqDTO);

    /**
     * 根据id查询活动详情
     * @param id
     * @return
     */
    ActivityInfoResDTO queryActivityById(Long id);


}
