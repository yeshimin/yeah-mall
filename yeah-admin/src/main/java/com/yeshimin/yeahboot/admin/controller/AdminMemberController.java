package com.yeshimin.yeahboot.admin.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.domain.base.R;
import com.yeshimin.yeahboot.data.domain.entity.MemberEntity;
import com.yeshimin.yeahboot.data.domain.entity.MemberLevelEntity;
import com.yeshimin.yeahboot.data.mapper.MemberMapper;
import com.yeshimin.yeahboot.data.repository.MemberRepo;
import com.yeshimin.yeahboot.data.domain.vo.AdminMemberVo;
import com.yeshimin.yeahboot.admin.service.AdminMemberService;
import com.yeshimin.yeahboot.common.controller.base.CrudController;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 会员表
 */
@RestController
@RequestMapping("/admin/member")
public class AdminMemberController extends CrudController<MemberMapper, MemberEntity, MemberRepo> {

    @Autowired
    private AdminMemberService service;

    public AdminMemberController(MemberRepo repo) {
        // 由于lombok方案无法实现构造方法中调用super，只能显式调用
        super(repo);
        super.setModule("admin:member").disableQuery();
    }

    // ================================================================================

    /**
     * 分页查询会员管理列表
     */
    @PreAuthorize("@pms.hasPermission(this.getModule() + ':crud:query')")
    @GetMapping("/query")
    public R<IPage<AdminMemberVo>> query(Page<AdminMemberVo> page,
                                         @RequestParam(required = false) Long memberId,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) Integer pointsMin,
                                         @RequestParam(required = false) Integer pointsMax,
                                         @RequestParam(required = false) String registerStart,
                                         @RequestParam(required = false) String registerEnd) {
        return R.ok(service.query(page, memberId, keyword, pointsMin, pointsMax, registerStart, registerEnd));
    }

    @PreAuthorize("@pms.hasPermission(this.getModule() + ':crud:query')")
    @GetMapping("/level/list")
    public R<List<MemberLevelEntity>> levelList() {
        return R.ok(service.levelList());
    }

    @PreAuthorize("@pms.hasPermission(this.getModule() + ':crud:update')")
    @PostMapping("/level/save")
    public R<Void> saveLevel(@RequestBody MemberLevelEntity level) {
        service.saveLevel(level);
        return R.ok();
    }

    @PreAuthorize("@pms.hasPermission(this.getModule() + ':crud:update')")
    @PostMapping("/level/update")
    public R<Void> updateLevel(@RequestBody MemberLevelEntity level) {
        service.updateLevel(level);
        return R.ok();
    }

    @PreAuthorize("@pms.hasPermission(this.getModule() + ':crud:delete')")
    @PostMapping("/level/delete")
    public R<Void> deleteLevel(@RequestParam Long id) {
        service.deleteLevel(id);
        return R.ok();
    }

    @PreAuthorize("@pms.hasPermission(this.getModule() + ':crud:update')")
    @PostMapping("/growth/adjust")
    public R<Void> adjustGrowth(@RequestParam Long memberId, @RequestParam Long changeGrowth,
                                @RequestParam(required = false) String remark) {
        service.adjustGrowth(memberId, changeGrowth, remark);
        return R.ok();
    }
}
