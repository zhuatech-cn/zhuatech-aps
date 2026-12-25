/* Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ */
package cn.zhuatech.aps.repository;

import cn.zhuatech.aps.model.OrderAction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
public interface OrderActionRepository extends JpaRepository<OrderAction, Long> {
    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    List<OrderAction> findTop100ByOrderIdOrderByRevisionDesc(Long orderId);
}
