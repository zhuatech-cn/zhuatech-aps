# ZhuaTech APS｜知华科技高级计划排程系统


## 导入核算台账并核对覆盖范围

入口：登录 /operations.html，打开「台账导入与校验」。本项目字段：记录编号、订单件数、已完工件数、每批件数、每批加工分钟、本次换型分钟、本次窗口分钟。

1. 下载空白模板或填写示例。保存为 UTF-8 CSV，首行为表头，可重新排序。编号和数值务必按文本保存，日期用 YYYY-MM-DD，枚举用字段格式中列出的编码。最多 100 条，1 MiB。现有结果 CSV 与导入模板用途不同。
2. 仅追加会拒绝已有编号；按编号更新并新增会保留未提到的明细；替换全部可能移出旧记录。编号忽略大小写。点击「校验并预览」，核对新增、更新、相同与移出，查看调整前后值。有错误时可下载错误清单，修正原文件后再选取，整批不改动原表。
3. 涉及覆盖时先勾选确认。导入后执行核算；如已设基线可继续对照两期。仍在同一会话、未改变录入或核对日期时可撤销最近一次导入。切换账号、结束本次核算或刷新会清除预览和撤销缓存。

文件解析在当前浏览器完成，只有主动执行核算才向当前服务提交业务字段。此操作不向业务数据库写单，不执行审批或过账。导出文件需自行妥善保管。实现：[ledger-import.js](frontend/public/ledger-import.js)。

## 工单执行：暂停、恢复、报工与复核

**版本升级**：备份 MySQL，在维护窗口依次执行 Flyway 到 V2__report_receipts.sql，再同步升级后端和网页。旧流水不虚构当时的累计数和工时，缺失值显示为“—”。更新后工单版本从 0 起，离线展示模式不写报工记录。

1. 计划员进入「计划订单」，按批号、工作中心或状态查询，选择「暂停 / 记录」填写原因。暂停期间拒绝新报工；恢复后，尚未开工的回到已下达，有进度的恢复生产中。状态调整显示最近 100 次记录，完工不可回退。
2. 操作员进入「班组工作台」，选择本工作中心工单，点击「报工」。输入工序、本次合格数、不良数、工时和备注，核对累计结果后确认入账。仅报不良不计完工，累计合格达到计划数自动完工。这里的数量是本次增量，不是累计数。
3. 报工流水每页 20 条，按流水倒序。断网时用原表单重试，保留同一提交编号。版本冲突先核对流水再刷新，避免重复计件。管理端按工单刷新即可核对计划、完成数和不良数，开启筛选后只导出命中工单。今日计划按交期汇总；生产达成率和报工合格率按全部可见工单计算。

GET /api/shopfloor/dashboard 返回工单及 revision。POST /api/shopfloor/work-orders/{id}/reports 使用 Idempotency-Key（32 位小写十六进制字符）和 expectedRevision。示例：{"operationName":"装配","goodQty":8,"defectQty":1,"minutes":15,"expectedRevision":0,"remark":"首件复核"}。GET 同一路径加 ?page=1 查流水。为兼容旧端，提交编号和版本都未提供时仍可报工，但不具备幂等重试保障。GET/POST /api/admin/work-orders/{id}/transitions 分别查询、写入调整，写入需 action（PAUSE / RESUME）、reason 和 expectedRevision。后端执行 mvn test，前端 node --test test/production.test.mjs。

## 整批加工与换型后可用产能 · 两期差异复核

**共用电脑交接：** 点击「结束本次核算」清除本页凭据、输入、基线和结果。接口返回 401 或 403 时也会清除。此操作不退出原业务系统；交接前请另行退出原系统并妥善处理已下载文件。

登录 [专项业务核算](/operations.html)，核算后点击「设为基线」，调整本期明细或日期，重新核算并点击「对照两期」。同一编号忽略大小写，按结论定位恶化、改善及持续异常，展开指标即可核对待完工数量、整批数量、含换型所需分钟、窗口缺口分钟、整批多出数量。支持按变化类型筛选、导出带原值和新值的 CSV。缺失不等于整改完成，改善也可能仍待复核。

登录后 POST `/api/operations-review/movement`，提交 `{"baseline":原核算输入,"current":本期核算输入}`（两份均使用 evaluate 的请求格式，整体 256 KiB 及原解析预算）。服务端独立重算，不接受外部指定结论；无审批或业务写入。页面基线只在本次会话中暂存，重新加载后清除。

**追溯录入变化：** 对照两期时，可按编号、核算变化、录入变化联合筛选。录入对照按编号匹配，数值按十进制比较，1.00 与 1 视为相同。核对日期单列，新增和缺失不推算输入差值。CSV 按当前筛选分别列出输入和输出，差值为本期减基线。指标未变化不代表原始输入相同。

## 本次升级：整批加工与换型后可用产能

按剩余订单、整批大小、单批周期和换型分钟计算整批需求与时间缺口，不重排真实计划。

新增已认证的结构化录入工作台（`/operations.html`），支持批量核算、逐条结果依据、分级复核和CSV/完整JSON导出。结果由真实后端算法计算，不是预置演示数字。所有数值精确传递，不调用外部模型。

这是**只读核算**：不写库、不审批、不自动执行财务、签署、销毁或设备控制。输入条件满足不是执行授权。[算法、输入边界与接口说明](docs/OPERATIONS-REVIEW.md)。
## 本次升级：工序产能与排程日期预检

支持 UTF-8 CSV 文件/粘贴预检、物理行定位、批次重复业务键检查、模板下载和安全 CSV 导出。

- 需求工时超过该行可用产能。
- 结束日期不得早于开始日期。

入口：`/preflight.html`（沿用现有后端认证）。预检不写库、不执行审批，也不替代主数据存在性、库存/余额锁定及正式入库事务校验。[规则、接口与边界说明](docs/BATCH-PREFLIGHT.md)。

[简体中文](README.md) | [English](README.en.md)

> 面向离散制造企业的有限产能计划与排程社区源码版：把订单、物料、工艺、产能和交期放进同一张可执行计划。

[![Java](https://img.shields.io/badge/Java-21-1f6f5c)](backend/pom.xml) [![Vue](https://img.shields.io/badge/Vue-3-42b883)](frontend/package.json) [![MySQL](https://img.shields.io/badge/MySQL-8-4479a1)](compose.yaml) [![License](https://img.shields.io/badge/license-non--commercial-c28752)](LICENSE)

ZhuaTech APS 由 **知华科技（上海如静知华信息科技有限公司）** 研发并公开源代码，适用于个人学习高级计划排程、制造协同和 Java 前后端分离工程。知华科技官网：[https://www.zhuatech.cn/](https://www.zhuatech.cn/)。

## 排程现场

### 计划员看到的是约束，不只是甘特图

![APS 排程驾驶舱](docs/images/aps-schedule-board.png)

驾驶舱汇总今日排程量、计划达成率、准时交付率、产能冲突、资源负荷和约束异常，帮助计划员先处理真正影响交期的事项。

### 每张计划订单都有产能与物料依据

![APS 计划订单](docs/images/aps-order-plan.png)

订单台账展示产品、批次、资源组、计划数量、完成反馈、交期、优先级与执行状态；演示数据包含插单、待重排和已锁定场景。

### 执行人员用 H5 反馈现场结果

![APS 计划反馈](docs/images/aps-shopfloor-feedback.png)

现场端支持合格数、不良数、工时与备注反馈，并保留约束校验、异常呼叫和批次追溯的扩展位置。

## 计划闭环

```text
客户订单 / 预测
      ↓
需求合并 → 物料齐套 → 有限产能排程 → 计划锁定
                                    ↓
异常重排 ← 进度反馈 ← 班组执行 ← 计划下达
```

社区版包含：排程驾驶舱、计划订单、工作中心与资源负荷、约束校验、现场任务、计划反馈、异常协同、JWT 认证、MySQL/Flyway、Docker Compose 和演示模式。

## 工程技术

- 后端：Java 21、Spring Boot、Spring Security、Spring Data JPA、Flyway、MySQL 8
- 前端：Vue 3、Vue Router、Pinia、Axios、Vite，桌面管理端 + H5 执行端
- 工程包名：`cn.zhuatech.aps`
- 默认 API 前缀：`/api/aps`
- 数据库：`zhuatech_aps`

## 快速体验

```bash
cd frontend
npm install
npm run dev:demo
```

浏览器打开 `http://localhost:5173`。演示入口：计划管理端 `planner / Demo@2026`，现场协同端 `operator / Demo@2026`。

完整环境：

```bash
cp .env.example .env
# 修改数据库密码、Root 密码与 JWT_SECRET
docker compose up --build
```

## 二次开发方向

可继续扩展多工厂日历、换型矩阵、替代资源、替代料、瓶颈识别、插单模拟、冻结区、甘特拖排、排程求解器、ERP/MES/WMS/QMS 集成和消息通知。

## 使用许可

本工程仅允许个人用于非商业性的学习、研究和技术交流，**不得商用**。企业内部使用、生产部署、SaaS、客户交付、投标、收费培训、咨询实施或品牌替换均需提前获得上海如静知华信息科技有限公司书面授权，具体以 [LICENSE](LICENSE) 为准。

## 深度开发与授权

如需 APS 算法定制、制造系统集成、私有化部署或商业授权，请访问 [知华科技官网](https://www.zhuatech.cn/) 或扫码添加微信咨询：

| 微信咨询 1 | 微信咨询 2 |
| --- | --- |
| ![微信咨询二维码 1](docs/images/zhuatech-wechat-consulting.png) | ![微信咨询二维码 2](docs/images/zhuatech-wechat-consulting-2.png) |

## SEO 关键词

APS 开源、APS 源码、高级计划排程系统、有限产能排程、生产计划系统、制造排程软件、Java APS、Vue APS、知华科技、上海如静知华信息科技有限公司。

## 工作中心负荷平衡

新增 `POST /api/admin/capacity-balance`，扣除维护停机后计算有效产能，将计划工时与换型工时转换为负荷率和超负荷小时。系统会对急单锁定、批次合并和替代工作中心给出调度建议，超过 120% 时标记为 `CRITICAL`。

## 排程可行性检查

新增 `POST /api/aps/insights/schedule-feasibility`。接口从班次产能中扣除换型和计划维护时间，再结合可用加班能力判断生产任务能否落地，返回 `FEASIBLE`、`USE_OVERTIME` 或 `RESCHEDULE`，并明确产能余量或缺口，为计划员调整工单顺序提供依据。

## 订单交期承诺

新增 `POST /api/aps/insights/order-promise`，综合订单所需工时、可用及替代产能、瓶颈队列、物料齐套率和临期状态，计算可执行工时、产能缺口与承诺置信度，返回 `CONFIRM / EXPEDITE / RENEGOTIATE`。销售与计划团队可在回复客户前获得可解释的交期依据。


## 2026 企业级热度项目升级

本次根据公开仓库访问热度补充 **有限产能排程场景评估**：综合冻结区、维修、换型、物料齐套和加班上限计算可承诺数量与排程发布策略。

- 企业 API：`POST /api/enterprise/planning/finite-capacity`
- 决策输出：执行许可、量化指标、阻断/升级路线、控制清单
- 可审计性：规则确定、输入输出可留痕，并附正常与阻断场景测试
- AI 接入：预留 DeepSeek-compatible 建议层配置，AI 不直接绕过审批或改变正式业务状态

详细设计见 [企业级升级说明](docs/ENTERPRISE_UPGRADE.md)。深度开发、企业部署和系统集成请联系[知华科技（上海如静知华信息科技有限公司）](https://www.zhuatech.cn/)。
