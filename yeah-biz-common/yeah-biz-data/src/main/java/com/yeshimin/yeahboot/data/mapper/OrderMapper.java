package com.yeshimin.yeahboot.data.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface OrderMapper extends BaseMapper<OrderEntity> {

    /**
     * 更新订单状态
     */
    int updateOrderStatus(@Param("id") Long id,
                          @Param("statusFrom") String statusFrom,
                          @Param("statusTo") String statusTo);

    /**
     * 更新退款状态
     */
    int updateRefundStatus(@Param("id") Long id,
                           @Param("statusFrom") String statusFrom,
                           @Param("statusTo") String statusTo);

    /**
     * 按收货时间游标查询可尝试发放成长值的到期订单。
     */
    List<OrderEntity> selectGrowthReleaseCandidates(
            @Param("releaseBefore") LocalDateTime releaseBefore,
            @Param("afterReceiveTime") LocalDateTime afterReceiveTime,
            @Param("afterId") Long afterId,
            @Param("limit") int limit,
            @Param("completedStatus") String completedStatus,
            @Param("refundStatus") String refundStatus,
            @Param("noRefundStatus") String noRefundStatus,
            @Param("rejectedRefundStatus") String rejectedRefundStatus,
            @Param("growthBizType") String growthBizType);
}
