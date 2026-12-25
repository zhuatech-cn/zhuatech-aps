/* Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ */
package cn.zhuatech.aps;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import org.springframework.test.web.servlet.MockMvc;
import org.junit.jupiter.api.*; import org.springframework.beans.factory.annotation.Autowired; import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc; import org.springframework.boot.test.context.SpringBootTest; import org.springframework.http.MediaType; import org.springframework.test.web.servlet.MockMvc; import java.util.regex.*; import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*; import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
/**
 * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
 */
@SpringBootTest @AutoConfigureMockMvc @Transactional
class ProductionReportReceiptTests {
    @Autowired MockMvc mvc;
    @Autowired cn.zhuatech.aps.repository.WorkOrderRepository orders;
    @Autowired cn.zhuatech.aps.repository.OperationReportRepository reports;

    private String auth;
    private final tools.jackson.databind.json.JsonMapper mapper = new tools.jackson.databind.json.JsonMapper();

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @BeforeEach void signIn() throws Exception { auth="Bearer " + token("operator","Demo@2026"); }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private String token(String u,String p)throws Exception{String json=mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"username\":\""+u+"\",\"password\":\""+p+"\"}")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();Matcher matcher=Pattern.compile("\\\"token\\\":\\\"([^\\\"]+)\\\"").matcher(json);if(!matcher.find())throw new AssertionError("登录响应中缺少 token");return matcher.group(1);}
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private org.springframework.test.web.servlet.ResultActions record(String target, String key,
            int good, int loss, long revision) throws Exception {
        return mvc.perform(post("/api/shopfloor/work-orders/"+target+"/reports")
            .header("Authorization",auth).header("Idempotency-Key",key)
            .contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsString(Map.of("operationName","复核上料","goodQty",good,
                "defectQty",loss,"expectedRevision",revision,"remark","B班","minutes",15))));
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void sameSubmissionReplaysReceiptEvenWhenOrderAdvanced() throws Exception {
        String key="aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
        String second="bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";
        var row=record("3",key,14,1,0).andExpect(status().isOk())
            .andExpect(jsonPath("$.data.revision").value(1)).andReturn().getResponse().getContentAsString();
        long receipt=mapper.readTree(row).get("data").get("reportId").asLong();
        record("3",second,10,0,1).andExpect(status().isOk()).andExpect(jsonPath("$.data.completedQty").value(24));
        record("3",key,14,1,0).andExpect(status().isOk())
            .andExpect(jsonPath("$.data.reportId").value((int)receipt))
            .andExpect(jsonPath("$.data.completedQty").value(14))
            .andExpect(jsonPath("$.data.replay").value(true));
        mvc.perform(get("/api/shopfloor/work-orders/3/reports").header("Authorization",auth))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.entries.length()").value(2))
            .andExpect(jsonPath("$.data.entries[0].totalGood").value(24))
            .andExpect(jsonPath("$.data.entries[1].minutes").value(15))
            .andExpect(jsonPath("$.data.entries[1].operatorName").isNotEmpty());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void changedRequestOrOutdatedScreenIsRejected() throws Exception {
        String key="cccccccccccccccccccccccccccccccc";
        record("3",key,11,0,0).andExpect(status().isOk());
        record("3",key,19,0,0).andExpect(status().isConflict());
        record("3","dddddddddddddddddddddddddddddddd",11,0,0).andExpect(status().isConflict());
        mvc.perform(get("/api/shopfloor/work-orders/3/reports").header("Authorization",auth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.entries.length()").value(1));
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void productionAndReportLedgerMustStayInAssignedWorkCenter() throws Exception {
        String key="eeeeeeeeeeeeeeeeeeeeeeeeeeeeeeee";
        record("2",key,8,2,0).andExpect(status().isForbidden());
        mvc.perform(get("/api/shopfloor/work-orders/2/reports").header("Authorization",auth))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/shopfloor/dashboard").header("Authorization",auth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.workOrders[?(@.id==2)]").isEmpty())
            .andExpect(jsonPath("$.data.workOrders[?(@.id==3)]").isNotEmpty());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void onlyDefectsAreAllowedButNeverCompleteAnOrder() throws Exception {
        record("3","bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",0,3,0)
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.completedQty").value(0))
            .andExpect(jsonPath("$.data.defectQty").value(3))
            .andExpect(jsonPath("$.data.status").value("RUNNING"));
        record("3","cccccccccccccccccccccccccccccccc",0,0,1).andExpect(status().isBadRequest());
        record("3","dddddddddddddddddddddddddddddddd",0,Integer.MAX_VALUE,1).andExpect(status().isBadRequest());
        record("3","eeeeeeeeeeeeeeeeeeeeeeeeeeeeeeee",Integer.MAX_VALUE,0,1).andExpect(status().isBadRequest());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void fullCompletionBlocksFurtherReportsButNotTheOriginalReceipt() throws Exception {
        String key="eeeeeeeeeeeeeeeeeeeeeeeeeeeeeeee";
        record("3",key,1500,0,0).andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("COMPLETED"))
            .andExpect(jsonPath("$.data.progress").value(100));
        record("3",key,1500,0,0).andExpect(status().isOk()).andExpect(jsonPath("$.data.replay").value(true));
        record("3","ffffffffffffffffffffffffffffffff",0,1,1).andExpect(status().isBadRequest());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void malformedDatesAndBadPayloadsCannotLeaveHistory() throws Exception {
        record("3","BAD-REF",1,0,0).andExpect(status().isBadRequest());
        mvc.perform(post("/api/shopfloor/work-orders/3/reports").header("Authorization",auth)
            .contentType(MediaType.APPLICATION_JSON).content("{\"operationName\":\"装配\",\"goodQty\":8}"))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/shopfloor/work-orders/3/reports?page=0").header("Authorization",auth))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/shopfloor/work-orders/3/reports").header("Authorization",auth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.entries").isEmpty());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private org.springframework.test.web.servlet.ResultActions adjust(String token, String action,
        long revision, String reason) throws Exception {
        return mvc.perform(post("/api/admin/work-orders/3/transitions")
            .header("Authorization",token).contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsString(Map.of("action",action,"reason",reason,"expectedRevision",revision))));
    }
    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void pauseRejectsNewReportsButReplaysThePreviousReceipt() throws Exception {
        var planning="Bearer "+token("planner","Demo@2026");
        var key="ffffffffffffffffffffffffffffffff";
        record("3",key,19,0,0).andExpect(status().isOk());
        adjust(planning,"PAUSE",1,"缺料待补").andExpect(status().isOk())
            .andExpect(jsonPath("$.data.nextState").value("PAUSED"))
            .andExpect(jsonPath("$.data.revision").value(2));
        record("3","cccccccccccccccccccccccccccccccc",5,0,2).andExpect(status().isBadRequest());
        record("3",key,19,0,0).andExpect(status().isOk()).andExpect(jsonPath("$.data.replay").value(true));
        adjust(planning,"RESUME",1,"补齐").andExpect(status().isConflict());
        adjust(planning,"RESUME",2,"备料复核完成").andExpect(status().isOk())
            .andExpect(jsonPath("$.data.nextState").value("RUNNING"));
        record("3","cccccccccccccccccccccccccccccccc",5,0,3).andExpect(status().isOk())
            .andExpect(jsonPath("$.data.completedQty").value(24));
        mvc.perform(get("/api/admin/work-orders/3/transitions").header("Authorization",planning))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(2))
            .andExpect(jsonPath("$.data[1].username").value("planner"));
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void operatorCannotPauseAndUnstartedOrderResumesToReleased() throws Exception {
        var planning="Bearer "+token("planner","Demo@2026");
        adjust(auth,"PAUSE",0,"工位占用").andExpect(status().isForbidden());
        adjust(planning,"PAUSE",0,"  ").andExpect(status().isBadRequest());
        adjust(planning,"RESUME",0,"恢复").andExpect(status().isBadRequest());
        adjust(planning,"PAUSE",0,"设备维护").andExpect(status().isOk());
        adjust(planning,"RESUME",1,"完成维护").andExpect(status().isOk())
            .andExpect(jsonPath("$.data.nextState").value("RELEASED"));
        record("3","cccccccccccccccccccccccccccccccc",1500,0,2).andExpect(status().isOk());
        adjust(planning,"PAUSE",3,"重复暂停").andExpect(status().isBadRequest());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test
    @Transactional(propagation=org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    void concurrentDoubleClickAndCompetingStation() throws Exception {
        var entity=orders.findById(3L).orElseThrow();
        var order=orders.saveAndFlush(new cn.zhuatech.aps.model.WorkOrder(
            "QA-"+UUID.randomUUID().toString().substring(0,16),"ITEM-1","首件复核",
            entity.getWorkCenter(),100,0,0,java.time.LocalDate.now(),
            cn.zhuatech.aps.model.WorkOrder.Status.RUNNING, "QA-TEST-A"));
        var id=order.getId().toString();
        var pool=java.util.concurrent.Executors.newFixedThreadPool(3);
        try {
            var ready=new java.util.concurrent.CyclicBarrier(3);
            var firstKey="aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
            var secondKey="11111111111111111111111111111111";
            var submitted=new ArrayList<java.util.concurrent.Future<Integer>>();
            for (String key : List.of(firstKey,firstKey,firstKey)) {
                submitted.add(pool.submit(()->{
                    ready.await(6,java.util.concurrent.TimeUnit.SECONDS);
                    return record(id,key,30,2,0).andReturn().getResponse().getStatus();
                }));
            }
            for (var response:submitted) org.junit.jupiter.api.Assertions.assertEquals(200,
                    response.get(18,java.util.concurrent.TimeUnit.SECONDS));
            var actual=orders.findById(order.getId()).orElseThrow();
            org.junit.jupiter.api.Assertions.assertEquals(30,actual.getCompletedQty());
            org.junit.jupiter.api.Assertions.assertEquals(2,actual.getDefectQty());
            org.junit.jupiter.api.Assertions.assertEquals(1L,actual.getRevision());
            record(id,secondKey,40,0,0).andExpect(status().isConflict());
            mvc.perform(get("/api/shopfloor/work-orders/"+id+"/reports").header("Authorization",auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.entries.length()").value(1));
        } finally {
            pool.shutdownNow();
            pool.awaitTermination(10,java.util.concurrent.TimeUnit.SECONDS);
            var rows=reports.findByWorkOrderIdOrderByIdDesc(order.getId(),
                org.springframework.data.domain.PageRequest.of(0,20)).getContent();
            reports.deleteAll(rows);
            orders.deleteById(order.getId());
        }
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void severalPagesSplitAtTwentyAndKeepStableOrdering() throws Exception {
        for(int k=0;k<21;k++) {
            record("3","%032x".formatted(k),1,1,k).andExpect(status().isOk());
        }
        mvc.perform(get("/api/shopfloor/work-orders/3/reports?page=1").header("Authorization",auth))
          .andExpect(status().isOk()).andExpect(jsonPath("$.data.more").value(true))
          .andExpect(jsonPath("$.data.entries.length()").value(20))
          .andExpect(jsonPath("$.data.entries[0].totalGood").value(21));
        mvc.perform(get("/api/shopfloor/work-orders/3/reports?page=2").header("Authorization",auth))
          .andExpect(status().isOk()).andExpect(jsonPath("$.data.more").value(false))
          .andExpect(jsonPath("$.data.entries.length()").value(1))
          .andExpect(jsonPath("$.data.entries[0].totalGood").value(1));
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void keyIsRequiredWithAVersionedPayload() throws Exception {
        mvc.perform(post("/api/shopfloor/work-orders/3/reports").header("Authorization",auth)
            .contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsString(Map.of("operationName","装配","goodQty",1,"defectQty",0,"expectedRevision",0))))
            .andExpect(status().isBadRequest());
    }
}
