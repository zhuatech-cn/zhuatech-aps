/* Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ */
package cn.zhuatech.aps.controller; import cn.zhuatech.aps.common.ApiResponse; import cn.zhuatech.aps.dto.ApsDto.*; import cn.zhuatech.aps.service.ApsService; import jakarta.validation.Valid; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.web.bind.annotation.*;
/**
 * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
 */
@RestController @RequestMapping("/api/shopfloor") @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')") public class ShopfloorController {private final ApsService aps;/**
                                                                                                                                                                  * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
                                                                                                                                                                  */
public ShopfloorController(ApsService aps){this.aps=aps;}/**
                                                                                                                                                                                                                           * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
                                                                                                                                                                                                                           */
@GetMapping("/dashboard") public ApiResponse<Dashboard> dashboard(){return ApiResponse.ok(aps.shopfloorDashboard());}/**
                                                                                                                                                                                                                                                                                                                                                * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
                                                                                                                                                                                                                                                                                                                                                */
@PostMapping("/work-orders/{id}/reports")
    public ApiResponse<ReportResult> report(@PathVariable Long id,@Valid @RequestBody ReportRequest request,
        @RequestHeader(value="Idempotency-Key", required=false) String key) {
        return ApiResponse.ok("反馈提交成功",aps.report(id,request,key));
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @GetMapping("/work-orders/{id}/reports")
    public ApiResponse<ReportLedger> reports(@PathVariable Long id,
        @RequestParam(defaultValue="1") int page) {
        return ApiResponse.ok(aps.ledger(id,page));
    }
}
