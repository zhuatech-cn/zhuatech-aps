/* Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ */
package cn.zhuatech.aps.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
@Entity
@Table(name="aps_order_action",uniqueConstraints=@UniqueConstraint(
    name="uk_aps_order_action",columnNames={"order_id","revision"}))
public class OrderAction {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Column(name="order_id",nullable=false) private Long orderId;
    @Column(nullable=false) private long revision;
    @Column(nullable=false,length=20) private String priorState;
    @Column(nullable=false,length=20) private String nextState;
    @Column(nullable=false,length=64) private String username;
    @Column(nullable=false,length=200) private String reason;
    @Column(nullable=false) private LocalDateTime modifiedAt;

    protected OrderAction(){}

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public OrderAction(WorkOrder order,String prior,String actor,String why){
        orderId=order.getId();
        revision=order.getRevision();
        priorState=prior;
        nextState=order.getStatus().name();
        username=actor;
        reason=why;
        modifiedAt=LocalDateTime.now();
    }

    public Long getId(){return id;}
    public Long getOrderId(){return orderId;}
    public long getRevision(){return revision;}
    public String getPriorState(){return priorState;}
    public String getNextState(){return nextState;}
    public String getUsername(){return username;}
    public String getReason(){return reason;}
    public LocalDateTime getModifiedAt(){return modifiedAt;}
}
