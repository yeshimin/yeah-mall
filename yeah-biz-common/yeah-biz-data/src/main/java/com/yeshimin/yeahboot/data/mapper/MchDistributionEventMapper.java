package com.yeshimin.yeahboot.data.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionEventEntity;
import org.apache.ibatis.annotations.Param;

public interface MchDistributionEventMapper extends BaseMapper<MchDistributionEventEntity> {

    /**
     * 幂等写入漏斗事件，重复业务键由数据库唯一索引忽略。
     */
    int insertIgnore(@Param("event") MchDistributionEventEntity event);
}
