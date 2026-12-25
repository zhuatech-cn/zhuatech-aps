/* Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ */
package cn.zhuatech.aps.model;
import jakarta.persistence.*; import java.time.LocalDateTime;
/**
 * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
 */
@Entity @Table(name="aps_operation_report",uniqueConstraints=@UniqueConstraint(name="uk_aps_report_submission",columnNames={"operator_id","request_no"})) public class OperationReport extends BaseEntity {
    @ManyToOne(optional=false,fetch=FetchType.LAZY) private WorkOrder workOrder; @Column(nullable=false,length=50) private String operationName; @Column(nullable=false) private int goodQty; @Column(nullable=false) private int defectQty;
    @Column(nullable=false,length=50) private String operatorName; @Column(nullable=false) private LocalDateTime reportedAt; @Column(length=200) private String remark;
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    protected OperationReport(){} /**
                                   * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
                                   */
public OperationReport(WorkOrder workOrder,String operationName,int goodQty,int defectQty,String operatorName,String remark){this.workOrder=workOrder;this.operationName=operationName;this.goodQty=goodQty;this.defectQty=defectQty;this.operatorName=operatorName;this.reportedAt=LocalDateTime.now();this.remark=remark;}
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public WorkOrder getWorkOrder(){return workOrder;} /**
                                                        * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
                                                        */
public String getOperationName(){return operationName;} /**
                                                                                                                * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
                                                                                                                */
public int getGoodQty(){return goodQty;} /**
                                                                                                                                                         * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
                                                                                                                                                         */
public int getDefectQty(){return defectQty;} /**
                                                                                                                                                                                                      * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
                                                                                                                                                                                                      */
public String getOperatorName(){return operatorName;} /**
                                                                                                                                                                                                                                                            * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
                                                                                                                                                                                                                                                            */
public LocalDateTime getReportedAt(){return reportedAt;}

    @Column(name="request_no",length=32) private String requestNo;
    @Column(name="operator_id") private Long operatorId;
    private Long beforeRevision;
    private Integer totalGood;
    private Integer totalDefect;
    @Column(length=20) private String decision;
    private Integer operationMinutes;

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public void recordSnapshot(String number, Long operator, long version, Integer minutes) {
        if (operatorId!=null || getId()!=null) throw new IllegalStateException("报工流水已生成");
        requestNo=number;
        operatorId=operator;
        beforeRevision=version;
        totalGood=workOrder.getCompletedQty();
        totalDefect=workOrder.getDefectQty();
        decision=workOrder.getStatus().name();
        operationMinutes=minutes;
    }

    public String getRemark(){return remark;}
    public Long getBeforeRevision(){return beforeRevision;}
    public Integer getTotalGood(){return totalGood;}
    public Integer getTotalDefect(){return totalDefect;}
    public String getDecision(){return decision;}
    public Integer getOperationMinutes(){return operationMinutes;}
}
