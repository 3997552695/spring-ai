# 数据看板模块（成员 B）测试说明

- 后端分支：`feature/dashboard`（`D:\test`）
- 前端分支：`feature/dashboard`（`D:\Program Files\vue`）
- 接口前缀：`/dashboard`
- 数据库：`agent_08_03`，只读 `customer` / `orders` / `sales` 三张表

## 一、改动文件

后端：

- `src/main/java/com/hqyj/dashboard/DashboardController.java`
- `src/main/java/com/hqyj/dashboard/DashboardService.java`
- `db/modules/dashboard.sql`（只读校验 SQL，不含 DDL）
- `db/modules/dashboard/TEST.md`

前端：

- `src/views/dashboard/DashboardView.vue`
- `src/views/dashboard/DashboardChart.vue`

未修改任何共享文件（`pom.xml`、`application.yml`、`AiConfig.java`、`OfficeAgentService.java`、`CorsConfig.java`、`db/init.sql`、`package.json`、`package-lock.json`、`router/index.js`、`Chat.vue`）。

## 二、需要 Git 负责人接入的共享文件

### 1. 前端依赖 `package.json`

页面使用 ECharts 6（当前本地验证版本 `6.1.0`）。请负责人执行：

```bash
npm install echarts
```

即把下面这行加入 `dependencies`：

```json
"echarts": "^6.1.0"
```

说明：`DashboardChart.vue` 已按模块引入 `echarts/core`、`LineChart`、`BarChart`、`GridComponent`、`TooltipComponent`、`AxisPointerComponent`、`CanvasRenderer`，没有引入完整包。ECharts 通过异步组件加载，不进入聊天页主包。

### 2. 前端路由 `src/router/index.js`

请负责人加入以下两处：

```js
import DashboardView from "@/views/dashboard/DashboardView.vue";
```

```js
{ path: "/dashboard", component: DashboardView, meta: { requiresAuth: true } },
```

> 本分支未提交这两处改动，避免修改共享文件。接入后 `/dashboard` 页面即可访问。

## 三、启动步骤

### 1. MySQL

数据库连接沿用 `application.yml` 中的 `root / 1234`、端口 `3306`。确认库已初始化：

```bash
mysql -uroot -p1234 < db/init.sql
```

只读校验本模块使用的字段和聚合结果：

```bash
mysql -uroot -p1234 --default-character-set=utf8mb4 --table < db/modules/dashboard.sql
```

预期能看到 `customer` / `orders` / `sales` 的 `DESC` 结果，以及 8 组聚合查询结果。

> 本机验证说明：`D:\soft\mysql-8.3.0-winx64` 原先没有 `data` 目录，也没有注册 Windows 服务。验证时已初始化数据目录并导入 `db/init.sql`（root 密码 `1234`）。它不是服务，需要手动启动：
>
> ```bat
> cd /d D:\soft\mysql-8.3.0-winx64
> bin\mysqld.exe --basedir="D:/soft/mysql-8.3.0-winx64" --datadir="D:/soft/mysql-8.3.0-winx64/data" --port=3306 --console
> ```

### 2. Redis

看板接口本身不读写 Redis，但项目其他模块（登录、聊天记忆）需要。启动 Redis 并确认 `6379` 可连接：

```bash
redis-cli ping
# PONG
```

> 本机未检测到 `redis-cli` / `redis-server`。看板接口不依赖 Redis，后端可以正常启动并访问；但邮箱登录、验证码和聊天记忆需要 Redis。若只验证看板且没有 Redis，可临时把 `/dashboard` 路由的 `meta: { requiresAuth: true }` 去掉（本地验证后还原，不要提交）。

### 3. 后端

必须使用 JDK 21。若 `mvn -version` 显示 Java 8，请先修正 `JAVA_HOME`（Windows 示例）：

```bat
set JAVA_HOME=C:\Program Files\Java\jdk-21.0.10
mvn spring-boot:run
```

或打包后运行：

```bash
mvn -DskipTests package
java -jar target/spring-ai-demo-1.0.0.jar
```

`application.yml` 中的 `${MAIL_USERNAME}`、`${MAIL_PASSWORD}`、`${OPENAI_API_KEY}` 必须能解析，否则应用启动失败。仅测试看板时可用占位值（邮件与 AI 功能不要使用）：

```bat
set MAIL_USERNAME=test@qq.com
set MAIL_PASSWORD=dummy
set OPENAI_API_KEY=dummy-key
mvn spring-boot:run
```

看到 `Started MyApp` 即启动成功，端口 `8080`。

### 4. 前端

```bash
cd "D:\Program Files\vue"
npm install
npm install echarts   # 负责人接入依赖后可省略
npm run dev
```

端口固定 `5173`。

## 四、curl 示例

看板聚合接口（公开只读，不需要 token）：

```bash
curl -s http://localhost:8080/dashboard/overview
```

格式化查看（已安装 jq 时）：

```bash
curl -s http://localhost:8080/dashboard/overview | jq .
```

返回结构：

```json
{
  "summary": {
    "totalSales": 36525800.0,
    "totalOrders": 63690,
    "totalQuantitySold": 79190,
    "totalCustomers": 100,
    "averageOrderValue": 573.49
  },
  "salesTrend": [{ "month": "2023-01", "sales": 2582000.0, "orders": 4380, "quantity": 5440 }],
  "categorySales": [{ "category": "智能家居", "sales": 3190000.0, "orders": 2100 }],
  "ordersTrend": [{ "month": "2023-07", "orders": 1, "amount": 299.0 }],
  "paymentMethods": [{ "method": "支付宝", "orders": 48, "amount": 247040.0 }],
  "customerGender": [{ "gender": "男", "count": 53 }],
  "customerAge": [{ "range": "25岁以下", "count": 1 }],
  "topCustomers": [{ "userId": 29, "username": "吴伟", "totalSpent": 2140.7, "orderCount": 13 }]
}
```

> 数组只示例第一项，实际返回完整数据。

## 五、页面操作步骤

1. 打开 `http://localhost:5173/login`，用邮箱验证码登录（或使用已有登录态）。
2. 访问 `http://localhost:5173/dashboard`（需负责人已接入路由）。
3. 检查 KPI、6 张图表和 Top 10 客户表格。
4. 鼠标悬停折线图、柱状图查看 tooltip。
5. 点击「刷新数据」，确认数字刷新且不闪烁。
6. 缩放浏览器窗口，确认图表自适应。
7. 点击「返回对话」回到 `/`。

## 六、预期结果

基于当前 `db/init.sql` 的种子数据：

| 指标 | 预期值 |
| --- | --- |
| 销售总额 | `¥36,525,800` |
| 订单总数 | `63,690` |
| 累计销售件数 | `79,190` |
| 客户总数 | `100` |
| 平均客单价 | `¥573.49` |

- 月度销售额趋势：`2023-01` 至 `2023-12` 共 12 个点，`2023-09` 最高（`3,604,000`）。
- 品类 Top 10：第一为「智能家居」`3,190,000`。
- 月度订单趋势：`2023-07` 至 `2024-01` 共 7 个月。
- 支付方式：支付宝 48 笔、微信支付 37 笔、银行卡 15 笔。
- 客户性别：男 53、女 47。
- 客户年龄：25 岁以下 1、25-34 岁 51、35-44 岁 45、45 岁及以上 3。
- Top 客户：第 1 名吴伟（`¥2,140.7`，13 单），第 2 名陈静（`¥2,100`，12 单）。

## 七、构建与验证记录

- 后端：`mvn -o -DskipTests compile` 通过（JDK 21，已生成 `DashboardService.class` / `DashboardController.class`）。
- 前端：临时接入路由后 `npm run build` 通过；`DashboardView` 与 ECharts 图表组件正常编译，ECharts 被拆为独立异步 chunk。
- 接口：本地初始化 MySQL 8.3、导入 `db/init.sql` 后，`/dashboard/overview` 的 SQL 与返回字段已按上表核对，CORS 返回 `Access-Control-Allow-Origin: http://localhost:5173`。
- 页面：本地启动后端与 Vite 后，用 Edge headless 渲染 `/dashboard`，确认 6 个图表 canvas、KPI 与 Top 10 客户表格均正常显示；验证后已还原临时路由改动。
- 测试完成后已还原 `src/router/index.js`，共享文件无提交。

## 八、风险与说明

1. 看板接口是全体经营数据的只读聚合，不依赖当前用户，因此没有校验 `token`；其中 `topCustomers` 会返回客户姓名和消费额。页面路由仍要求登录，但接口本身可被直接访问。若后续要求仅管理员可访问，需要补充鉴权。
2. `orders` 样例数据的状态全部为「已完成」，做状态分布图没有意义，因此未提供订单状态图表；如需展示，可等数据补充后再加。
3. `orders.order_date`、`sales.year`、`customer.registration_date` 均为文本字段，SQL 使用 `SUBSTRING` / 分组处理；如果后续日期格式变化，需要同步调整。
4. ECharts 异步 chunk 约 516 KB（gzip 约 175 KB），构建时会有体积提示，但不影响构建通过。
5. 本模块不写入数据库，不修改 `customer` / `orders` / `sales`，也不新增表。
