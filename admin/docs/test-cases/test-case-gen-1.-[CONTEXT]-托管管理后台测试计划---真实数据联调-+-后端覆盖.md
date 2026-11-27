# 托管管理后台测试用例集

> **主题**：1. [CONTEXT] 托管管理后台测试计划 - 真实数据联调 + 后端覆盖  
> **项目**：ai-sqx-server 课后托管（tuoguan）— **非**酒店民宿  
> **管理端**：Vue 3 + Vite + Element Plus · `:5173` · API `http://localhost:8080`  
> **生成日期**：2026-07-16  
> **进度刷新**：2026-08-03 15:25 | hosting LINE **88.31%** | IT **126** | verify **381** | E2E **7/7** | admin API 点验 **43/43** | BUG-021 学员 list GET+POST | 详见 [`docs/测试计划执行进度.md`](../../../docs/测试计划执行进度.md)  
> **配套 JSON**：[`test-case-gen-1.-[CONTEXT]-托管管理后台测试计划---真实数据联调-+-后端覆盖.json`](./test-case-gen-1.-[CONTEXT]-托管管理后台测试计划---真实数据联调-+-后端覆盖.json)

---

## 1. 摘要

| 指标 | 数量 |
|------|------|
| 管理端页面 | 36 |
| 后端 API（去重） | 86 |
| 测试用例 | 128 |
| P0 用例 | 35 |
| P1 用例 | 58 |
| P2 用例 | 35 |

### 硬约束

- 真实 MySQL `tuoguan` + Redis `127.0.0.1:6379` db `5`
- **禁止** Mockito / `@MockBean` / H2 / 前端 mock 业务数据
- 账号来自 Seed（`admin` / `123456` + `sys_captcha`）
- 只修接口/页面错误，**不改业务语义**

### 参考文档

- [`docs/测试方案-100%覆盖率与E2E联调.md`](../../../docs/测试方案-100%覆盖率与E2E联调.md)
- [`scripts/test-plan-decision.json`](../../../scripts/test-plan-decision.json)
- E2E：`scripts/e2e/m01-auth.js` ~ `m07-page-smoke.js`

---

## 2. 页面-接口映射表

| 页面 | 路由 | eduKey | 主要 API |
|------|------|--------|----------|
| 登录 | `/login` | — | `GET /captcha.jpg` · `POST /sys/login` · `GET /sys/menu/nav` |
| 工作台 | `/dashboard` | — | `GET /dashboard/*`（10 个汇总/分析接口） |
| 学校管理 | `/schools` | schools | `POST /admin/hosting/edu/*` · org/scope 嵌套 |
| 年级管理 | `/grades` | grades | edu/* · `POST /admin/hosting/org/grade/*` |
| 班级管理 | `/classes` | classes | edu/* · `GET/POST /admin/hosting/org/class/*` |
| 教师管理 | `/teachers` | teachers | edu/* · `POST /admin/hosting/account/resetPassword` |
| 学员管理 | `/students` | students | edu/* · `GET /student/selectStudentByParentOrUserId` |
| 家长管理 | `/parents` | parents | edu/* |
| 首次缴费录入 | `/first-payment` | — | edu/page(students,services) · `POST .../payment/first-entry` |
| 续费账单录入 | `/renew-payment` | — | edu/page · `POST .../payment/renew-entry` |
| 订单中心 | `/orders` | orders | edu/page · `GET /orders/selectOrdersList` |
| 财务中心 | `/finance` | — | `cash/*` · `admin/hosting/finance/*` |
| 服务合约管理 | `/services` | services | edu/* |
| 学生考勤 | `/attendance` | attendance | edu/page · info |
| 接送记录 | `/transfer-records` | transfers | edu/page |
| 请假管理 | `/leaves` | leaves | edu/page · update |
| 作业管理 | `/homework` | homework | edu CRUD + 子模块 submitted/pending |
| 错题本管理 | `/mistake-notebook` | mistakes | edu CRUD |
| 批量录入错题 | `/mistake-notebook/batch-import` | — | class/list · edu/save(mistakes) |
| 配置管理 | `/configs` | configs | edu CRUD |
| 用户管理 | `/users` | — | `user/selectUserList` 等 compat |
| 用户详情 | `/users/:id` | — | `user/{id}` · integral · vip · student |
| 消息中心 | `/users/messages` | — | `message/*` · `cash/sendMsg` |
| 注销信息 | `/users/cancellations` | — | `message/selectMessageByType?state=4` |
| 聊天记录 | `/users/chats` | — | `admin/question/*` |
| 管理员管理 | `/system/admins` | — | `sys/user/*` · hosting/scope/campus/* |
| 角色权限 | `/system/roles` | — | `sys/role/*` |
| 菜单权限 | `/system/menus` | — | `sys/menu/*` |
| 系统配置 | `/system/configs` | — | `sys/config/*` · `file/upload` |
| 升级配置 | `/system/upgrades` | — | `appinfo/*` |
| 帮助中心 | `/content/help-center` | — | `admin/helpCategory/*` · `admin/helpArticle/*` |
| 城市管理 | `/content/cities` | — | `city/*` |
| 首页装修 | `/content/decorations` | — | `banner/*` |

### API 分层说明

| 前缀 | 包/控制器 | 用途 |
|------|-----------|------|
| `/admin/hosting/**` | `com.sqx.app.hosting.admin.controller.*` | 托管核心：edu/org/payment/dashboard/scope/finance/account |
| `/dashboard/**` | `AdminDashboardCompatController` | 工作台兼容层（前端 dashboard.js 调用） |
| `/sys/**` | `sqx-system` | 登录/RBAC/系统配置 |
| `/user` · `/message` · `/cash` · `/banner` · `/city` 等 | `admin.compat.*` | 遗留 compat 接口 |

---

## 3. 业务测试链路（Mermaid）

### 3.1 总览：Phase 0~5 与模块关系

```mermaid
flowchart TB
  subgraph Phase0["Phase 0 基建"]
    SEED[ADM-SEED]
    E2E_LIB[E2E lib/adminLogin]
    JACOCO[JaCoCo hosting includes]
  end

  subgraph Phase1["Phase 1 M01~M03"]
    M01[M01 Auth]
    M02[M02 Org]
    M03[M03 AdminEdu]
  end

  subgraph Phase2["Phase 2 M07 冒烟"]
    M07[M07 PageSmoke + EXT]
  end

  subgraph Phase3["Phase 3 写路径 J2~J5"]
    J2[建班]
    J3[建学员]
    J4[首缴]
    J5[续费]
  end

  subgraph Phase4["Phase 4 后端 IT"]
    IT_ORG[AdminHostingOrgServiceImpl]
    IT_EDU[AdminHostingEduServiceImpl]
    IT_PAY[AdminFirst/RenewPayment]
    IT_DASH[AdminHostingDashboard]
    IT_FIN[AdminHostingFinance]
    IT_SCOPE[AdminHostingScope]
  end

  subgraph Phase5["Phase 5 归档"]
    ARCHIVE[docs/test-reports]
  end

  SEED --> M01 --> M02 --> M03 --> M07
  M07 --> J2 --> J3 --> J4 --> J5
  M03 --> IT_ORG & IT_EDU
  J4 --> IT_PAY
  M03 --> IT_DASH
  J5 --> IT_FIN
  M01 --> IT_SCOPE
  IT_ORG & IT_EDU & IT_PAY & IT_DASH & IT_FIN --> ARCHIVE
  M07 --> ARCHIVE
```

### 3.2 F2~F4 核心业务链（组织 → 人员 → 缴费）

```mermaid
sequenceDiagram
  actor Admin as 管理端 admin:5173
  participant API as 后端 :8080
  participant DB as MySQL tuoguan

  Admin->>API: POST /sys/login (captcha)
  API->>DB: 校验 sys_captcha + sys_user
  API-->>Admin: token

  Admin->>API: edu/save module=schools
  API->>DB: 学校入库
  Admin->>API: org/grade/create + edu/save module=classes
  API->>DB: 年级/班级

  Admin->>API: edu/save module=teachers/students/parents
  API->>DB: 人员与关联

  Admin->>API: edu/save module=services
  API->>DB: 服务合约
  Admin->>API: payment/first-entry
  API->>DB: 账单/订单
  Admin->>API: payment/renew-entry
  API->>DB: 续费账单

  Admin->>API: edu/page module=orders
  Admin->>API: cash/payMoney 或 hosting/finance/*
  API-->>Admin: 财务汇总
```

### 3.3 F5 教务日常 + 三端闭环

```mermaid
flowchart LR
  T[老师端 uni-app] -->|考勤/作业/请假| API[hosting teacher API]
  P[家长端 uni-app] -->|请假/作业/缴费| API
  API --> DB[(tuoguan)]
  A[管理端 admin] -->|edu/page 各 module| API
  A --> V1[/attendance]
  A --> V2[/leaves]
  A --> V3[/homework]
  A --> V4[/mistake-notebook]
  A --> V5[/transfer-records]
```

---

## 4. 测试用例表（按模块）

### 4.1 认证与基建（P0）

| ID | 名称 | 类型 | 优先级 | 关联 API |
|----|------|------|--------|----------|
| tc-001 | ADM-SEED 后 admin 可登录 | API | P0 | `POST /sys/login` |
| tc-002 | 验证码图片可加载 | UI | P0 | `GET /captcha.jpg` |
| tc-004 | 登录成功跳转工作台 | E2E | P0 | `/sys/login` · `/sys/menu/nav` |
| tc-005 | M01 脚本三端登录 | E2E | P0 | m01-auth.js |
| tc-059 | ADM-NOMOCK 无 mock | API | P0 | verify-no-mock.js |
| tc-064 | Sys 验证码 IT | API | P0 | UT-ADMIN-AUTH |

### 4.2 组织与范围 M02（P0~P1）

| ID | 名称 | 类型 | 优先级 |
|----|------|------|--------|
| tc-010 | M02 org API 全绿 | API | P0 |
| tc-011~tc-014 | 学校 CRUD + 嵌套年级 | E2E/API | P0 |
| tc-017 | AdminHostingOrgServiceImpl IT | API | P0 |
| tc-018 | 校区 scope CRUD | API | P1 |
| tc-123 | Phase3 J2 建班手测 | E2E | P0 |

### 4.3 教务人员 M03（P0~P1）

| ID | 名称 | 类型 | 优先级 |
|----|------|------|--------|
| tc-019 | M03 edu/page 核心 module | API | P0 |
| tc-020~tc-025 | 教师/学员/家长 CRUD | E2E/UI | P0~P1 |
| tc-026 | AdminHostingEduServiceImpl IT | API | P0 |
| tc-124 | Phase3 J3 建学员 | E2E | P0 |

### 4.4 缴费与财务（P0~P1）

| ID | 名称 | 类型 | 优先级 |
|----|------|------|--------|
| tc-027~tc-032 | 合约/首缴/续费 + Payment IT | E2E/API | P0 |
| tc-033~tc-036 | 订单/财务/Finance IT | UI/API | P1 |
| tc-086 | 跨端缴费账单一致 | E2E | P0 |
| tc-125 | Phase3 J4/J5 首缴续费 | E2E | P0 |

### 4.5 日常教务（P1）

| ID | 名称 | 页面 |
|----|------|------|
| tc-037 | 考勤筛选 | `/attendance` |
| tc-038 | 接送记录 | `/transfer-records` |
| tc-039 | 请假管理 | `/leaves` |
| tc-040 | 作业 CRUD | `/homework` |
| tc-041~tc-042 | 错题/批量导入 | `/mistake-notebook` |
| tc-084~tc-085 | 三端闭环 | 跨端 |

### 4.6 工作台 Dashboard（P0~P1）

| ID | 名称 | API |
|----|------|-----|
| tc-006~tc-008 | 页面 KPI + M03 dashboard | `/dashboard/*` |
| tc-009 | DashboardServiceImpl IT | UT-ADMIN-DASH |
| tc-078 | 趋势与账单分布 | trend · bill-status |

### 4.7 用户 / 消息 / 系统 / 内容（P1~P2）

| ID | 模块 | 页面 |
|----|------|------|
| tc-044~tc-048 | 用户中心 | `/users` · messages · chats · cancellations |
| tc-049~tc-052 | 系统管理 | `/system/*` |
| tc-053~tc-055 | 内容运营 | help · cities · decorations |

### 4.8 E2E 冒烟与结项（P0）

| ID | 名称 | 脚本/验收 |
|----|------|-----------|
| tc-056 | M07 核心路由冒烟 | m07-page-smoke.js |
| tc-057 | M07-EXT 扩展路由 | ADM-M07-EXT |
| tc-058 | ADM-WRITE-E2E 主链路 | 建班→学员→首缴 |
| tc-081 | 全页面无红错巡检 | Phase 2 |
| tc-099 | run-all E2E | run-all.js |
| tc-100 / tc-128 | 报告归档 | Phase 5 |

### 4.9 后端覆盖率 Phase 4（P0）

| UT 任务 | Service 包 | 对应用例 |
|---------|------------|----------|
| UT-ADMIN-AUTH | sqx-system login | tc-064 |
| UT-ADMIN-ORG | AdminHostingOrgServiceImpl | tc-017 |
| UT-ADMIN-EDU | AdminHostingEduServiceImpl | tc-026 |
| UT-ADMIN-PAY | AdminFirst/RenewPaymentServiceImpl | tc-030 · tc-032 |
| UT-ADMIN-DASH | AdminHostingDashboardServiceImpl | tc-009 |
| UT-ADMIN-FIN | AdminHostingFinanceServiceImpl | tc-036 |
| UT-ADMIN-SCOPE | AdminHostingScopeServiceImpl | tc-018 · tc-089 |
| UT-ADMIN-COMPAT | admin.compat.* | tc-063 |
| JaCoCo 100% | hosting 包 | tc-082 · tc-083 · tc-127 |

---

## 5. 业务流与用例映射

| 业务流 | 说明 | 用例 ID |
|--------|------|---------|
| F1 认证与基建 | Seed · 登录 · 无 mock | tc-001 · tc-004 · tc-005 · tc-059 · tc-064 |
| F2 组织搭建 J2 | 学校→年级→班级 | tc-011~014 · tc-016~017 · tc-123 |
| F3 人员建档 J3 | 师/生/家长 | tc-020~026 · tc-124 |
| F4 缴费闭环 J4/J5 | 合约→首缴→续费→财务 | tc-027~034 · tc-086 · tc-125 |
| F5 日常教务 | 考勤/接送/请假/作业/错题 | tc-037~042 · tc-084~085 |
| F6 工作台 | Dashboard 分析 | tc-006~009 · tc-078 · tc-110 |
| F7 用户运营 | 用户/消息/内容 | tc-044~047 · tc-053~055 |
| F8 系统治理 | RBAC/配置/scope | tc-049~052 · tc-066 · tc-089 |
| F9 E2E 结项 | M07 · run-all · 归档 | tc-056~057 · tc-081 · tc-099~100 · tc-128 |
| F10 后端覆盖 | Admin* IT · JaCoCo | tc-009 · tc-017 · tc-026 · tc-030 · tc-032 · tc-036 · tc-063 · tc-082~083 · tc-127 |

---

## 6. 执行建议（不在本任务执行）

### 6.1 环境准备

```powershell
# 1. Seed
.\scripts\seed-hosting-e2e.ps1

# 2. 后端
# 启动 sqx-application :8080，库 tuoguan

# 3. 管理端
cd admin
npm run dev   # :5173
```

### 6.2 推荐执行顺序

1. `node scripts/verify-no-mock.js`（tc-059）
2. `node scripts/e2e/m01-auth.js` → `m02-org.js` → `m03-admin-edu.js` → `m07-page-smoke.js`
3. 手测 Phase3 写路径：tc-123 · tc-124 · tc-125
4. `mvn -pl sqx-application -am clean verify`（Phase 4）
5. `node scripts/e2e/run-all.js` + 归档 `docs/test-reports/`

### 6.3 缺陷登记

失败用例记录至 [`docs/测试与联调问题清单.md`](../../../docs/测试与联调问题清单.md)，包含：用例 ID、路由、API、期望/实际、是否已修复。

---

## 7. 扫描说明

| 来源 | 方法 |
|------|------|
| 管理端页面 | `admin/src/router/routes.js` + 各 View 组件 import API |
| 托管 API | `admin/src/api/modules/*` + `com.sqx.app.hosting.admin/**` Controller |
| Compat API | `admin.compat.controller.*` + 前端 finance/user/message 等模块 |
| E2E 已有覆盖 | `scripts/e2e/m01~m07` 与 `docs/test-reports/e2e-*.json` |

**说明**：用例文档初稿生成于 2026-07-16；执行进度以仓库根目录 `docs/测试计划执行进度.md` 为准（2026-07-27：覆盖率 **88.38%** 冲刺中、E2E 已全绿、admin-ui-click 22/22）。
