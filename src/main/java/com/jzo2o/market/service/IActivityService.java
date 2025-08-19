package com.jzo2o.market.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.jzo2o.common.model.PageResult;
import com.jzo2o.market.model.domain.Activity;
import com.jzo2o.market.model.dto.request.ActivityQueryForPageReqDTO;
import com.jzo2o.market.model.dto.request.ActivitySaveReqDTO;
import com.jzo2o.market.model.dto.response.ActivityInfoResDTO;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author itcast
 * @since 2023-09-16
 */
public interface IActivityService extends IService<Activity> {

    /**
     * 保存或修改活动
     * @param reqDTO
     */
    void saveOrUpdate(ActivitySaveReqDTO reqDTO);

    /**
     * 分页查询活动
     * @param reqDTO
     * @return
     */
    PageResult< ActivityInfoResDTO> pageQuery(ActivityQueryForPageReqDTO reqDTO);

    /**
     * 查询活动详情
     * @param id
     * @return
     */
    ActivityInfoResDTO queryActivityDetailById(Long id);

    /**
     * 撤销活动
     * @param id
     */
    void revoke(Long id);
}
