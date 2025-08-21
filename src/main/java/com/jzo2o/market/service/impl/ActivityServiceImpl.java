package com.jzo2o.market.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.jzo2o.common.expcetions.ForbiddenOperationException;
import com.jzo2o.common.model.PageResult;
import com.jzo2o.common.utils.IdUtils;
import com.jzo2o.market.enums.ActivityStatusEnum;
import com.jzo2o.market.enums.CouponStatusEnum;
import com.jzo2o.market.mapper.ActivityMapper;
import com.jzo2o.market.model.domain.Activity;
import com.jzo2o.market.model.domain.Coupon;
import com.jzo2o.market.model.dto.request.ActivityQueryForPageReqDTO;
import com.jzo2o.market.model.dto.request.ActivitySaveReqDTO;
import com.jzo2o.market.model.dto.response.ActivityInfoResDTO;
import com.jzo2o.market.service.IActivityService;
import com.jzo2o.market.service.ICouponService;
import com.jzo2o.market.service.ICouponWriteOffService;
import com.jzo2o.mysql.utils.PageHelperUtils;
import org.springframework.aop.framework.AopContext;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author itcast
 * @since 2023-09-16
 */
@Service
public class ActivityServiceImpl extends ServiceImpl<ActivityMapper, Activity> implements IActivityService {
    private static final int MILLION = 1000000;

    @Resource
    private RedisTemplate redisTemplate;

    @Resource
    private ICouponService couponService;

    @Resource
    private ICouponWriteOffService couponWriteOffService;


    /**
     * 保存修改活动
     * @param reqDTO
     */
    @Override
    public void saveOrUpdate(ActivitySaveReqDTO reqDTO) {
        reqDTO.check();
        Activity activity = BeanUtil.copyProperties(reqDTO, Activity.class);
        activity.setStatus(ActivityStatusEnum.NO_DISTRIBUTE.getStatus())
                .setStockNum(reqDTO.getTotalNum());
        // 生成活动编号
        if(reqDTO.getId() == null) {
            activity.setId(IdUtils.getSnowflakeNextId());
        }
        // 保存修改活动
        ActivityServiceImpl proxy = (ActivityServiceImpl) AopContext.currentProxy();
        proxy.saveOrUpdate(activity);
    }

    /**
     * 分页查询活动
     * @param reqDTO
     * @return
     */
    @Override
    public PageResult<ActivityInfoResDTO> pageQuery(ActivityQueryForPageReqDTO reqDTO) {
        reqDTO.setOrderBy1("update_time");
        reqDTO.setIsAsc1( false);
        /*Page<Activity> page = PageUtils.parsePageQuery(reqDTO, Activity.class);
        Page<Activity> agencyCertificationAuditPage = lambdaQuery()
                .eq(reqDTO.getStatus() != null, Activity::getStatus, reqDTO.getStatus())
                .eq(reqDTO.getId() != null, Activity::getId, reqDTO.getId())
                .eq(reqDTO.getType() != null, Activity::getType, reqDTO.getType())
                .like(StrUtil.isNotBlank(reqDTO.getName()), Activity::getName, reqDTO.getName())
                .page( page);
        return PageUtils.toPage(agencyCertificationAuditPage, Activity.class);*/
        return PageHelperUtils.selectPage(reqDTO,
                () -> baseMapper.queryActivityPage(reqDTO));
    }

    /**
     * 查询活动详情
     * @param id
     * @return
     */
    @Override
    public ActivityInfoResDTO queryActivityDetailById(Long id) {
        if (id == null){
            throw new ForbiddenOperationException("id不能为空");
        }
        return baseMapper.queryActivityById(id);
    }

    /**
     * 撤销活动
     * @param id
     */
    @Override
    public void revoke(Long id) {
        //校验参数
        if (id == null){
            throw new ForbiddenOperationException("id不能为空");
        }
        boolean update = lambdaUpdate()
                .eq(Activity::getId, id)
                .set(Activity::getStatus, ActivityStatusEnum.VOIDED.getStatus())
                .update();
        if (!update){
            throw new ForbiddenOperationException("撤销活动失败");
        }
        boolean update1 = couponService.lambdaUpdate()
                .eq(Coupon::getActivityId, id)
                .eq(Coupon::getStatus, CouponStatusEnum.NO_USE.getStatus())
                .set(Coupon::getStatus, CouponStatusEnum.INVALID.getStatus())
                .update();
        if (!update1){
            throw new ForbiddenOperationException("撤销活动失败");
        }
    }
}
