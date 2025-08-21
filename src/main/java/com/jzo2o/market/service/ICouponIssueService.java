package com.jzo2o.market.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.jzo2o.market.model.domain.CouponIssue;
import com.jzo2o.market.model.dto.request.CouponIssueReqDTO;

import java.util.List;

/**
 * <p>
 * 优惠券核销表 服务类
 * </p>
 *
 * @author itcast
 * @since 2023-09-22
 */
public interface ICouponIssueService extends IService<CouponIssue> {

    /**
     * 提交待发放优惠券数据
     * @param couponIssueReqDTO
     * @return
     */
    List<CouponIssue> save(CouponIssueReqDTO couponIssueReqDTO);

    /**
     * 立即发放优惠券
     * @param couponIssueReqDTO
     * @return
     */
    List<CouponIssue> issue(CouponIssueReqDTO couponIssueReqDTO);

    /**
     * 自动发放优惠券
     */
    void autoIssue(Long activityId);
}
