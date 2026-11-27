# 项目术语表（唯一权威，AI 必须遵守）

> 描述需求、写代码、提交 Git、写文档时 **只能使用下表术语**，禁止自造别名（否则 AI 会全仓库误搜浪费 Token）。

| 术语 ID | 中文名 | 目录/路径 | 禁止使用 |
|---------|--------|-----------|----------|
| server | 服务端 / 后端 | `server/` | backend、api-service |
| admin | 管理端 | `admin/` | web、后台、manage |
| uniapp | 用户端 / 移动端 | `uniapp/` | user、client、app、h5（除非指 H5 构建） |

## 工作区 ID 对照

任务 `workspaceId` 与上表 **必须一致**。说「用户端」即指 `uniapp`，说「管理端」即指 `admin`。

## 依赖顺序

全栈功能开发顺序：**server → admin → uniapp**（先接口，再管理端，再移动端）。