package com.jzo2o.market.service;

import com.jzo2o.api.market.dto.request.CouponUseBackReqDTO;
import com.jzo2o.api.market.dto.request.CouponUseReqDTO;
import com.jzo2o.api.market.dto.response.CouponUseResDTO;
import com.jzo2o.common.constants.UserType;
import com.jzo2o.common.model.CurrentUserInfo;
import com.jzo2o.common.model.PageResult;
import com.jzo2o.common.utils.JsonUtils;
import com.jzo2o.common.utils.UserContext;
import com.jzo2o.market.model.dto.request.CouponOperationPageQueryReqDTO;
import com.jzo2o.market.model.dto.request.SeizeCouponReqDTO;
import com.jzo2o.market.model.dto.response.CouponInfoResDTO;
import com.jzo2o.redis.model.SyncMessage;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@SpringBootTest
@Slf4j
public class ICouponServiceTest {

    @Resource
    private ICouponService couponService;

    @Resource(name = "redisTemplate")
    RedisTemplate redisTemplate;

    @Resource(name = "seizeCouponScript")
    private DefaultRedisScript<String> seizeCouponScript;

    @BeforeEach
    void setUp() {
        CurrentUserInfo currentUserInfo = new CurrentUserInfo(1695339358949949440L, null, null, UserType.C_USER);
        UserContext.set(currentUserInfo);
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void batchGet() {
        int index = 6;
        String hashKey = String.format("QUEUE:COUPON:SEIZE:SYNC:{%s}",index);
        Cursor<Map.Entry<String, Object>> cursor = null;
        // 通过scan从redis hash数据中批量获取数据，获取完数据需要手动关闭游标
        ScanOptions scanOptions = ScanOptions.scanOptions()
                .count(10)
                .build();
        try {
            // sscan获取数据
            cursor = redisTemplate.opsForHash().scan(hashKey, scanOptions);
            // 遍历数据转换成SyncMessage列表
            List<SyncMessage<Object>> collect = cursor.stream()
                    .map(entry -> SyncMessage
                            .builder()
                            .key(entry.getKey().toString())
                            .value(entry.getValue())
                            .build())
                    .collect(Collectors.toList());
            log.info("获取{}数据{}条", hashKey,collect.size());
            collect.stream().forEach(System.out::println);
        }catch (Exception e){
            log.error("同步处理异常，e:", e);
            throw new RuntimeException(e);
        } finally {
            // 关闭游标
            if (cursor != null) {
                cursor.close();
            }
        }
    }
    @Test
    void queryForPageOfOperation() {
        CouponOperationPageQueryReqDTO couponOperationPageQueryReqDTO = new CouponOperationPageQueryReqDTO();
        couponOperationPageQueryReqDTO.setActivityId(1703941732871819264L);
        PageResult<CouponInfoResDTO> couponInfoResDTOPageResult = couponService.queryForPageOfOperation(couponOperationPageQueryReqDTO);
        log.info("couponInfoResDTOPageResult:{}", JsonUtils.toJsonStr(couponInfoResDTOPageResult));
    }

    @Test
    void queryForList() {
        List<CouponInfoResDTO> couponInfoResDTOS = couponService.queryForList(null, UserContext.currentUserId(), 1);
        log.info("couponInfoResDTOS : {}", couponInfoResDTOS);
    }

    @Test
    void seizeCoupon() {
        SeizeCouponReqDTO seizeCouponReqDTO = new SeizeCouponReqDTO();
        seizeCouponReqDTO.setId(1705048030539472896L);
        couponService.seizeCoupon(seizeCouponReqDTO);
    }

    @Test
    void test_seizeCouponScriptLua() {

    }

    @Test
    void getAvailable() {
//        List<AvailableCouponsResDTO> available = couponService.getAvailable(new BigDecimal(100));
//        log.info("available:{}", JsonUtils.toJsonStr(available));
    }

    @Test
    void use() {
        CouponUseReqDTO couponUseReqDTO = new CouponUseReqDTO();
        couponUseReqDTO.setId(1703980760572669952L);
        couponUseReqDTO.setOrdersId(123456L);
        couponUseReqDTO.setTotalAmount(new BigDecimal(100));
        CouponUseResDTO use = couponService.use(couponUseReqDTO);
        log.info("use : {}", use);
    }

    @Test
    void useBack() {
        CouponUseBackReqDTO couponUseBackReqDTO = new CouponUseBackReqDTO();
        couponUseBackReqDTO.setId(1703980760572669952L);
        couponUseBackReqDTO.setOrdersId(123456L);
        couponService.useBack(couponUseBackReqDTO);
    }
}