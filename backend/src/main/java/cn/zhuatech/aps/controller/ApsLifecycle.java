/* Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ */
package cn.zhuatech.aps.controller;

import cn.zhuatech.aps.common.*;
import cn.zhuatech.aps.model.*;
import cn.zhuatech.aps.service.CurrentUserService;
import cn.zhuatech.aps.repository.WorkOrderRepository;
import cn.zhuatech.aps.repository.OrderActionRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
@RestController
@RequestMapping("/api/admin/work-orders/{id}")
@PreAuthorize("hasAnyRole('ADMIN','PLANNER')")
public class ApsLifecycle {
    private final WorkOrderRepository orders;
    private final OrderActionRepository actions;
    private final CurrentUserService users;

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public ApsLifecycle(WorkOrderRepository orders, OrderActionRepository actions, CurrentUserService users) {
        this.orders = orders;
        this.actions = actions;
        this.users = users;
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public record StateChange(@NotBlank @Size(max=20) String action,
        @NotBlank @Size(max=200) String reason, @NotNull @PositiveOrZero Long expectedRevision) {}

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private UserAccount planner(){
        var actor=users.get();
        if (!actor.isEnabled() || (actor.getRole()!=UserAccount.Role.ADMIN && actor.getRole()!=UserAccount.Role.PLANNER))
            throw new AccessDeniedException("仅计划员和管理员可调整状态");
        return actor;
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @GetMapping("/transitions")
    @Transactional(readOnly=true)
    public ApiResponse<List<OrderAction>> transitions(@PathVariable Long id) {
        planner();
        if (!orders.existsById(id)) throw new BusinessException("工单不可用");
        return ApiResponse.ok(actions.findTop100ByOrderIdOrderByRevisionDesc(id));
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @PostMapping("/transitions")
    @Transactional
    public ApiResponse<OrderAction> apply(@PathVariable Long id, @Valid @RequestBody StateChange input) {
        var actor=planner();
        var order=orders.lockById(id).orElseThrow(() -> new BusinessException("工单不可用"));
        if (input.expectedRevision()!=order.getRevision()) throw new ReportConflict();
        var old=order.getStatus();
        WorkOrder.Status next;
        if ("PAUSE".equals(input.action())) {
            next=WorkOrder.Status.PAUSED;
        } else if ("RESUME".equals(input.action())) {
            next=order.getCompletedQty()>0||order.getDefectQty()>0
                ? WorkOrder.Status.RUNNING : WorkOrder.Status.RELEASED;
        } else {
            throw new BusinessException("只允许暂停或恢复");
        }
        if (old==WorkOrder.Status.COMPLETED || old==next ||
            (old!=WorkOrder.Status.PAUSED && next!=WorkOrder.Status.PAUSED)) {
            throw new BusinessException("当前工单状态不支持此操作");
        }
        String reason=input.reason().strip();
        if (reason.isBlank() || reason.codePoints().anyMatch(Character::isISOControl)) {
            throw new BusinessException("请填写单行调整原因");
        }
        order.transitionTo(next);
        orders.flush();
        var entry=actions.saveAndFlush(new OrderAction(order,old.name(),actor.getUsername(),reason));
        return ApiResponse.ok("工单状态已更新",entry);
    }
}
