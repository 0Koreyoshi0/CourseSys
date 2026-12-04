# course-system · 高校选课系统

《WEB应用开发》实验指南（一）个人独立开发项目。
原生 HTML/CSS/JavaScript + Jakarta Servlet 6.0 + 自编 DAO + MySQL。

## 一、环境版本

| 项目 | 版本 |
|---|---|
| JDK | 17（`maven.compiler.release=17`） |
| Maven | 3.9.x |
| Web 容器 | Apache Tomcat 10.1.62 |
| Servlet 规范 | Jakarta Servlet 6.0（`jakarta.servlet.*`） |
| 数据库 | MySQL 8.0.44 |
| 前端 | 原生 HTML / CSS / JavaScript，浏览器 Fetch API |

除 Tomcat 提供的 Servlet API 外，应用唯一依赖为 MySQL 官方 JDBC 驱动。

## 二、目录结构

```
course-system/
├── pom.xml
├── README.md
├── .gitignore
├── view.zip                              # 视图层源码包（顶层目录 webapp/）
├── controller.zip                        # 控制层源码包（顶层目录 controller/）
├── service.zip                           # 业务层源码包（顶层目录 service/）
├── dao.zip                               # 数据层源码包（顶层目录 dao/）
├── db/
│   ├── init.sql                          # 建库、建表、导数据、建只读账号
│   └── README.md                         # 数据库产品、初始化、连接说明
├── src/main/java/edu/course/
│   ├── controller/
│   │   ├── LoginServlet.java             # POST /api/login
│   │   ├── CourseServlet.java            # GET  /api/courses
│   │   └── ApiResponse.java              # 本层 JSON 输出辅助
│   ├── service/
│   │   └── CourseService.java
│   ├── dao/
│   │   └── CourseDao.java
│   └── model/
│       ├── Student.java
│       ├── StudentAccount.java
│       └── Course.java
└── src/main/webapp/
    ├── index.html
    ├── courses.html
    ├── css/app.css
    └── js/
        ├── login.js
        └── courses.js
```

## 三、四层职责

| 层 | 职责 | 不允许 |
|---|---|---|
| View | 表单、交互、调用 API、渲染与错误提示 | 保存账号密码、实现身份验证、硬编码课程数据 |
| Controller | Servlet 映射、参数解析、Session 管理、状态码与 JSON | 直接调 DAO、自行核对密码、自行过滤课程 |
| Service | 验证身份、筛选可选课程 | 引用 Servlet/HTTP/Session、直接维护数据 |
| DAO | 连接数据库、执行 SQL、映射结果、释放资源 | 实现登录验证或筛选规则、依赖上层 |

Controller 负责 `new CourseService(new CourseDao())` 依赖组装；运行时只经 Service 执行业务，不越层调 DAO。

## 四、数据库初始化

### 1. 安装并启动 MySQL 8

确认服务在跑：

```bash
mysql --version
# 应输出 8.0.x
```

### 2. 执行初始化脚本

```bash
mysql -u root -p --default-character-set=utf8mb4 < db/init.sql
```

脚本会：

- 建库 `course_system`（`utf8mb4`）
- 建表 `student`、`course`
- 导入统一实验数据（见第六节）
- 建只读账号 `course_app`

**执行前请先改掉脚本中 `course_app` 的占位密码 `CHANGE_ME`**，不要提交真实密码到仓库。

脚本可重复执行：`CREATE ... IF NOT EXISTS` + `ON DUPLICATE KEY UPDATE`，重跑会恢复统一数据，不产生重复行。

### 3. 验证

```bash
mysql -u course_app -p course_system -e "SELECT COUNT(*) FROM course;"
# 应输出 4
```

## 五、连接配置（环境变量）

DAO 从**进程环境变量**读取连接信息，不散落在其他层：

| 变量 | 示例值 |
|---|---|
| `COURSE_DB_URL` | `jdbc:mysql://localhost:3306/course_system?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai` |
| `COURSE_DB_USER` | `course_app` |
| `COURSE_DB_PASSWORD` | `你的course_app密码` |

### 让 Tomcat 取得这些变量

**方式 A：系统环境变量（推荐）**

Windows「系统属性 → 环境变量」中新建上述三项，然后**重启 Tomcat**。

**方式 B：`bin/setenv.bat`（本机已配置）**

在 Tomcat 的 `bin/` 下新建 `setenv.bat`，`startup.bat` 会自动加载：

```bat
set "COURSE_DB_URL=jdbc:mysql://localhost:3306/course_system?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai"
set "COURSE_DB_USER=course_app"
set "COURSE_DB_PASSWORD=你的course_app密码"
```

> `setenv.bat` 含真实密码，**不要提交到 Git**。

**方式 C：IntelliJ IDEA 运行配置**

Run → Edit Configurations → Tomcat Server → Startup/Connection → Environment Variables，填入上述三项。

> 修改任何一项后必须**重启 Tomcat 进程**，环境变量只在进程启动时读取一次。

## 六、测试账号与实验数据

| 学号 | 姓名 | 密码 |
|---|---|---|
| 20260001 | 张三 | demo123 |
| 20260002 | 李四 | demo456 |

| 课程编号 | 课程名称 | 教师 | 学分 | 容量 | 剩余名额 |
|---|---|---|---|---|---|
| CS001 | Web应用开发 | 王老师 | 3 | 40 | 15 |
| CS002 | 计算机网络 | 李老师 | 4 | 50 | 8 |
| CS003 | 数据库原理 | 张老师 | 3 | 40 | 0 |
| CS004 | 操作系统 | 刘老师 | 4 | 60 | 20 |

> 密码为明文，仅用于教学简化，不代表生产环境做法。

## 七、构建与部署

```bash
mvn clean package
```

产物：`target/course-system.war`

部署：

1. **先停止 Tomcat**（或走正确的重新部署流程），避免运行旧版本代码
2. 删除 `webapps/course-system/` 与 `webapps/course-system.war`
3. 把新 WAR 复制到 `webapps/`
4. 启动 Tomcat

访问：<http://localhost:8080/course-system/index.html>

### 本机当前部署状态

| 项 | 值 |
|---|---|
| Tomcat | `C:\apache-tomcat-10.1.62`（JDK 17 运行） |
| WAR 已放置 | `webapps\course-system.war` |
| 连接配置 | `bin\setenv.bat` |
| 启动 | 双击 `C:\apache-tomcat-10.1.62\bin\startup.bat` |
| 停止 | 双击 `C:\apache-tomcat-10.1.62\bin\shutdown.bat` |

`CATALINA_HOME` 已指向 `C:\apache-tomcat-10.1.62`，旧的 Tomcat 9 已删除。
修改环境变量后需**重新打开终端**才生效。

## 八、API 简介

所有响应 `Content-Type: application/json; charset=UTF-8`，`Cache-Control: no-store`，
JSON 顶层固定 `code`（String）、`message`（String）、`data`。

### POST /api/login

请求 `application/x-www-form-urlencoded; charset=UTF-8`：`studentId=20260001&password=demo123`

| 状态 | code | 说明 |
|---|---|---|
| 200 | `SUCCESS` | 建立会话，data 为 `{studentId, studentName}` |
| 401 | `INVALID_CREDENTIALS` | 学号不存在或密码错误（不区分） |
| 400 | `INVALID_PARAMETER` | 缺参、空白、重复参数、错误内容类型、带查询串 |
| 500 | `INTERNAL_ERROR` | 内部异常 |

登录成功使旧会话失效、新建会话，Session 属性 `studentId`（String），超时 1800 秒。

### GET /api/courses

无请求参数，凭 `JSESSIONID` Cookie 认证。

| 状态 | code | 说明 |
|---|---|---|
| 200 | `SUCCESS` | data 为 `remaining > 0` 的课程数组，按 `courseId` 升序；无课则为 `[]` |
| 401 | `UNAUTHORIZED` | 未登录或会话失效 |
| 500 | `INTERNAL_ERROR` | 内部异常 |

## 九、已完成测试

| 编号 | 场景 | 结果 |
|---|---|---|
| T01 | `20260001` / `demo123` 登录 → 200 SUCCESS，返回张三 | ✅ |
| T02 | `20260002` / `demo456` 登录 → 200 SUCCESS，返回李四 | ✅ |
| T03 | 正确学号 + 错误密码 → 401 INVALID_CREDENTIALS | ✅ |
| T04 | 不存在的学号 → 401 INVALID_CREDENTIALS | ✅ |
| T05 | 缺参 / 空白 / 重复参数 → 400 INVALID_PARAMETER | ✅ |
| T06 | 新会话直连 `/api/courses` → 401 UNAUTHORIZED | ✅ |
| T07 | 登录后查询课程 → 200，3 条记录字段类型正确 | ✅ |
| T08 | 无 CS003，顺序 CS001→CS002→CS004 | ✅ |
| T09 | 刷新课程页，Cookie 有效则无需重登 | ✅ |
| T10 | 清除 Cookie 后 → 401，页面引导回登录 | ✅ |
| T11 | 登录成功后再错误登录，旧会话失效 | ✅ |
| T12 | DAO 返回 4 门 / Service 返回 3 门 / Student 无密码 | ✅ |
| T13 | 干净环境 `mvn clean package` 并部署 | ✅ |
| T14 | 改 CS003.remaining=1 后立即出现 | ✅ |
| T15 | 停止数据库 → 500 INTERNAL_ERROR | ✅ |

## 十、已知问题

- 课程页不展示学生姓名：`/api/courses` 契约不含学生信息，前端只显示「已登录」。
- `course_app` 为只读账号，与「本实验仅查询」的范围一致；若后续实验需要选课写库，需追加 `INSERT/UPDATE` 权限。
- 密码以明文存储，仅为教学简化。

## 十一、四层源码包

根目录下四个 ZIP 为**分层源码包**，严格按指南 12.2 制作：

| 文件名 | 从个人项目中提取的目录 | 解压后唯一顶层目录 | 包内文件 |
|---|---|---|---|
| `view.zip` | `src/main/webapp/` | `webapp/` | `index.html`、`courses.html`、`css/app.css`、`js/login.js`、`js/courses.js` |
| `controller.zip` | `src/main/java/edu/course/controller/` | `controller/` | `LoginServlet.java`、`CourseServlet.java`、`ApiResponse.java` |
| `service.zip` | `src/main/java/edu/course/service/` | `service/` | `CourseService.java` |
| `dao.zip` | `src/main/java/edu/course/dao/` | `dao/` | `CourseDao.java` |

打包规则：

- 每个包**只含一个顶层目录**，不再套项目名、`src/main` 或学号目录。
- **不包含**其他层、公共 `model/`、`pom.xml`、`db/`、`README`、编译产物、驱动 JAR、IDE 配置、真实凭证。
- 公共 Model、构建文件及数据库初始化资料按指南 12.1 单独保存在完整项目中。
- 包内容与完整项目中对应目录**逐字节一致**，非精简版或替代实现。
- 统一 `.zip` 格式，小写英文文件名，四个包不再打成总包。

### 复现步骤

四个 ZIP 是**分层抽查件**，不是独立工程。复现完整项目以 GitHub 仓库内容为准：

1. Clone 仓库，得到 `pom.xml`、`src/main`（含 `model/`）、`db/`、`README.md`
2. 建库：`mysql -u root -p < db/init.sql`
3. 配置 `COURSE_DB_URL` / `COURSE_DB_USER` / `COURSE_DB_PASSWORD` 环境变量（Tomcat `bin/setenv.bat`）
4. `mvn clean package`，将 `target/course-system.war` 部署到 Tomcat 10.1.x
5. 访问 <http://localhost:8080/course-system/>，用 `20260001 / demo123` 登录

如需核对分层源码是否与仓库一致，解压任一 ZIP 与该层目录逐文件比对即可。

### 重新生成方式（源码变更后）

用 7-Zip 或 Python `zipfile` 手工打包，注意：

- 单一顶层目录（`webapp/`、`controller/`、`service/`、`dao/`）
- 不夹带 `__MACOSX`、`.DS_Store` 等无关文件
- 文件名保持 `view.zip` / `controller.zip` / `service.zip` / `dao.zip`

## 十二、提交清单

| 项 | 状态 |
|---|---|
| 完整可构建项目（`pom.xml` + `src/main` + `db/` + `README.md`） | ✅ |
| `db/init.sql` 与 `db/README.md` | ✅ |
| 四个分层 ZIP 置于根目录，每包只含一个顶层目录（`webapp/`/`controller/`/`service/`/`dao/`） | ✅ |
| `.gitignore` 排除 `target/`、IDE 配置、`*.db`、凭证 | ✅ |
| 不含真实密码（`init.sql` 与本文均为占位符） | ✅ |
| 推送至个人 GitHub 仓库 | 待执行 |
