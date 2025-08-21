package com.jzo2o.market.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.jzo2o.api.market.dto.request.CouponUseBackReqDTO;
import com.jzo2o.common.expcetions.ForbiddenOperationException;
import com.jzo2o.common.utils.IdUtils;
import com.jzo2o.market.enums.CouponStatusEnum;
import com.jzo2o.market.mapper.CouponUseBackMapper;
import com.jzo2o.market.model.domain.Coupon;
import com.jzo2o.market.model.domain.CouponUseBack;
import com.jzo2o.market.model.domain.CouponWriteOff;
import com.jzo2o.market.service.ICouponService;
import com.jzo2o.market.service.ICouponUseBackService;
import com.jzo2o.market.service.ICouponWriteOffService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;

/**
 * <p>
 * 优惠券使用回退记录 服务实现类
 * </p>
 *
 * @author itcast
 * @since 2023-09-18
 */
@Service
public class CouponUseBackServiceImpl extends ServiceImpl<CouponUseBackMapper, CouponUseBack> implements ICouponUseBackService {

    @Resource
    private ICouponWriteOffService couponWriteOffService;
    @Resource
    private ICouponService couponService;

    /**
     * 优惠券使用退回
     * @param couponUseBackReqDTO
     */
    @Override
    @Transactional
    public void useBack(CouponUseBackReqDTO couponUseBackReqDTO) {
        // 参数校验
        if (couponUseBackReqDTO == null|| couponUseBackReqDTO.getId() == null||
        couponUseBackReqDTO.getUserId() == null|| couponUseBackReqDTO.getOrdersId() == null){
            throw new ForbiddenOperationException("参数异常");
        }
        // 查询优惠券核销记录
        CouponWriteOff writeOff = couponWriteOffService.lambdaQuery()
                .eq(CouponWriteOff::getOrdersId, couponUseBackReqDTO.getOrdersId())
                .eq(CouponWriteOff::getUserId, couponUseBackReqDTO.getUserId())
                .eq(CouponWriteOff::getCouponId, couponUseBackReqDTO.getId())
                .one();
        // 保存优惠券使用退回记录
        CouponUseBack couponUseBack = new CouponUseBack()
                .setId(IdUtils.getSnowflakeNextId())
                .setCouponId(couponUseBackReqDTO.getId())
                .setUserId(couponUseBackReqDTO.getUserId())
                .setUseBackTime(LocalDateTime.now())
                .setWriteOffTime(writeOff.getWriteOffTime());
        save(couponUseBack);
        //获取优惠券
        Coupon coupon = couponService.getById(couponUseBackReqDTO.getId());
        if (coupon == null){
            throw new ForbiddenOperationException("优惠券不存在");
        }
        //优惠券已失效
        if (coupon.getValidityTime().isBefore(LocalDateTime.now())){
            boolean update = couponService.lambdaUpdate()
                    .eq(Coupon::getId, couponUseBackReqDTO.getId())
                    .set(Coupon::getStatus, CouponStatusEnum.VOIDED.getStatus())
                    .update();
            if (!update){
                throw new ForbiddenOperationException("更新优惠卷失败");
            }
        }
        //优惠券设置未使用
        if (coupon.getValidityTime().isAfter(LocalDateTime.now())){
            boolean update = couponService.lambdaUpdate()
                    .eq(Coupon::getId, couponUseBackReqDTO.getId())
                    .set(Coupon::getStatus, CouponStatusEnum.NO_USE.getStatus())
                    .set(Coupon::getOrdersId, null)
                    .set(Coupon::getUseTime, null)
                    .update();
            if (!update){
                throw new ForbiddenOperationException("更新优惠卷失败");
            }
        }
        //删除核销记录
        boolean remove = couponWriteOffService.removeById(writeOff);
        if (!remove){
            throw new ForbiddenOperationException("删除核销记录失败");
        }
    }
}
