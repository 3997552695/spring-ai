# 模块 A：待办 / 日程 —— 测试与接入说明

> 分支：后端 `feature/todo`（基于 `master`），前端 `feature/todo`（基于 `main`）

## 1. 交付内容

| 类型 | 文件 |
| --- | --- |
| 建表 SQL | `db/modules/todo.sql` |
| 实体 | `src/main/java/com/hqyj/todo/model/TodoItem.java` |
| 请求体 | `src/main/java/com/hqyj/todo/model/TodoRequest.java` |
| 业务/数据 | `src/main/java/com/hqyj/todo/service/TodoService.java` |
| 登录解析 | `src/main/java/com/hqyj/todo/auth/CurrentUserService.java` |
| 拦截器 | `src/main/java/com/hqyj/todo/auth/TodoAuthInterceptor.java` |
| 拦截器注册 | `src/main/java/com/hqyj/todo/config/TodoWebConfig.java` |
| 接口 | `src/main/java/com/hqyj/todo/controller/TodoController.java` |
| `@Tool` | `src/main/java/com/hqyj/todo/tool/TodoTools.java` |
| 前端页面 | `src/views/todo/TodoView.vue` |

未修改任何共享文件（pom.xml、application.yml、AiConfig、OfficeAgentService、CorsConfig、WebMvcConfig、db/init.sql、前端 router/Chat.vue/package.json）。

## 2. 环境前置

- JDK 21、MySQL 8（库 `agent_08_03`）、Redis、Node 22+/24+。
- 环境变量：`MAIL_USERNAME`、`MAIL_PASSWORD`、`OPENAI_API_KEY`（启动时 `application.yml` 会解析这三个占位符，缺任一个应用起不来）。
- 建表（只新增 `todo_item`，不动 `app_user` 和其他表）：

```bash
cd D:/aaa
mysql -uroot -p1234 < db/modules/todo.sql
```

`todo_item` 结构：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | BIGINT PK AUTO_INCREMENT | 主键 |
| user_id | BIGINT | 对应 `app_user.id`，所有查询按此隔离 |
| title | VARCHAR(200) | 必填 |
| description | VARCHAR(2000) | 可选 |
| due_date | DATETIME | 可选，截止时间 |
| completed | TINYINT(1) | 0 未完成 / 1 已完成 |
| created_at / updated_at | DATETIME | 自动维护 |

## 3. 启动

后端（IDEA 运行 `MyApp`，或命令行）：

```bash
cd D:/aaa
mvn spring-boot:run
# 默认 http://localhost:8080
```

前端：

```bash
cd D:/vue
npm ci
npm run dev
# 默认 http://localhost:5173
```

## 4. 获取 token

`/todo/**` 只认请求头 `token`，由后端查 Redis `token:<token>` 得到邮箱，再查 `app_user.id`。token 有效期 30 分钟。

方式一：走邮箱验证码登录（需要邮件环境可用）：

```bash
# 1) 发送验证码（scene 用 login；未注册先用 register）
curl -s -X POST "http://localhost:8080/auth/email/send-code?email=you@example.com&scene=login"

# 2) 登录，返回 {"success":true,"token":"...","email":"...","userId":"1"}
curl -s -X POST "http://localhost:8080/auth/email/login?email=you@example.com&code=邮件里的六位验证码"
```

方式二：本地调试直接写 Redis（跳过邮件）：

```bash
mysql -uroot -p1234 agent_08_03 -e "INSERT IGNORE INTO app_user(email) VALUES('you@example.com');"
redis-cli SET token:todo-test you@example.com EX 1800
# 之后请求头用 token: todo-test
```

下面的示例统一使用 `TOKEN=你的token`。

## 5. 接口

| 方法 | 路径 | 说明 | 请求体 |
| --- | --- | --- | --- |
| GET | `/todo/list?status=all\|active\|completed` | 当前用户待办列表 | 无 |
| POST | `/todo` | 新增 | `{"title":"...","description":"...","dueDate":"2026-12-05T14:30"}` |
| PUT | `/todo/{id}` | 部分更新；字段为 null 保持原值，`dueDate:""` 清空 | 同上，字段可省略 |
| DELETE | `/todo/{id}` | 删除当前用户的一条待办 | 无 |

统一返回：成功 `{"success":true,"data":...}`，失败 `{"success":false,"message":"..."}`。
未登录返回 401，参数错误 400，待办不存在或不属于当前用户 404。

`dueDate` 接受 `yyyy-MM-dd`、`yyyy-MM-dd HH:mm`、`yyyy-MM-dd HH:mm:ss`、`yyyy-MM-ddTHH:mm(:ss)`，返回统一为 `yyyy-MM-ddTHH:mm`。

## 6. curl 验证步骤与预期

```bash
TOKEN=替换成上一步拿到的 token
BASE=http://localhost:8080

# 6.1 未带 token：预期 401 {"success":false,"message":"未登录或登录已过期"}
curl -s -o /dev/null -w "%{http_code}\n" "$BASE/todo/list"

# 6.2 空列表：预期 {"success":true,"data":[]}
curl -s -H "token: $TOKEN" "$BASE/todo/list"

# 6.3 新增：预期 success=true，data 中 id>0、completed=false
curl -s -X POST "$BASE/todo" \
  -H "token: $TOKEN" -H "Content-Type: application/json" \
  -d '{"title":"提交实训报告","description":"整理接口文档","dueDate":"2026-12-05T18:00"}'

# 6.4 列表：预期按“未完成优先、截止时间升序”返回
curl -s -H "token: $TOKEN" "$BASE/todo/list?status=active"

# 6.5 标记完成（假设 id=1）：预期 completed=true
curl -s -X PUT "$BASE/todo/1" \
  -H "token: $TOKEN" -H "Content-Type: application/json" \
  -d '{"completed":true}'

# 6.6 清空截止时间：预期 dueDate=null
curl -s -X PUT "$BASE/todo/1" \
  -H "token: $TOKEN" -H "Content-Type: application/json" \
  -d '{"dueDate":""}'

# 6.7 删除：预期 {"success":true,"message":"已删除"}；再次删除预期 404
curl -s -X DELETE -H "token: $TOKEN" "$BASE/todo/1"

# 6.8 参数校验：标题为空预期 400 {"success":false,"message":"待办标题不能为空"}
curl -s -X POST "$BASE/todo" \
  -H "token: $TOKEN" -H "Content-Type: application/json" \
  -d '{"title":"  "}'

# 6.9 越权校验：用另一个用户的 token 删除上面用户的 id，预期 404，且数据不被删除
```

## 7. 页面验证步骤

> 路由需要 Git 负责人接入（见 8.1），接入后访问 `http://localhost:5173/todo`。

1. 未登录直接访问 `/todo`：应跳转 `/login`。
2. 登录后访问 `/todo`：
   - 顶部显示“待办与日程”，右上角“返回对话”可回到聊天页。
   - 输入标题“提交实训报告”、描述、截止时间，点“添加待办” → 列表出现该条，提示“待办已添加”。
   - 点击左侧圆圈 → 标题划掉，统计“已完成”+1，刷新页面状态保持。
   - 点“编辑” → 表单回填，修改标题后“保存修改” → 列表更新。
   - 截止时间早于当前且未完成 → 显示红色“已逾期”。
   - 点删除 → 二次确认后从列表消失。
   - 切换“全部 / 未完成 / 已完成”标签 → 列表和数量正确。
   - 关闭后端再点“刷新” → 页面显示“请求失败…”错误提示，不白屏。
3. token 过期（Redis 中删除 `token:<token>`）后操作 → 自动清理本地登录态并跳转 `/login`。

## 8. 需要 Git 负责人接入的共享文件（本人未修改）

### 8.1 前端路由 `src/router/index.js`

在 `/register` 之后、通配路由之前加入：

```js
{ path: "/todo", component: () => import("@/views/todo/TodoView.vue"), meta: { requiresAuth: true } },
```

### 8.2 Agent 注册待办工具 `src/main/java/com/hqyj/config/AiConfig.java`

```java
// 构造参数追加
com.hqyj.todo.tool.TodoTools todoTools

// defaultTools 追加
.defaultTools(emailTools, databaseTools, wordTools, todoTools)
```

### 8.3 调用时注入 userId `src/main/java/com/hqyj/service/OfficeAgentService.java`

```java
import java.util.Map;
...
return chatClient.prompt()
        .user(question)
        .toolContext(Map.of("userId", userId))   // 新增
        .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, userId))
        .stream()
        .content()
        .concatWith(Flux.just("[DONE]"));
```

### 8.4 安全改造（建议必须做）`OfficeController` + `Chat.vue`

现状 `GET /office/chat?userId=...` 直接信任前端传入的 userId，和“不得信任前端 userId”的约定冲突。接入待办工具后，这个 userId 会决定工具能操作谁的数据，风险放大。建议：

```java
// OfficeController.java
import com.hqyj.todo.auth.CurrentUserService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.server.ResponseStatusException;

@GetMapping(value = "/chat", produces = "text/event-stream;charset=UTF-8")
public Flux<String> chat(@RequestParam String msg,
                         @RequestHeader(value = "token", required = false) String token) {
    Long userId = currentUserService.resolve(token);
    if (userId == null) {
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录");
    }
    return officeAgentService.chat(msg, String.valueOf(userId));
}
```

```js
// Chat.vue：去掉 URL 里的 userId，改为请求头带 token
import { getToken } from "@/utils/auth";
...
const response = await fetch(
  `${API_BASE}/office/chat?msg=${encodeURIComponent(content)}`,
  {
    headers: { Accept: "text/event-stream", token: getToken() },
    signal: abortController.signal,
  },
);
```

若暂时不接入 8.2–8.4，`/todo/**` 本身仍然安全（走 token），但 Agent 不会具备待办能力。

### 8.5 可选：侧边栏入口 `Chat.vue`

```html
<RouterLink class="new-chat" to="/todo">待办与日程</RouterLink>
```

## 9. 已知限制

- 列表未分页：单用户待办量很大时需要加 `LIMIT/OFFSET`。
- 删除是硬删除，无回收站。
- 截止时间按服务器本地时区解释（应用配置 `serverTimezone=Asia/Shanghai`），不含时区信息。
- `due_date` 取当天只按 `00:00` 存储，日期精度足够当前需求。
- Redis 不可用时 `/todo/**` 返回 503；Redis 中 token 失效返回 401。
- 工具调用依赖 8.2–8.4 的接入；未接入前 `TodoTools` 不会被 Agent 使用。
