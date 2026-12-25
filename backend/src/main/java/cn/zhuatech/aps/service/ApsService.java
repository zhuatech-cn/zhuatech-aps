/* Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ */
package cn.zhuatech.aps.service;
import cn.zhuatech.aps.common.BusinessException; import cn.zhuatech.aps.dto.ApsDto.*; import cn.zhuatech.aps.model.*; import cn.zhuatech.aps.repository.*; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional; import java.util.*;
/**
 * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
 */
@Service @Transactional(readOnly=true) public class ApsService {
    private final WorkOrderRepository orders; private final OperationReportRepository reports; private final EquipmentRepository equipment; private final InspectionRepository inspections; private final CurrentUserService current;
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public ApsService(WorkOrderRepository orders,OperationReportRepository reports,EquipmentRepository equipment,InspectionRepository inspections,CurrentUserService current){this.orders=orders;this.reports=reports;this.equipment=equipment;this.inspections=inspections;this.current=current;}
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public Dashboard shopfloorDashboard(){
        var person=current.get();
        ensureReporter(person);
        String center=person.getRole()==UserAccount.Role.ADMIN?null:person.getWorkCenterCode();List<WorkOrder> list=center==null?orders.findAllByOrderByDueDateAsc():orders.findByWorkCenterCodeOrderByDueDateAsc(center);return dashboard(list,center);}
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public Dashboard adminDashboard(){return dashboard(orders.findAllByOrderByDueDateAsc(),null);}
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public List<WorkOrderView> workOrders(){return orders.findAllByOrderByDueDateAsc().stream().map(this::view).toList();}
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    // 取得工单行锁后，必须能读取前一个请求已提交的回执。
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public ReportResult report(Long id, ReportRequest request, String requestNumber) {
        UserAccount user = current.get();
        ensureReporter(user);
        if (requestNumber!=null && !requestNumber.matches("[0-9a-f]{32}"))
            throw new BusinessException("报工编号须为 32 个小写十六进制字符");
        if (requestNumber==null && request.expectedRevision()!=null)
            throw new BusinessException("指定版本的报工还需提交请求编号");
        if (requestNumber!=null && request.expectedRevision()==null)
            throw new BusinessException("请刷新工单后带版本号提交");
        if (request.goodQty()==0 && request.defectQty()==0)
            throw new BusinessException("合格与不良不能同时为零");
        String operation = request.operationName().strip();
        String note = request.remark()==null ? "" : request.remark().strip();
        if (operation.isBlank() || operation.codePoints().anyMatch(Character::isISOControl))
            throw new BusinessException("工序名称不能为空或包含控制字符");
        // 必须在读取流水前锁住对应订单，避免跨版本并行入账。
        WorkOrder order = orders.lockById(id).orElseThrow(() -> new BusinessException("工单不可用"));
        checkOrder(user,order);
        if (requestNumber!=null) {
            var past=reports.findByOperatorIdAndRequestNo(user.getId(),requestNumber);
            if (past.isPresent()) {
                var match=past.get();
                if (!match.getWorkOrder().getId().equals(id) ||
                    !Objects.equals(match.getBeforeRevision(),request.expectedRevision()) ||
                    !operation.equals(match.getOperationName()) || match.getGoodQty()!=request.goodQty()
                    || match.getDefectQty()!=request.defectQty() || !note.equals(match.getRemark())
                    || !Objects.equals(match.getOperationMinutes(),request.minutes())) {
                    throw new cn.zhuatech.aps.common.ReportConflict();
                }
                int rate=Math.min(100,Math.round(match.getTotalGood()*100f/order.getPlannedQty()));
                return new ReportResult(order.getOrderNo(),match.getTotalGood(),match.getTotalDefect(),rate,
                    match.getDecision(),match.getBeforeRevision()+1,match.getId(),true);
            }
        }
        if (request.expectedRevision()!=null && request.expectedRevision()!=order.getRevision())
            throw new cn.zhuatech.aps.common.ReportConflict();
        if (order.getStatus()==WorkOrder.Status.PAUSED)throw new BusinessException("工单已暂停，请先联系调度恢复");
        if (order.getStatus()==WorkOrder.Status.COMPLETED)throw new BusinessException("工单已完成，不能重复报工");
        if (request.goodQty()>order.getPlannedQty()-order.getCompletedQty())
            throw new BusinessException("合格数量不可超过剩余计划数量");
        if (request.defectQty()>Integer.MAX_VALUE-order.getDefectQty())
            throw new BusinessException("累计不良数量超出允许范围");
        var initial=order.getRevision();
        order.report(request.goodQty(),request.defectQty());
        orders.flush();
        var event = new OperationReport(order,operation,request.goodQty(),request.defectQty(),
            user.getFullName(),note);
        event.recordSnapshot(requestNumber,user.getId(),initial,request.minutes());
        reports.saveAndFlush(event);
        return new ReportResult(order.getOrderNo(),order.getCompletedQty(),order.getDefectQty(),
            progress(order),order.getStatus().name(),order.getRevision(),event.getId(),false);
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private void ensureReporter(UserAccount user) {
        if (!user.isEnabled() || (user.getRole()!=UserAccount.Role.ADMIN &&
            (user.getRole()!=UserAccount.Role.OPERATOR || user.getWorkCenterCode()==null ||
             user.getWorkCenterCode().isBlank()))) {
            throw new org.springframework.security.access.AccessDeniedException("工位未分配或账号无权报工");
        }
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private void checkOrder(UserAccount user,WorkOrder order) {
        if (user.getRole()!=UserAccount.Role.ADMIN &&
                !user.getWorkCenterCode().equals(order.getWorkCenter().getCode())) {
            throw new org.springframework.security.access.AccessDeniedException("仅可处理所属工作中心的工单");
        }
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Transactional(readOnly = true)
    public ReportLedger ledger(Long id, int page) {
        if (page<1 || page>100000) throw new BusinessException("页码超出范围");
        UserAccount user=current.get();
        ensureReporter(user);
        WorkOrder order=orders.findById(id).orElseThrow(()->new BusinessException("工单不可用"));
        checkOrder(user,order);
        var events=reports.findByWorkOrderIdOrderByIdDesc(id,
            org.springframework.data.domain.PageRequest.of(page-1,20));
        var entries=events.stream().map(e->new ReportEntry(e.getId(),e.getOperationName(),
            e.getGoodQty(),e.getDefectQty(),e.getOperationMinutes(),e.getOperatorName(),e.getReportedAt(),
            e.getRemark(),e.getTotalGood(),e.getTotalDefect(),e.getDecision())).toList();
        return new ReportLedger(entries,page,events.hasNext(),order.getRevision());
    }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    private Dashboard dashboard(List<WorkOrder> list,String center){long planned=list.stream().mapToLong(WorkOrder::getPlannedQty).sum(),done=list.stream().mapToLong(WorkOrder::getCompletedQty).sum(),defects=list.stream().mapToLong(WorkOrder::getDefectQty).sum();int rate=planned==0?0:Math.round(done*100f/planned);List<Metric> metrics=List.of(new Metric("今日计划",String.format("%,d",list.stream().filter(o->java.time.LocalDate.now().equals(o.getDueDate()))
            .mapToLong(WorkOrder::getPlannedQty).sum()),"按交期汇总 · 当前范围 "+list.size()+" 张工单","blue"),new Metric("生产达成率",rate+"%",String.format("%,d / %,d",done,planned),"green"),new Metric("报工合格率",done+defects==0?"—":String.format(java.util.Locale.ROOT,"%.1f%%",done*100d/(done+defects)),defects+" 件不良","warn"),new Metric("资源异常",(center==null?equipment.countByStatus(Equipment.Status.ALARM):equipment.countByWorkCenterCodeAndStatus(center,Equipment.Status.ALARM))+"",(center==null?inspections.countByResult(Inspection.Result.PENDING):inspections.countByWorkOrderWorkCenterCodeAndResult(center,Inspection.Result.PENDING))+" 项待检","red"));return new Dashboard(metrics,list.stream().map(this::view).toList(),(center==null?equipment.findAllByOrderByCodeAsc():equipment.findByWorkCenterCodeOrderByCodeAsc(center)).stream().map(e->new EquipmentView(e.getCode(),e.getName(),e.getWorkCenter().getName(),e.getStatus().name(),e.getOee(),e.getLastHeartbeat())).toList(),(center==null?inspections.findTop10ByOrderByIdDesc():inspections.findTop10ByWorkOrderWorkCenterCodeOrderByIdDesc(center)).stream().map(i->new InspectionView(i.getInspectionNo(),i.getWorkOrder().getOrderNo(),i.getWorkOrder().getProductName(),i.getInspectionType(),i.getSampleQty(),i.getDefectQty(),i.getResult().name(),i.getInspector())).toList());}
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    private WorkOrderView view(WorkOrder o){return new WorkOrderView(o.getId(),o.getOrderNo(),o.getProductCode(),o.getProductName(),o.getWorkCenter().getName(),o.getWorkCenter().getWorkshop(),o.getPlannedQty(),o.getCompletedQty(),o.getDefectQty(),o.getDueDate(),o.getStatus().name(),o.getBatchNo(),progress(o),o.getRevision());}
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    private int progress(WorkOrder o){return o.getPlannedQty()==0?0:Math.min(100,Math.round(o.getCompletedQty()*100f/o.getPlannedQty()));}
}
