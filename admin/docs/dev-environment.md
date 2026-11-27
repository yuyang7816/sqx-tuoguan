# 开发环境清单（AI 方案与构建必须以此为准）

> 未列出的工具/中间件 **视为不存在**，禁止在方案或代码中依赖。

## 已安装 / 必须使用

| 工具 | 版本要求 | 说明 |
|------|----------|------|
| JDK | **1.8**（禁止 11/17/20+） | server 构建与 `mvn test` 仅用 1.8 |
| Maven | 3.6+ | 在 `server/` 目录执行 |
| Node.js | _填写，如 18.x_ | admin / uniapp 构建 |
| MySQL | _填写_ | 本地开发库 |

### JAVA_HOME（Windows 示例）

```
JAVA_HOME=C:\Program Files\Java\jdk1.8.0_xxx
```

执行 Java 命令前确认：`java -version` 输出含 `1.8` 或 `8.`。

## 明确没有（禁止写入方案）

- [ ] Docker / docker-compose
- [ ] Redis
- [ ] RabbitMQ / Kafka
- [ ] Kubernetes
- [ ] 其他：___________

## 验收命令约定

| 端 | 目录 | 命令 |
|----|------|------|
| server | `server/` | `mvn test -q`（JDK 1.8） |
| admin | `admin/` | `npm run build` |
| uniapp | `uniapp/` | `npm run build` |