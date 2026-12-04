# 数据库初始化与连接说明

本目录存放实验数据库的初始化脚本，不含任何真实连接密码。

## 一、数据库产品

| 项目 | 值 |
|---|---|
| 产品 | MySQL Community Server |
| 版本 | 8.0.44（8.0.x 均可） |
| 字符集 | `utf8mb4` / `utf8mb4_general_ci` |
| 数据库名 | `course_system` |
| JDBC 驱动 | `com.mysql:mysql-connector-j:8.4.0` |

数据库作为**独立服务进程**运行，与 Tomcat 分离，不使用嵌入式或文件型数据库。

## 二、目录内容

```
db/
├── init.sql     # 建库、建表、导入统一实验数据、创建只读账号
└── README.md    # 本文件
```

## 三、初始化步骤

### 1. 确认 MySQL 服务已启动

```bash
mysql --version
# 期望输出：mysql  Ver 8.0.x for Win64 on x86_64
```

若服务未启动，Windows 下启动服务：

```bat
net start MySQL80
```

服务名以本机实际安装为准，可在「服务」管理器中查看。

### 2. 修改占位密码

打开 `init.sql`，把最后一段的占位符改掉：

```sql
CREATE USER IF NOT EXISTS 'course_app'@'localhost' IDENTIFIED BY 'CHANGE_ME';
```

把 `CHANGE_ME` 换成你自定义的密码。**这个密码不要提交到 Git 仓库。**

### 3. 执行脚本

```bash
mysql -u root -p --default-character-set=utf8mb4 < init.sql
```

> `--default-character-set=utf8mb4` 不能省略，否则中文课程名可能变成 `???`。

### 4. 验证

```bash
# 用应用账号验证只读权限与数据完整性
mysql -u course_app -p course_system -e "SELECT course_id, course_name, remaining FROM course ORDER BY course_id;"
```

期望输出：

```
course_id  course_name      remaining
CS001      Web应用开发      15
CS002      计算机网络        8
CS003      数据库原理        0
CS004      操作系统         20
```

再验证学生账号：

```bash
mysql -u course_app -p course_system -e "SELECT student_id, student_name FROM student;"
```

期望 2 行：`20260001 张三`、`20260002 李四`。

## 四、重复执行注意事项

`init.sql` 可以安全地重复执行：

- `CREATE DATABASE IF NOT EXISTS` / `CREATE TABLE IF NOT EXISTS`：已存在时跳过
- `INSERT ... ON DUPLICATE KEY UPDATE`：已存在的行**被更新回统一实验值**，不产生重复行
- `CREATE USER IF NOT EXISTS` 与 `GRANT`：幂等

**影响范围**：只会重置 `course_system` 库内 `student`、`course` 两张表的数据，
不触碰同实例下的其他数据库，也不删除表结构。

若执行后需要修改账号密码，单独运行：

```sql
ALTER USER 'course_app'@'localhost' IDENTIFIED BY '新密码';
FLUSH PRIVILEGES;
```

## 五、连接配置

数据库连接信息**只通过环境变量**传入 Tomcat 进程，由 `edu.course.dao.CourseDao` 读取，
Service、Controller、View 均不接触连接配置。

| 环境变量 | 说明 | 示例 |
|---|---|---|
| `COURSE_DB_URL` | JDBC 连接地址 | `jdbc:mysql://localhost:3306/course_system?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai` |
| `COURSE_DB_USER` | 数据库账号 | `course_app` |
| `COURSE_DB_PASSWORD` | 数据库密码 | `你的自定义密码` |

### URL 参数说明

| 参数 | 作用 |
|---|---|
| `useUnicode=true` | 使用 Unicode 编码 |
| `characterEncoding=utf8` | 客户端字符集，保证中文正确写入与读出 |
| `serverTimezone=Asia/Shanghai` | 时区，避免 `java.sql.SQLException: The server time zone value ... is unrecognized` |

### 设置方式（任选其一）

**A. 系统环境变量**：在「系统属性 → 环境变量」中新建三项，重启 Tomcat。

**B. `bin/setenv.bat`**：在 Tomcat 的 `bin/` 下新建，`catalina.bat` 会自动加载。

```bat
set "COURSE_DB_URL=jdbc:mysql://localhost:3306/course_system?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai"
set "COURSE_DB_USER=course_app"
set "COURSE_DB_PASSWORD=你的自定义密码"
```

**C. IDEA 运行配置**：Run → Edit Configurations → Tomcat Server → Startup/Connection → Environment Variables。

> 修改后必须重启 Tomcat 进程，环境变量只在进程启动时读取一次。

## 六、账号权限说明

`course_app` 只授予 `SELECT`：

```sql
GRANT SELECT ON course_system.* TO 'course_app'@'localhost';
```

原因：

1. 本实验只做登录校验与课程查询，无需写入权限
2. 遵循最小权限原则，避免用 root 运行 Web 应用
3. 即使应用层出现 SQL 注入，也无法执行 `INSERT` / `UPDATE` / `DELETE` / `DROP`

若后续实验需要选课写库，按需追加：

```sql
GRANT INSERT, UPDATE ON course_system.* TO 'course_app'@'localhost';
FLUSH PRIVILEGES;
```

## 七、常见问题

| 现象 | 原因 | 处理 |
|---|---|---|
| `Access denied for user 'course_app'` | 密码不匹配 | 用 `ALTER USER` 重设，并同步环境变量 |
| `Unknown database 'course_system'` | 未执行 `init.sql` | 重新执行脚本 |
| 中文显示为 `???` | 未加 `--default-character-set` 或库字符集不是 `utf8mb4` | 重跑脚本加参数；检查 `SHOW CREATE DATABASE course_system` |
| `No suitable driver found` | 驱动 jar 未进 WAR，或类加载器未注册 | 检查 `WEB-INF/lib/mysql-connector-j-8.4.0.jar`；`CourseDao` 已显式 `Class.forName` |
| `The server time zone value ... is unrecognized` | URL 缺 `serverTimezone` | 补上 `serverTimezone=Asia/Shanghai` |
| `Public Key Retrieval is not allowed` | MySQL 8 默认认证插件 | URL 追加 `allowPublicKeyRetrieval=true` |
