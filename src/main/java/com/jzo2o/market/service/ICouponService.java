package com.jzo2o.market.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.jzo2o.api.market.dto.request.CouponUseReqDTO;
import com.jzo2o.api.market.dto.response.AvailableCouponsResDTO;
import com.jzo2o.api.market.dto.response.CouponUseResDTO;
import com.jzo2o.common.model.PageResult;
import com.jzo2o.market.model.domain.Coupon;
import com.jzo2o.market.model.dto.request.CouponOperationPageQueryReqDTO;
import com.jzo2o.market.model.dto.response.CouponInfoResDTO;

import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author itcast
 * @since 2023-09-16
 */
public interface ICouponService extends IService<Coupon> {


    /**
     * 分页查询优惠券
     * @param reqDTO
     * @return
     */
    PageResult pageQuery(CouponOperationPageQueryReqDTO reqDTO);

    /**
     * 我的优惠券
     * @param status
     * @param lastId
     * @return
     */
    List<CouponInfoResDTO> myCouponByStatus(Integer status, Long lastId);

    /**
     * 获取可用优惠券列表
     * @param totalAmount
     * @return
     */
    List<AvailableCouponsResDTO> getAvailable(Long userId ,BigDecimal totalAmount);

    /**
     * 优惠券使用
     * @param couponUseReqDTO
     * @return
     */
    CouponUseResDTO use(CouponUseReqDTO couponUseReqDTO);
}
