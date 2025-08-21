package com.jzo2o.market.handler;

import com.jzo2o.market.enums.ActivityStatusEnum;
import com.jzo2o.market.enums.CouponStatusEnum;
import com.jzo2o.market.model.domain.Activity;
import com.jzo2o.market.model.domain.Coupon;
import com.jzo2o.market.service.IActivityService;
import com.jzo2o.market.service.ICouponService;
import com.jzo2o.redis.sync.SyncManager;
import com.xxl.job.core.handler.annotation.XxlJob;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDateTime;

@Component
public class XxlJobHandler {

    @Resource
    private SyncManager syncManager;

    @Resource
    private IActivityService activityService;

    @Resource
    private ICouponService couponService;

    @Resource
    private IssuedCouponHandlerJob issuedCouponHandlerJob;

    /**
     * 活动状态修改，
     * 1.活动进行中状态修改
     * 2.活动已失效状态修改
     * 1分钟一次
     */
    @XxlJob("updateActivityStatus")
    public void updateActivitySatus(){
        activityService.lambdaUpdate()
                .eq(Activity::getStatus, ActivityStatusEnum.NO_DISTRIBUTE.getStatus())
                .lt(Activity::getDistributeStartTime, LocalDateTime.now())//优惠券已生效
                .set(Activity::getStatus, ActivityStatusEnum.DISTRIBUTING.getStatus())
                .update();
        activityService.lambdaUpdate()
                .and(w ->
                        w.eq(Activity::getStatus, ActivityStatusEnum.DISTRIBUTING.getStatus())
                        .or()
                        .eq(Activity::getStatus, ActivityStatusEnum.NO_DISTRIBUTE.getStatus()))
                .lt(Activity::getDistributeEndTime, LocalDateTime.now())//优惠券已失效
                .set(Activity::getStatus, ActivityStatusEnum.LOSE_EFFICACY.getStatus())
                .update();
    }

    /**
     * 已领取优惠券自动过期任务
     */
    @XxlJob("processExpireCoupon")
    public void processExpireCoupon() {
        couponService.lambdaUpdate()
                .eq(Coupon::getStatus, CouponStatusEnum.NO_USE.getStatus())
                .lt(Coupon::getValidityTime, LocalDateTime.now())
                .set(Coupon::getStatus, CouponStatusEnum.INVALID.getStatus())
                .update();
    }

    /**
     * 自动发放优惠券
     */
    @XxlJob("issueCouponJob")
    public void issueCouponJob() {
        issuedCouponHandlerJob.start();
    }


}
