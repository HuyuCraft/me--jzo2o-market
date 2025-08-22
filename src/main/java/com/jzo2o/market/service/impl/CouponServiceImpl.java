package com.jzo2o.market.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.jzo2o.api.market.dto.request.CouponUseReqDTO;
import com.jzo2o.api.market.dto.response.AvailableCouponsResDTO;
import com.jzo2o.api.market.dto.response.CouponUseResDTO;
import com.jzo2o.common.expcetions.BadRequestException;
import com.jzo2o.common.expcetions.ForbiddenOperationException;
import com.jzo2o.common.model.PageResult;
import com.jzo2o.common.utils.IdUtils;
import com.jzo2o.common.utils.UserContext;
import com.jzo2o.market.enums.ActivityTypeEnum;
import com.jzo2o.market.enums.CouponStatusEnum;
import com.jzo2o.market.mapper.CouponMapper;
import com.jzo2o.market.model.domain.Coupon;
import com.jzo2o.market.model.domain.CouponWriteOff;
import com.jzo2o.market.model.dto.request.CouponOperationPageQueryReqDTO;
import com.jzo2o.market.model.dto.response.CouponInfoResDTO;
import com.jzo2o.market.service.IActivityService;
import com.jzo2o.market.service.ICouponService;
import com.jzo2o.market.service.ICouponUseBackService;
import com.jzo2o.market.service.ICouponWriteOffService;
import com.jzo2o.mysql.utils.PageUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author itcast
 * @since 2023-09-16
 */
@Service
@Slf4j
public class CouponServiceImpl extends ServiceImpl<CouponMapper, Coupon> implements ICouponService {

    @Resource(name = "seizeCouponScript")
    private DefaultRedisScript<String> seizeCouponScript;

    @Resource
    private RedisTemplate redisTemplate;

    @Resource
    private IActivityService activityService;

    @Resource
    private ICouponUseBackService couponUseBackService;

    @Resource
    private ICouponWriteOffService couponWriteOffService;


    @Override
    public PageResult pageQuery(CouponOperationPageQueryReqDTO reqDTO) {
        reqDTO.setOrderBy1("update_time");
        reqDTO.setIsAsc1( false);
        Page<Coupon> page = PageUtils.parsePageQuery(reqDTO, Coupon.class);
        Page<Coupon> pageQuery = lambdaQuery()
                .eq(Coupon::getActivityId , reqDTO.getActivityId())
                .page( page);
        return PageUtils.toPage(pageQuery, CouponInfoResDTO.class);
    }

    /**
     * 获取我的优惠券
     * @param status
     * @param lastId
     * @return
     */
    @Override
    public List<CouponInfoResDTO> myCouponByStatus(Integer status, Long lastId) {
        // 1.校验
        if (status > 3 || status < 1) {
            throw new BadRequestException("请求状态不存在");
        }
        //获取当前用户
        Long userId = UserContext.currentUserId();
        //查询我的优惠券
        List<Coupon> coupons = lambdaQuery()
                .eq(Coupon::getUserId , userId)
                .eq(Coupon::getStatus , status)
                .lt(lastId != null,Coupon::getId , lastId)
                .orderByDesc(Coupon::getId)
                .last("limit 10")
                .list();
        if (coupons.isEmpty()){
            return Collections.emptyList();
        }
        //转换
        List<CouponInfoResDTO> mycoupons = coupons.stream().map(coupon ->
            BeanUtil.copyProperties(coupon, CouponInfoResDTO.class)
        ).collect(Collectors.toList());
        return mycoupons;
    }

    /**
     * 获取可用优惠券
     * @param totalAmount
     * @return
     */
    @Override
    public List<AvailableCouponsResDTO> getAvailable(Long userId, BigDecimal totalAmount) {
        if (userId ==  null){
            throw new ForbiddenOperationException("请登录");
        }
        if (totalAmount == null){
            throw new ForbiddenOperationException("金额异常");
        }
        List<Coupon> coupons = lambdaQuery()
                .eq(Coupon::getUserId , userId)
                .gt(Coupon::getValidityTime, LocalDateTime.now())
                .eq(Coupon::getStatus, CouponStatusEnum.NO_USE.getStatus())
                .le(Coupon::getAmountCondition, totalAmount)
                .list();
        if (coupons.isEmpty()){
            return Collections.emptyList();
        }
        List<AvailableCouponsResDTO> availableCoupons = coupons.stream()
                .peek(coupon -> {
                    extracted(totalAmount, coupon);
                })
                .filter(coupon -> {
                    // 保留：不是金额满减型，或者虽然是金额满减型但折扣金额 < 总金额
                    if (coupon.getType() == ActivityTypeEnum.AMOUNT_DISCOUNT.getType()) {
                        return coupon.getDiscountAmount().compareTo(totalAmount) <= 0;
                    }
                    return true; // 其他类型直接保留
                })
                .map(coupon -> BeanUtil.copyProperties(coupon, AvailableCouponsResDTO.class))
                //排序 根据优惠金额从大到小
                .sorted(Comparator.comparing(AvailableCouponsResDTO::getDiscountAmount).reversed())
                .collect(Collectors.toList());

        return availableCoupons;
    }

    private static void extracted(BigDecimal totalAmount, Coupon coupon) {
        if (coupon.getType() == ActivityTypeEnum.AMOUNT_DISCOUNT.getType()
        && coupon.getDiscountAmount().compareTo(totalAmount) >= 0){
            //减去0.01
            coupon.setDiscountAmount(totalAmount.subtract(BigDecimal.valueOf(0.01)));
        }
        if (coupon.getType() == ActivityTypeEnum.RATE_DISCOUNT.getType() && coupon.getDiscountRate()!= null){
            BigDecimal rate = new BigDecimal(coupon.getDiscountRate()).divide(new BigDecimal("100"), 2 ,RoundingMode.HALF_UP);
            BigDecimal Amount = totalAmount.multiply(rate).setScale(2, RoundingMode.HALF_UP);
            coupon.setDiscountAmount(totalAmount.subtract(Amount));
        }
    }

    /**
     * 使用优惠券
     * @param couponUseReqDTO
     * @return
     */
    @Override
    @Transactional
    public CouponUseResDTO use(CouponUseReqDTO couponUseReqDTO) {
        //参数校验
        if (couponUseReqDTO == null || couponUseReqDTO.getId() == null){
            throw new ForbiddenOperationException("请选择优惠券");
            }
        if (couponUseReqDTO.getTotalAmount() == null|| couponUseReqDTO.getOrdersId() == null){
            throw new ForbiddenOperationException("订单异常");
        }
        //获取优惠券
        Coupon coupon = getById(couponUseReqDTO.getId());
        //优惠券不存在
        if (coupon == null){
            throw new ForbiddenOperationException("优惠券不存在");
        }
        //优惠券已失效
        if (coupon.getValidityTime().isBefore(LocalDateTime.now())){
            throw new ForbiddenOperationException("优惠券已失效");
        }
        //优惠券已使用
        if (coupon.getStatus() != CouponStatusEnum.NO_USE.getStatus()){
            throw new ForbiddenOperationException("优惠券已使用");
        }
        //优惠券金额不满足条件
        if (coupon.getAmountCondition().compareTo(couponUseReqDTO.getTotalAmount()) > 0){
            throw new ForbiddenOperationException("金额不满足条件");
        }
        //根据优惠券id标记优惠券表中该优惠券已使用、使用时间、订单id
        boolean update = lambdaUpdate().eq(Coupon::getId, coupon.getId())
                .set(Coupon::getStatus, CouponStatusEnum.USED.getStatus())
                .set(Coupon::getUseTime, LocalDateTime.now())
                .set(Coupon::getOrdersId, couponUseReqDTO.getOrdersId())
                .update();
        if (!update){
            throw new ForbiddenOperationException("优惠券使用失败");
        }
        //保存优惠券使用记录
        CouponWriteOff couponWriteOff = CouponWriteOff.builder()
                .id(IdUtils.getSnowflakeNextId())
                .couponId(coupon.getId())
                .userId(coupon.getUserId())
                .ordersId(couponUseReqDTO.getOrdersId())
                .activityId(coupon.getActivityId())
                .writeOffTime(LocalDateTime.now())
                .writeOffManPhone(coupon.getUserPhone())
                .writeOffManName(coupon.getName())
                .build();
        boolean save = couponWriteOffService.save(couponWriteOff);
        //保存失败
        if (!save){
            throw new ForbiddenOperationException("优惠券使用记录保存失败");
        }
        CouponUseResDTO couponUseResDTO = new CouponUseResDTO();
        //金额满减型
        /*if (coupon.getType() == ActivityTypeEnum.AMOUNT_DISCOUNT.getType() && coupon.getDiscountAmount() != null){
            if (coupon.getDiscountAmount().compareTo(couponUseReqDTO.getTotalAmount()) >= 0){
                coupon.setDiscountAmount(couponUseReqDTO.getTotalAmount().subtract(BigDecimal.valueOf(0.01)));
            }
            couponUseResDTO.setDiscountAmount(coupon.getDiscountAmount());
        }
        //优惠券折扣
        if (coupon.getType() == ActivityTypeEnum.RATE_DISCOUNT.getType() && coupon.getDiscountRate()!= null){
            BigDecimal rate = new BigDecimal(coupon.getDiscountRate()).divide(new BigDecimal("100"), 2 ,RoundingMode.HALF_UP);
            BigDecimal Amount = couponUseReqDTO.getTotalAmount().multiply(rate).setScale(2, RoundingMode.HALF_UP);
            couponUseResDTO.setDiscountAmount(couponUseReqDTO.getTotalAmount().subtract(Amount));
        }*/
        extracted(couponUseReqDTO.getTotalAmount(), coupon);
        couponUseResDTO.setDiscountAmount(coupon.getDiscountAmount());

        return couponUseResDTO;
    }


}
