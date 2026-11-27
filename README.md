<div align="center">

# **省钱兄JAVA学生托管全套开源系统（JAVA+Uni-app+Vue3）**

**服务端 · 管理端 · 家长端 · 教师端**

[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![JDK](https://img.shields.io/badge/JDK-1.8-orange.svg)](docs/服务端-运行教程.md)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-2.6.11-6DB33F.svg)](docs/服务端-运行教程.md)
[![Vue](https://img.shields.io/badge/Vue-3-42b883.svg)](docs/管理端-运行教程.md)
[![uni-app](https://img.shields.io/badge/uni--app-家长端%20%2F%20教师端-2b9939.svg)](docs/家长端-运行教程.md)

面向课后托管场景：家长看考勤、作业、缴费与家校沟通；教师做签到、接送核验、作业批改与错题；管理端维护校区、班级、学员与账单。  
开源为生态，服务才是根基。欢迎各位开发者一同交流。

</div>

---
⭐ 如果觉得项目不错，请点击右上角 Star 收藏支持！您的 Star 是我们持续开源迭代的最大动力！

## **1. 项目简介**

**省钱兄JAVA学生托管全套开源系统**是一套覆盖托管机构日常运营的业务系统，采用前后端分离架构，**服务端、管理端、家长端、教师端**全套代码开源。

服务端基于 **Spring Boot 2.6.11**（**Java 8**）构建，负责接口、数据库，以及短信、文件存储、支付、WebSocket 等外部能力。  
管理端基于 **Vue 3** 开发，供机构运营在电脑浏览器中维护学校 / 校区、教师、班级、学员、家长、考勤、作业、错题、订单与系统配置。  
家长端、教师端均为独立 **uni-app** 应用：家长端在 `hosting`，教师端在 `hosting-teacher`，可分别运行到手机网页和微信小程序。

本仓库为服务端、管理端、家长端、教师端全套源码。

- **官方网站**：[https://www.xiansqx.com](https://www.xiansqx.com)
- **开源计划**：[https://opensource.xiansqx.cn](https://opensource.xiansqx.cn)
- **官方文档**：[功能说明与运行教程](docs/服务端-运行教程.md)
- **Gitee 仓库**：[https://gitee.com/maxiaodong1996/sqx-tuoguan.git](https://gitee.com/maxiaodong1996/sqx-tuoguan.git)
- **GitHub 仓库**：[https://github.com/yuyang7816/sqx-tuoguan.git](https://github.com/yuyang7816/sqx-tuoguan.git)

## **2. 移动端界面预览**

### **2.1 家长端**

<div align="center">

| 首页 | 作业 | 聊天 | 孩子 | 我的 |
| :---: | :---: | :---: | :---: | :---: |
| <img src="https://tu.mianyazuju.com/2026/11/05/a929e4a0-b2d7-44b5-9881-b91c1a28c21b.png" width="160" alt="首页" /> | <img src="https://tu.mianyazuju.com/2026/11/05/cc43d917-3edf-4085-86d8-44384156df88.png" width="160" alt="作业" /> | <img src="https://tu.mianyazuju.com/2026/11/05/c95f878c-9581-4b29-99a3-ce40a8cfd99f.png" width="160" alt="聊天" /> | <img src="https://tu.mianyazuju.com/2026/11/05/854f9848-d15d-4831-ae77-b697f3d5f152.png" width="160" alt="孩子" /> | <img src="https://tu.mianyazuju.com/2026/11/05/564954e2-61b9-429e-8cf4-a51a77cc1ecb.png" width="160" alt="我的" /> |

</div>

### **2.2 教师端**

<div align="center">

| 工作台 | 学员 | 消息 | 聊天 | 我的 |
| :---: | :---: | :---: | :---: | :---: |
| <img src="https://tu.mianyazuju.com/2026/11/05/c7e953cd-5b7f-40ba-8b05-50cc2ea076a8.png" width="160" alt="工作台" /> | <img src="https://tu.mianyazuju.com/2026/11/05/195cbdba-aac0-4c2a-83a5-5bedc9b9c564.png" width="160" alt="学员" /> | <img src="https://tu.mianyazuju.com/2026/11/05/96b89939-4168-4d30-9615-c09d637bb708.png" width="160" alt="消息" /> | <img src="https://tu.mianyazuju.com/2026/11/05/8032f593-040f-4b11-b20a-ecb143cd074d.png" width="160" alt="聊天" /> | <img src="https://tu.mianyazuju.com/2026/11/05/9be56499-398c-4c13-aa82-4e2f69bf828d.png" width="160" alt="我的" /> |

</div>

## **3. 开源说明**

> **【省钱兄科技｜学生托管开源】**
>
> 本项目采用 **Apache 2.0** 许可协议，源码供学习、技术研究、商业使用、二次开发与参考使用。  
> **开源为生态，服务才是根基；** 欢迎各位开发者一同交流。

## **4. 快速开始**

建议顺序：**先服务端，再管理端，最后家长端 / 教师端。** 两端 App 都要等服务端已经启动，才能登录和加载数据。

### **4.1 服务端**

安装 JDK 8、Maven、MySQL 8、Redis。新建数据库 `tuoguan`，导入 [`ai-sqx-server/sql/tuoguan.sql`](ai-sqx-server/sql/tuoguan.sql)，再启动服务端（端口 **9135**，路径 `/sqx_fast`）。  
详细步骤见 [服务端运行教程](docs/服务端-运行教程.md)。

### **4.2 管理端**

安装 Node.js 18 或更高版本，在 `admin` 里执行安装并启动。  
详细步骤见 [管理端运行教程](docs/管理端-运行教程.md)。

### **4.3 家长端**

用 HBuilderX 打开 `hosting`，运行到浏览器。底部五个 Tab：**首页、作业、聊天、孩子、我的**。  
详细步骤见 [家长端运行教程](docs/家长端-运行教程.md)。

### **4.4 教师端**

用 HBuilderX 打开 `hosting-teacher`，运行到浏览器。底部五个 Tab：**工作台、学员、消息、聊天、我的**。  
详细步骤见 [教师端运行教程](docs/教师端-运行教程.md)。

后台演示账号：**admin** / **123456**。  
家长端、教师端账号由管理端创建（两端均不可自助注册）。地图、短信、微信、支付等密钥已从开源包中去掉，对应功能需要自行申请。申请入口写在 [家长端功能说明](docs/家长端-功能说明.md) 末尾。

## **5. 文档**

| 想做的事 | 打开哪一份 |
|---|---|
| 把服务端跑起来 | [服务端运行教程](docs/服务端-运行教程.md) |
| 看服务端能做什么 | [服务端功能说明](docs/服务端-功能说明.md) |
| 把管理端跑起来 | [管理端运行教程](docs/管理端-运行教程.md) |
| 看管理端能做什么 | [管理端功能说明](docs/管理端-功能说明.md) |
| 把家长端跑起来 | [家长端运行教程](docs/家长端-运行教程.md) |
| 看家长端能做什么 | [家长端功能说明](docs/家长端-功能说明.md) |
| 把教师端跑起来 | [教师端运行教程](docs/教师端-运行教程.md) |
| 看教师端能做什么 | [教师端功能说明](docs/教师端-功能说明.md) |

## **6. 目录结构**

仓库根目录放四端代码、说明和协议。编译出来的 `target`、`dist`、`unpackage`、`node_modules` 是运行时生成的，不需要改。

### **6.1 仓库根目录**

| 路径 | 是什么 |
|---|---|
| `ai-sqx-server` | **服务端**。接口、短信、文件存储、支付、WebSocket 等能力都在这里 |
| `admin` | **管理端**。运营人员在电脑浏览器里打开的后台 |
| `hosting` | **家长端**。首页 / 作业 / 聊天 / 孩子 / 我的 |
| `hosting-teacher` | **教师端**。工作台 / 学员 / 消息 / 聊天 / 我的 |
| `ai-sqx-server/sql/tuoguan.sql` | 要导入的完整数据库，库名与配置文件一致 |
| `docs` | 四端的功能说明和运行教程 |
| `LICENSE` | Apache License 2.0 全文 |

### **6.2 服务端 `ai-sqx-server`**

| 路径 | 是什么 |
|---|---|
| `sqx-application` | 启动入口。主程序在 `SqxApplication.java`，数据库和 Redis 配置在 `src/main/resources` |
| `sqx-modules/sqx-app` | 托管业务。考勤、请假、接送、作业、错题、账单、家校沟通等都在这里 |
| `sqx-modules/sqx-system` | 管理端登录、管理员、角色、菜单、字典、系统配置、操作日志 |
| `sqx-modules/sqx-generator` | 按数据表生成代码的工具，日常运行用不到 |
| `sqx-common/*` | 公共组件：Web、MyBatis、Redis、Shiro、短信、文件、支付、文档、WebSocket 等 |
| `sql/tuoguan.sql` | 全量库脚本 |

### **6.3 管理端 `admin`**

| 路径 | 是什么 |
|---|---|
| `src/views/education` | 学校、教师、班级、年级、学员、家长、考勤、接送、请假、作业、错题、订单、缴费录入等 |
| `src/views/finance` | 财务中心 |
| `src/views/content` | 帮助中心、城市管理 |
| `src/views/decoration` | 首页装修（轮播等） |
| `src/views/system` | 管理员、角色、菜单、系统配置、升级配置 |
| `src/views/user` | 用户列表、消息中心、聊天记录、注销中心 |
| `src/api` | 每个页面调用服务端的接口 |
| `src/router` | 页面地址和菜单对应关系 |
| `.env.development` | 开发时服务端地址 |

### **6.4 家长端 `hosting`**

| 路径 | 是什么 |
|---|---|
| `pages` | 底部五个主入口：首页、作业、聊天、孩子、我的，以及登录等 |
| `packageCenter` | 考勤、请假、缴费、接送码、错题本、消息、资料、帮助反馈等分包 |
| `common` | 接口地址、登录态、托管业务请求、上传等公共逻辑 |
| `components` | 页面里重复使用的组件 |
| `static` | 图标、默认图片 |
| `uni_modules` | 界面组件库（含 **uView Plus**） |
| `pages.json` | 有哪些页面、底部导航怎么排 |
| `manifest.json` | 应用名称「托管」、微信小程序 AppId |

### **6.5 教师端 `hosting-teacher`**

| 路径 | 是什么 |
|---|---|
| `pages` | 底部五个主入口：工作台、学员、消息、聊天、我的，以及登录等 |
| `packageWork` | 考勤、接送、请假审批、作业布置与批改、错题管理 |
| `packageStudent` | 录入学员、学员档案、错题本 |
| `packageMessage` | 聊天详情、通知公告 |
| `packageMy` | 资料、班级管理、帮助反馈、设置等 |
| `common` | 接口地址、登录态、教师业务请求等 |
| `pages.json` | 有哪些页面、底部导航怎么排 |
| `manifest.json` | 应用名称「托管教师端」 |

## **7. 核心特性与技术栈**

### **7.1 核心特性**

· **家长端五 Tab：首页 / 作业 / 聊天 / 孩子 / 我的**  
· **教师端五 Tab：工作台 / 学员 / 消息 / 聊天 / 我的**  
· **考勤查询、请假申请与教师审批**  
· **离托接送二维码与教师核验**  
· **作业布置、提交、批改与错题本（含同款错题 AI）**  
· **家校单聊、系统通知与业务提醒**  
· **首次缴费由管理端录入；家长端处理续费账单在线支付**  
· **管理端维护校区、班级、教师、学员、家长、订单与系统配置**

每项怎么用，见 [家长端功能说明](docs/家长端-功能说明.md)、[教师端功能说明](docs/教师端-功能说明.md)、[管理端功能说明](docs/管理端-功能说明.md)、[服务端功能说明](docs/服务端-功能说明.md)。

版本以仓库里的配置文件为准。没写死版本号的，按运行教程安装对应大版本即可。

### **7.2 服务端**

| 类别 | 技术 | 版本 | 用来做什么 |
|---|---|---|---|
| 语言 | **Java** | **1.8** | 整个服务端。不能换成 11 或 17 |
| 框架 | **Spring Boot** | **2.6.11** | 提供网页接口，端口 `9135`，路径 `/sqx_fast` |
| 构建 | **Maven** | 3.6 及以上 | 下载依赖、编译、启动 |
| 数据库 | **MySQL** | 8.0 及以上 | 业务数据。库名 `tuoguan`，脚本是 `ai-sqx-server/sql/tuoguan.sql` |
| 数据库访问 | **MyBatis-Plus** | 3.5.3.2 | 读写表 |
| 连接池 | **Druid** | 随项目 | 管理数据库连接 |
| 缓存 | **Redis**、**Redisson** | Redis 5.0 及以上，Redisson 3.18.0 | 登录状态、验证码 |
| 管理端登录 | **Apache Shiro** | 1.4.0 | 后台账号、角色、菜单权限 |
| App 端登录 | **JWT**（jjwt） | 0.9.1 | 家长 / 教师登录后的凭证 |
| 接口文档 | **Knife4j** | 4.x | 浏览器打开 `doc.html` 查看接口 |
| 对象存储 | 本地 / 阿里云 OSS / 腾讯云 COS | 随文件模块 | 按系统配置切换 |
| 实时消息 | **WebSocket** | 随项目 | 家校聊天推送 |

### **7.3 管理端**

| 类别 | 技术 | 版本 | 用来做什么 |
|---|---|---|---|
| 运行环境 | **Node.js** | 18 及以上 | 安装依赖、启动开发网站 |
| 页面框架 | **Vue** | 3.5 | 后台每一个页面 |
| 构建 | **Vite** | 5.4 | 开发时热更新，默认端口 `5173` |
| 界面组件 | **Element Plus** | 2.11 | 表格、表单、弹窗、菜单 |
| 页面跳转 | **Vue Router** | 4.5 | 登录页、工作台和各业务页的地址 |
| 状态 | **Pinia** | 3.0 | 记住是否已登录、当前主题 |
| 请求 | **Axios** | 1.9 | 把操作发给服务端 |
| 图表 | **ECharts** | 6.1 | 数据统计页上的图 |

### **7.4 家长端 / 教师端**

| 类别 | 技术 | 版本 | 用来做什么 |
|---|---|---|---|
| 框架 | **uni-app** | 用 HBuilderX 打开 | 同一套页面可运行到浏览器、微信小程序 |
| 开发工具 | **HBuilderX** | 正式版 | 编译并运行到 Chrome 或微信开发者工具 |
| 界面组件 | **uView Plus** | 随 `uni_modules` | 按钮、输入框、轮播、弹窗 |
| 浏览器预览 | H5 | 由 HBuilderX 分配端口 | 电脑上看家长端 / 教师端 |
| 微信小程序 | 微信开发者工具 | 可选 | 要自己的小程序 AppId 才能真机预览 |

## **8. 开源协议**

<div align="center">

本仓库使用 **Apache License 2.0**

全文见 [LICENSE](LICENSE)

</div>

## **9. 社区与支持**

运行、二次开发或商务合作，可以扫码联系 **省钱兄科技**。

使用过程中如果接口起不来、页面打不开，先按本文 **4. 快速开始** 和 `docs` 里的运行教程排查。地图、短信、微信、支付等密钥需要自行申请，申请入口在 [家长端功能说明](docs/家长端-功能说明.md) 末尾。仍解决不了时，再扫下面的码说明你的环境和报错。

当前项目正在测试中，如遇到 BUG，可自行修复或者留言反馈，我们将第一时间进行版本迭代。
欢迎一起交流学习。开源是把源码开放出来，具体落地、定制和长期维护仍由服务来承接。

<div align="center">

<img src="docs/images/community-qr.jpg" alt="省钱兄科技二维码" width="220" />

**省钱兄科技**

</div>
