package com.yeshimin.yeahboot.admin.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.domain.entity.MemberLevelEntity;
import com.yeshimin.yeahboot.data.domain.entity.MemberEntity;
import com.yeshimin.yeahboot.data.domain.vo.AdminMemberVo;
import com.yeshimin.yeahboot.data.repository.MemberLevelRepo;
import com.yeshimin.yeahboot.data.repository.MemberRepo;
import com.yeshimin.yeahboot.service.MemberGrowthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminMemberService {

    private final MemberRepo memberRepo;
    private final MemberLevelRepo memberLevelRepo;
    private final MemberGrowthService memberGrowthService;

    /**
     * 分页查询会员管理列表
     */
    public IPage<AdminMemberVo> query(Page<AdminMemberVo> page, Long memberId, String keyword,
                                      Integer pointsMin, Integer pointsMax,
                                      String registerStart, String registerEnd) {
        // 会员资料与积分账户联表返回，零积分会员也应出现在平台会员管理中。
        return memberRepo.queryAdminMembers(page, memberId, keyword == null ? null : keyword.trim(),
                pointsMin, pointsMax, registerStart, registerEnd);
    }

    public List<MemberLevelEntity> levelList() {
        return memberLevelRepo.lambdaQuery().orderByAsc(MemberLevelEntity::getSort)
                .orderByAsc(MemberLevelEntity::getId).list();
    }

    public void saveLevel(MemberLevelEntity level) {
        this.validateLevel(level.getName(), level.getMinGrowth());
        level.setName(level.getName().trim());
        level.setIsEnabled(level.getIsEnabled() == null ? Boolean.TRUE : level.getIsEnabled());
        level.setSort(level.getSort() == null ? 0 : level.getSort());
        level.insert();
    }

    public void updateLevel(MemberLevelEntity level) {
        if (level.getId() == null) {
            throw new BaseException("等级ID不能为空");
        }
        MemberLevelEntity existing = memberLevelRepo.findOneById(level.getId());
        if (existing == null) {
            throw new BaseException("会员等级不存在");
        }
        String name = level.getName() == null ? existing.getName() : level.getName();
        Long minGrowth = level.getMinGrowth() == null ? existing.getMinGrowth() : level.getMinGrowth();
        this.validateLevel(name, minGrowth);
        existing.setName(name.trim());
        existing.setMinGrowth(minGrowth);
        if (level.getIsEnabled() != null) {
            existing.setIsEnabled(level.getIsEnabled());
        }
        if (level.getSort() != null) {
            existing.setSort(level.getSort());
        }
        if (level.getRemark() != null) {
            existing.setRemark(level.getRemark());
        }
        existing.updateById();
    }

    public void deleteLevel(Long id) {
        MemberLevelEntity level = memberLevelRepo.findOneById(id);
        if (level == null) {
            throw new BaseException("会员等级不存在");
        }
        if (memberRepo.lambdaQuery().eq(MemberEntity::getLevelId, id).count() > 0) {
            throw new BaseException("该等级已有会员，不能删除");
        }
        level.deleteById();
    }

    public void adjustGrowth(Long memberId, Long changeGrowth, String remark) {
        memberGrowthService.manualAdjust(memberId, changeGrowth, remark);
    }

    private void validateLevel(String name, Long minGrowth) {
        if (name == null || name.trim().isEmpty()) {
            throw new BaseException("等级名称不能为空");
        }
        if (name.trim().length() > 32) {
            throw new BaseException("等级名称不能超过32个字符");
        }
        if (minGrowth == null || minGrowth < 0) {
            throw new BaseException("最低成长值不能小于0");
        }
    }
}
