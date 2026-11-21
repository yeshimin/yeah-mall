package com.yeshimin.yeahboot.merchant.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.domain.entity.ProductCategoryEntity;
import com.yeshimin.yeahboot.data.repository.ProductCategoryRepo;
import com.yeshimin.yeahboot.data.repository.ProductSpuRepo;
import com.yeshimin.yeahboot.merchant.domain.dto.ProductCategoryCreateDto;
import com.yeshimin.yeahboot.merchant.domain.dto.ProductCategoryTreeDto;
import com.yeshimin.yeahboot.merchant.domain.dto.ProductCategoryUpdateDto;
import com.yeshimin.yeahboot.merchant.domain.vo.ProductCategoryTreeNodeVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductCategoryService {

    private final ProductCategoryRepo productCategoryRepo;
    private final ProductSpuRepo productSpuRepo;

    private final PermissionService permissionService;

    /**
     * 创建
     */
    @Transactional(rollbackFor = Exception.class)
    public ProductCategoryEntity create(Long userId, ProductCategoryCreateDto dto) {
        // 权限检查和控制
        permissionService.checkMchAndShop(userId, dto);
        if (dto.getParentId() == null) {
            dto.setParentId(0L);
        }

        // 检查：父节点是否存在
        ProductCategoryEntity parent = null;
        if (dto.getParentId() != null && dto.getParentId() > 0) {
            parent = productCategoryRepo.findOneById(dto.getParentId());
            if (parent == null) {
                throw new BaseException("父节点未找到");
            }
            // 检查：父节点权限
            permissionService.checkShopId(dto.getShopId(), parent.getShopId());
            if (!Objects.equals(parent.getLevel(), 1)) {
                throw new BaseException("店铺商品分类最多支持两级");
            }
            if (productSpuRepo.countByCategoryId(parent.getId()) > 0) {
                throw new BaseException("该分类已挂载商品，不能再新增子分类");
            }
        }
        // 检查：同一个父节点下是否存在相同编码
        if (productCategoryRepo.countByParentIdAndCode(dto.getParentId(), dto.getCode()) > 0) {
            throw new BaseException("同一个父节点下已存在相同编码");
        }
        // 检查：同一个父节点下是否存在相同名称
        if (productCategoryRepo.countByParentIdAndName(dto.getParentId(), dto.getName()) > 0) {
            throw new BaseException("同一个父节点下已存在相同名称");
        }

        // 创建记录
        ProductCategoryEntity entity = BeanUtil.copyProperties(dto, ProductCategoryEntity.class);

        // 设置层级和路径
        productCategoryRepo.setLevelAndPath(entity, parent);

        entity.insert();
        return entity;
    }

    /**
     * 查询树
     */
    public List<ProductCategoryTreeNodeVo> tree(Long userId, ProductCategoryTreeDto query) {
        // 权限检查和控制
        permissionService.checkMchAndShop(userId, query);

        final String rootNodeCode = query.getRootNodeCode();

        // query
        LambdaQueryWrapper<ProductCategoryEntity> wrapper = Wrappers.lambdaQuery();
        // 指定店铺ID
        wrapper.eq(ProductCategoryEntity::getShopId, query.getShopId());
        // 查询指定节点下所有子节点
        if (StrUtil.isNotBlank(rootNodeCode)) {
            ProductCategoryEntity pickedNode = productCategoryRepo.findOneByRootNodeCode(rootNodeCode);
            if (pickedNode != null) {
                wrapper.likeRight(ProductCategoryEntity::getPath, pickedNode.getPath());
            }
        }
        List<ProductCategoryEntity> listAll = productCategoryRepo.list(wrapper);

        // entity to node vo
        List<ProductCategoryTreeNodeVo> listAllVo = listAll.stream().map(e -> {
            ProductCategoryTreeNodeVo vo = BeanUtil.copyProperties(e, ProductCategoryTreeNodeVo.class);
            // 初始化子节点集合对象
            vo.setChildren(new ArrayList<>());
            return vo;
        }).collect(Collectors.toList());

        // list to map
        Map<Long, ProductCategoryTreeNodeVo> mapAll =
                listAllVo.stream().collect(Collectors.toMap(ProductCategoryTreeNodeVo::getId, v -> v));

        // convert to tree
        listAllVo.forEach(vo -> {
            ProductCategoryTreeNodeVo parent = mapAll.get(vo.getParentId());
            if (parent != null) {
                parent.getChildren().add(vo);
            }
        });

        return listAllVo.stream().filter(vo -> vo.getParentId() == 0).collect(Collectors.toList());
    }

    /**
     * 更新
     */
    @Transactional(rollbackFor = Exception.class)
    public ProductCategoryEntity update(Long userId, ProductCategoryUpdateDto dto) {
        // 权限检查和控制
        permissionService.checkMchAndShop(userId, dto);

        // 检查：是否存在
        ProductCategoryEntity entity = productCategoryRepo.getOneById(dto.getId());
        // 检查：店铺数据权限
        permissionService.checkShopId(dto.getShopId(), entity.getShopId());
        Long parentId = dto.getParentId() != null ? dto.getParentId() : entity.getParentId();
        boolean parentChanged = dto.getParentId() != null && !Objects.equals(dto.getParentId(), entity.getParentId());

        // 移动约束仅在「调整上级分类」时校验，与原型 saveDialog 一致：
        // 编辑名称/编码/排序/备注/图片不触发移动校验，避免已挂载商品的分类被误拦。
        if (parentChanged) {
            if (parentId != null && parentId > 0) {
                // 检查：父节点不能是自己
                if (Objects.equals(parentId, dto.getId())) {
                    throw new BaseException("父节点不能是自己");
                }
                ProductCategoryEntity parent = productCategoryRepo.getById(parentId);
                if (parent == null) {
                    throw new BaseException("父节点未找到");
                }
                // 检查：父节点权限
                permissionService.checkShopId(dto.getShopId(), parent.getShopId());
                if (!Objects.equals(parent.getLevel(), 1)) {
                    throw new BaseException("店铺商品分类最多支持两级");
                }
                if (productSpuRepo.countByCategoryId(parent.getId()) > 0) {
                    throw new BaseException("目标分类已挂载商品，不能作为上级分类");
                }
                // 检查：不能挂载到子节点
                if (productCategoryRepo.countByChildrenMatched(entity.getPath(), parentId) > 0) {
                    throw new BaseException("不能挂载到子节点");
                }
                // 一级分类存在子分类时不能移动到其他一级分类下，否则会产生第三级。
                if (productCategoryRepo.countByParentId(entity.getId()) > 0) {
                    throw new BaseException("存在子分类的一级分类不能调整为二级分类");
                }
            } else if (productSpuRepo.countByCategoryId(entity.getId()) > 0) {
                // 商品只允许挂载二级分类，已有商品的分类不能调整为一级分类。
                throw new BaseException("已挂载商品的二级分类不能调整为一级分类");
            }
        }
        String targetCode = StrUtil.isNotBlank(dto.getCode()) ? dto.getCode() : entity.getCode();
        String targetName = StrUtil.isNotBlank(dto.getName()) ? dto.getName() : entity.getName();

        // 检查：同一个父节点下是否存在相同编码
        if (parentChanged || !Objects.equals(targetCode, entity.getCode())) {
            long count = productCategoryRepo.countByParentIdAndCode(parentId, targetCode);
            if (count > 0) {
                throw new BaseException("同一个父节点下已存在相同编码");
            }
        }
        // 检查：同一个父节点下是否存在相同名称
        if (parentChanged || !Objects.equals(targetName, entity.getName())) {
            if (productCategoryRepo.countByParentIdAndName(parentId, targetName) > 0) {
                throw new BaseException("同一个父节点下已存在相同名称");
            }
        }

        // 判断是否需要刷新层级和路径（parentId 或 code 变更时需要刷新）
        boolean needRefresh = parentChanged ||
                StrUtil.isNotBlank(dto.getCode()) && !Objects.equals(dto.getCode(), entity.getCode());

        // 设置属性
        if (dto.getParentId() != null) {
            entity.setParentId(dto.getParentId());
        }
        if (StrUtil.isNotBlank(dto.getCode())) {
            entity.setCode(dto.getCode());
        }
        if (StrUtil.isNotBlank(dto.getName())) {
            entity.setName(dto.getName());
        }
        if (dto.getImage() != null) {
            entity.setImage(dto.getImage());
        }
        if (dto.getSort() != null) {
            entity.setSort(dto.getSort());
        }
        entity.setRemark(dto.getRemark());

        // 刷新层级和路径
        if (needRefresh) {
            productCategoryRepo.refreshLevelAndPath(entity);
        }

        entity.updateById();
        return entity;
    }

    /**
     * 删除
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long userId, Collection<Long> ids) {
        // 批量检查：SKU ID权限
        if (productCategoryRepo.countByIdsAndNotMchId(userId, ids) > 0) {
            throw new BaseException("包含无权限数据");
        }

        for (Long id : ids) {
            // 检查：是否存在
            productCategoryRepo.getOneById(id);

            // 检查：是否有子分类
            if (productCategoryRepo.countByParentId(id) > 0) {
                throw new BaseException("存在子分类，不可删除");
            }

            // 检查：是否被spu引用
            if (productSpuRepo.countByCategoryId(id) > 0) {
                throw new BaseException("该分类下已存在商品，不可删除");
            }
        }

        productCategoryRepo.removeByIds(ids);
    }
}
