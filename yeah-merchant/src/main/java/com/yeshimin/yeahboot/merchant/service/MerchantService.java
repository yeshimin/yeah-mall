package com.yeshimin.yeahboot.merchant.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.common.service.PasswordService;
import com.yeshimin.yeahboot.data.domain.entity.MchResEntity;
import com.yeshimin.yeahboot.data.domain.entity.MerchantEntity;
import com.yeshimin.yeahboot.data.repository.MchResRepo;
import com.yeshimin.yeahboot.data.repository.MerchantRepo;
import com.yeshimin.yeahboot.merchant.domain.dto.MerchantUpdateMineDto;
import com.yeshimin.yeahboot.merchant.domain.vo.MchRoleResTreeNodeVo;
import com.yeshimin.yeahboot.merchant.domain.vo.MerchantMineVo;
import com.yeshimin.yeahboot.storage.StorageManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantService {

    private final MerchantRepo merchantRepo;
    private final MchResRepo mchResRepo;
    private final PasswordService passwordService;
    private final StorageManager storageManager;

    /**
     * 详情
     */
    public MerchantEntity detail(Long id) {
        return merchantRepo.getOneById(id);
    }

    /**
     * mine
     */
    public MerchantMineVo mine(Long userId) {
        MerchantEntity merchant = merchantRepo.getOneById(userId);

        MerchantMineVo vo = new MerchantMineVo();
        vo.setUser(merchant);
        vo.setRoles(Collections.emptyList());
        vo.setOrgs(Collections.emptyList());
        vo.setPermissions(Collections.singletonList("*:*:*"));
        return vo;
    }

    /**
     * 更新商家个人信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateMine(Long userId, MerchantUpdateMineDto dto) {
        // 检查：商家是否存在
        MerchantEntity entity = merchantRepo.findOneById(userId);
        if (entity == null) {
            throw new BaseException("商家未找到");
        }

        // 密码，需要校验原密码
        if (StrUtil.isNotBlank(dto.getOldPassword()) && StrUtil.isNotBlank(dto.getNewPassword())) {
            if (!passwordService.validatePassword(dto.getOldPassword(), entity.getLoginPassword())) {
                throw new BaseException("原密码错误");
            }
            entity.setLoginPassword(passwordService.encodePassword(dto.getNewPassword()));
        } else {
            // 置空，跳过更新
            entity.setLoginPassword(null);
        }

        // 按需更新头像
        if (dto.getAvatar() != null) {
            // 置空
            if (StrUtil.isBlank(dto.getAvatar())) {
                if (StrUtil.isNotBlank(entity.getAvatar())) {
                    storageManager.unmarkUse(entity.getAvatar());
                }
                entity.setAvatar("");
            }
            // 更新
            else {
                // 将旧的标记为未使用以待自动清理
                storageManager.unmarkUse(entity.getAvatar());

                entity.setAvatar(dto.getAvatar());
                storageManager.markUse(dto.getAvatar());
            }
        }

        // 昵称
        if (StrUtil.isNotBlank(dto.getNickname())) {
            entity.setNickname(dto.getNickname());
        }

        entity.updateById();
    }

    /**
     * mineResources
     * 参考 SysUserService.mineResources
     */
    public List<MchRoleResTreeNodeVo> mineResources(Long userId) {
        // 1.查询用户对应的勾选的资源
//        List<Long> roleIds = sysUserRoleRepo.findListByUserId(userId)
//                .stream().map(SysUserRoleEntity::getRoleId).collect(Collectors.toList());
//        Set<Long> checkedSet = sysRoleResRepo.findListByRoleIds(roleIds)
//                .stream().map(SysRoleResEntity::getResId).collect(Collectors.toSet());

        // 2.查询资源树
        List<MchRoleResTreeNodeVo> listAllVo = mchResRepo.list().stream()
                .sorted(Comparator.comparingInt(MchResEntity::getSort))
                .map(e -> {
                    MchRoleResTreeNodeVo vo = BeanUtil.copyProperties(e, MchRoleResTreeNodeVo.class);
                    // 初始化子节点集合对象
                    vo.setChildren(new ArrayList<>());
                    return vo;
                }).collect(Collectors.toList());

        // list to map
        Map<Long, MchRoleResTreeNodeVo> mapAll =
                listAllVo.stream().collect(Collectors.toMap(MchRoleResTreeNodeVo::getId, v -> v));

        listAllVo.forEach(vo -> {
            // set checked
            vo.setChecked(true); // 暂时都为true

            MchRoleResTreeNodeVo parent = mapAll.get(vo.getParentId());
            if (parent != null) {
                parent.getChildren().add(vo);
            }
        });

        return listAllVo.stream().filter(vo -> vo.getParentId() == 0).collect(Collectors.toList());
    }
}
