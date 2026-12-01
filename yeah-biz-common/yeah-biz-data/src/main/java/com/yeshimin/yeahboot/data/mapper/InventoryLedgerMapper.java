package com.yeshimin.yeahboot.data.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.data.domain.dto.InventoryLedgerQueryDto;
import com.yeshimin.yeahboot.data.domain.dto.InventoryShopQueryDto;
import com.yeshimin.yeahboot.data.domain.dto.InventorySkuQueryDto;
import com.yeshimin.yeahboot.data.domain.entity.InventoryLedgerEntity;
import com.yeshimin.yeahboot.data.domain.vo.InventoryLedgerVo;
import com.yeshimin.yeahboot.data.domain.vo.InventoryShopSummaryVo;
import com.yeshimin.yeahboot.data.domain.vo.InventorySkuVo;
import com.yeshimin.yeahboot.data.domain.vo.InventoryStatsVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface InventoryLedgerMapper extends BaseMapper<InventoryLedgerEntity> {

    IPage<InventorySkuVo> querySkus(Page<InventorySkuVo> page, @Param("query") InventorySkuQueryDto query);

    InventoryStatsVo statsByShop(@Param("shopId") Long shopId);

    IPage<InventoryLedgerVo> queryLedger(Page<InventoryLedgerVo> page,
                                         @Param("query") InventoryLedgerQueryDto query);

    InventoryLedgerVo detail(@Param("id") Long id, @Param("shopId") Long shopId);

    IPage<InventoryShopSummaryVo> queryShops(Page<InventoryShopSummaryVo> page,
                                             @Param("query") InventoryShopQueryDto query);
}
