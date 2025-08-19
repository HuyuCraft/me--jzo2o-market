package com.jzo2o.market.controller.operation;

import com.jzo2o.common.model.PageResult;
import com.jzo2o.market.model.dto.request.ActivityQueryForPageReqDTO;
import com.jzo2o.market.model.dto.request.ActivitySaveReqDTO;
import com.jzo2o.market.model.dto.response.ActivityInfoResDTO;
import com.jzo2o.market.service.IActivityService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

@RestController("operationActivityController")
@RequestMapping("/operation/activity")
@Api(tags = "活动管理")
public class ActivityController {

    @Resource
    private IActivityService activityService;

    @PostMapping("/save")
    @ApiOperation("保存修改活动")
    public void saveOrUpdate(@RequestBody ActivitySaveReqDTO reqDTO) {
        activityService.saveOrUpdate(reqDTO);
    }

    @GetMapping("/page")
    @ApiOperation("分页查询活动")
    public PageResult <ActivityInfoResDTO> page(ActivityQueryForPageReqDTO reqDTO) {
         PageResult pageResult =activityService.pageQuery(reqDTO);
         return pageResult;
    }

    @GetMapping("/{id}")
    @ApiOperation("查询优惠券活动详情")
    @ApiImplicitParam(name = "id", value = "优惠券活动id", required = true, dataType = "Long")
    public ActivityInfoResDTO queryById(@PathVariable Long id) {
        //查询优惠券活动详情
        ActivityInfoResDTO activity = activityService.queryActivityDetailById(id);
        return activity;
    }

    @PostMapping("/revoke/{id}")
    @ApiOperation("撤销活动")
    @ApiImplicitParam(name = "id", value = "优惠券活动id", required = true, dataType = "Long")
    public void revoke(@PathVariable Long id) {
        activityService.revoke(id);
    }
}
