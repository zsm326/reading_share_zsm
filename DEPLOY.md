# DEPLOY.md —— 读书笔记分享系统（JavaEEwork）部署手册

> 目标：一个**没有参与本项目开发**的人，只照本文操作，也能从零把项目跑起来并验证核心功能。
> 本项目技术基线：**Java EE 8（`javax.servlet.*`）+ Tomcat 9 + JDK 8 + Maven + MySQL 8**。
> **禁止**换成 Tomcat 10+、禁止引入 `jakarta.*`、禁止改成 Spring Boot 3，否则 WAR 会因包名不一致直接启动失败。

---

## 0. 部署形态说明

本项目采用 **「独立 Tomcat 9 实例（CATALINA_BASE 分离）+ 手工部署 WAR」** 的方式，不依赖 IntelliJ IDEA / Eclipse 的运行配置。

- `CATALINA_HOME`：Tomcat 9 安装目录（只读，放程序）
- `CATALINA_BASE`：运行实例目录（放 conf / webapps / logs / work / temp）
- 好处：不动全局 Tomcat，改端口和日志都在自己的目录里，删掉整个 `CATALINA_BASE` 即可彻底清理。

本文给出的示例路径（可整体替换成你自己的路径）：

| 变量 | 示例值 |
|---|---|
| 项目源码 | `D:\javaEE高级开发\Java代码\JavaEEwork` |
| `JAVA_HOME` | `C:\Program Files\Eclipse Adoptium\jdk-8.0.504.1-hotspot` |
| `CATALINA_HOME` | `D:\Tomcat\apache-tomcat-9.0.121` |
| `CATALINA_BASE` | `D:\javaee-deploy\tomcat-base` |
| HTTP 端口 | `8080` |
| 上下文路径 | `/JavaEEwork`（由 WAR 文件名决定） |

> 路径里**不要带中文**。Tomcat 的 `catalina.bat` 在中文路径下容易出现 `JAVA_HOME` 解析失败、日志乱码、临时目录创建失败等问题，本项目实际部署时就踩过这个坑（见第 9 节问题一）。

---

## 1. 环境前提

| 组件 | 版本要求 | 检查命令 | 期望输出关键字 |
|---|---|---|---|
| JDK | **8**（11 也可，但不能是 17+ 直接跑本项目依赖） | `java -version` | `1.8.0_xxx` |
| Maven | 3.8+ | `mvn -v` | `Apache Maven 3.8.x` |
| MySQL | 8.x（5.7 亦可） | `mysql --version` | `8.0.x` |
| Tomcat | **9.0.x** | 见 1.1 | `Server version: Apache Tomcat/9.0.x` |

### 1.1 校验 Tomcat 版本（关键，防止误用 Tomcat 10+）

```bat
"%CATALINA_HOME%\bin\catalina.bat" version
```

必须看到 `Server version: Apache Tomcat/9.0.x`。若显示 `10.x` 或 `11.x`，请改用 Tomcat 9：
Tomcat 10 起 Servlet API 包名从 `javax.servlet` 改为 `jakarta.servlet`，本项目所有 `import javax.servlet...` 会全部编译/加载失败。

### 1.2 校验 JDK 与 Maven 指向同一个 JDK

```bat
echo %JAVA_HOME%
mvn -v
```

`mvn -v` 输出的 `Java version` 必须是 1.8。若 Maven 用了 17，编译期可能通过，但运行期 Tomcat 9 + 老版 Struts2 会出现反射/字节码异常。

---

## 2. 数据库初始化

### 2.1 一键初始化（推荐）

项目根目录 `reading_share.sql` 已整合「建库 + 7 张表 + 演示数据」，执行一次即可：

```bat
cd /d D:\javaEE高级开发\Java代码\JavaEEwork
"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -uroot -p123456 --default-character-set=utf8mb4 < reading_share.sql
```

> ⚠️ **该脚本含 `DROP TABLE`，会清空 `reading_share` 库内 7 张表的原有数据。**
> 已有数据的机器请先备份：
> ```bat
> mysqldump -uroot -p123456 --default-character-set=utf8mb4 reading_share > backup.sql
> ```

### 2.2 校验初始化结果

```bat
"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -uroot -p123456 --default-character-set=utf8mb4 ^
  -e "USE reading_share; SHOW TABLES; SELECT COUNT(*) AS users FROM user; SELECT COUNT(*) AS lists FROM book_list;"
```

期望：7 张表（`user`、`book`、`book_list`、`list_book`、`note`、`comment`、`book_audit` 等），`users` 与 `lists` 均大于 0。

### 2.3 测试账号

| 角色 | 用户名 | 密码 |
|---|---|---|
| 管理员 | `admin` | `admin123` |
| 普通用户 | `zhangsan` | `123456` |
| 普通用户 | `lisi` | `123456` |

### 2.4 业务规则依赖的字段（实验五新增）

`book_list` 表新增两个审计列，用于「成绩/内容修改需记录修改人」类规则：

```sql
ALTER TABLE book_list
  ADD COLUMN modify_by   INT      NULL COMMENT '最后修改人id',
  ADD COLUMN modify_time DATETIME NULL COMMENT '最后修改时间';
```

若使用老库升级而非重跑 `reading_share.sql`，执行项目内 `sql/exper5_migration.sql` 即可：

```bat
mysql -uroot -p123456 --default-character-set=utf8mb4 reading_share < sql\exper5_migration.sql
```

---

## 3. 数据库连接配置

编辑 `src/main/resources/db.properties`，改成你本机的账号密码：

```properties
jdbc.driver=com.mysql.jdbc.Driver
jdbc.url=jdbc:mysql://localhost:3306/reading_share?useUnicode=true&characterEncoding=utf8&useSSL=false
jdbc.username=root
jdbc.password=123456
```

三个常见坑：

1. **端口不是 3306**：改 `jdbc.url` 里的端口。
2. **密码含特殊字符**（如 `@`、`#`）：properties 里直接写即可，但不要加引号。
3. **MySQL 8 时区报错** `The server time zone value ... is unrecognized`：在 URL 末尾追加 `&serverTimezone=Asia/Shanghai`。

> 实验七加固：数据库地址、账号、密码已支持环境变量覆盖，优先级高于 `db.properties`，无需重新打包 WAR。
> 启动 Tomcat 前可设置：`READING_DB_URL`、`READING_DB_USER`、`READING_DB_PASSWORD`。
> 配置模板见 `deploy/db.properties.template`。生产环境建议进一步改用 JNDI 数据源或密钥管理，教学演示可先复制模板。

---

## 4. 构建 WAR

```bat
cd /d D:\javaEE高级开发\Java代码\JavaEEwork
set JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-8.0.504.1-hotspot
mvn clean package -DskipTests
```

成功标志：

```
[INFO] Building war: D:\javaEE高级开发\Java代码\JavaEEwork\target\JavaEEwork.war
[INFO] BUILD SUCCESS
```

产物：`target\JavaEEwork.war`（约 6.3 MB）。WAR 文件名即上下文路径，所以部署后访问前缀是 `/JavaEEwork`。

---

## 5. 准备独立 Tomcat 实例（CATALINA_BASE）

只需做一次：

```bat
mkdir D:\javaee-deploy\tomcat-base
xcopy /E /I /Y "%CATALINA_HOME%\conf" D:\javaee-deploy\tomcat-base\conf
mkdir D:\javaee-deploy\tomcat-base\webapps
mkdir D:\javaee-deploy\tomcat-base\logs
mkdir D:\javaee-deploy\tomcat-base\temp
mkdir D:\javaee-deploy\tomcat-base\work
copy /Y target\JavaEEwork.war D:\javaee-deploy\tomcat-base\webapps\
```

### 5.1 修改端口（可选）

编辑 `D:\javaee-deploy\tomcat-base\conf\server.xml`，把三处端口改成不冲突的值：

| 元素 | 默认 | 建议 |
|---|---|---|
| `<Connector port="8080"` | 8080 | 8080（被占用则换 8081） |
| `<Server port="8005"` | 8005 | 8006 |
| `<Connector port="8009"`（AJP） | 8009 | 8010 |

查看端口是否被占用：

```bat
netstat -ano | findstr :8080
```

若已有输出，用 `tasklist /FI "PID eq <PID>"` 确认是谁占的，再决定换端口还是停掉对方。

---

## 6. 启动 / 停止

项目已提供两个脚本（放在部署目录，纯 ASCII 路径）：

### 6.1 `start.bat`

```bat
@echo off
setlocal
set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-8.0.504.1-hotspot"
set "CATALINA_HOME=D:\Tomcat\apache-tomcat-9.0.121"
set "CATALINA_BASE=D:\javaee-deploy\tomcat-base"
set "JAVA_OPTS=-Xms256m -Xmx512m -Dfile.encoding=UTF-8"
set "CATALINA_OPTS=-Djava.awt.headless=true"
call "%CATALINA_HOME%\bin\catalina.bat" run
```

> 用 `run` 而不是 `start`，控制台能直接看到启动日志和异常栈；生产可用 `start` 后台运行。

### 6.2 `stop.bat`

```bat
@echo off
setlocal
set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-8.0.504.1-hotspot"
set "CATALINA_HOME=D:\Tomcat\apache-tomcat-9.0.121"
set "CATALINA_BASE=D:\javaee-deploy\tomcat-base"
call "%CATALINA_HOME%\bin\catalina.bat" stop
```

正常停止的日志特征：

```
信息 [main] org.apache.catalina.core.StandardServer.await 通过关闭端口接收到有效的关闭命令。正在停止服务器实例。
```

---

## 7. 验证部署

### 7.1 本机访问

浏览器打开：

```
http://localhost:8080/JavaEEwork/pages/user/login.jsp
```

用 `zhangsan / 123456` 登录，应进入「我的书单」页面。

命令行验证（不依赖浏览器，便于排查是「服务没起来」还是「页面报错」）：

```bat
curl -s -o nul -w "%{http_code}\n" http://localhost:8080/JavaEEwork/pages/user/login.jsp
```

期望 `200`。若返回 `404`，多半是上下文路径不对（WAR 名不是 `JavaEEwork`）；若返回 `000`，是服务没监听。

### 7.0 一键验证脚本（实验七加固）

项目提供 `deploy/verify.bat`，一次检查登录页、健康检查页与公开 Action：

```bat
call deploy\verify.bat
```

`health.jsp` 会实际调用 `DBUtil.getConnection()` 执行 `SELECT 1`，返回示例：

```json
{"status":"ok","db":"ok","time":"2026-11-27 14:35:00"}
```

若 `db` 字段为 `fail: ...`，说明 Tomcat 正常但数据库配置/MySQL 服务有问题，直接看第 9 节问题四。

### 7.2 局域网内其它设备访问（非 IDE 外部访问证据）

1. 查本机 IPv4：

```bat
ipconfig | findstr /i "IPv4"
```

2. 其它设备（同一 Wi-Fi 的手机/电脑）访问：

```
http://<本机IPv4>:8080/JavaEEwork/pages/user/login.jsp
```

例：`http://172.29.82.92:8080/JavaEEwork/pages/user/login.jsp`

3. 打不开时按顺序排查：
   - Tomcat 是否监听 `0.0.0.0:8080`（`netstat -ano | findstr :8080`）
   - Windows 防火墙是否放行 8080：
     ```bat
     netsh advfirewall firewall add rule name="Tomcat9-8080" dir=in action=allow protocol=TCP localport=8080
     ```
   - 两台设备是否在同一网段（学校 Wi-Fi 常开启「AP 隔离」，会阻断设备互访，此时改用手机热点）

### 7.3 核心业务闭环验证步骤

| 步骤 | 操作 | 期望结果 |
|---|---|---|
| 1 | `zhangsan` 登录 → 我的书单 | 看到自己的书单列表 |
| 2 | 新建书单「2026冬季读书计划」 | 创建成功，**可见性自动为「私有」**（R2） |
| 3 | 再次新建同名书单 | 被拒绝，提示「你已有一个名为《…》的书单」 （R1） |
| 4 | 编辑该书单，直接改为「公开」并保存 | 被拒绝，提示需先添加已通过审核的书 |
| 5 | 进入书单详情，添加一本书籍 | 书籍加入书单 |
| 6 | 再次编辑，改为「公开」并保存 | 保存成功，「最后修改」列出现修改人昵称与时间（R3） |
| 7 | 退出，用 `lisi` 登录，直接访问该书单编辑地址 | 被拒绝，提示「只能修改自己创建的书单」（R4） |

---

## 8. 重新部署（改完代码后）

```bat
cd /d D:\javaEE高级开发\Java代码\JavaEEwork
mvn clean package -DskipTests
call D:\javaee-deploy\stop.bat
rmdir /S /Q D:\javaee-deploy\tomcat-base\webapps\JavaEEwork
copy /Y target\JavaEEwork.war D:\javaee-deploy\tomcat-base\webapps\
call D:\javaee-deploy\start.bat
```

> 只覆盖 WAR 而不删旧解压目录，容易出现「新类没生效」的假象，务必先删 `webapps\JavaEEwork` 目录。

---

## 9. 常见问题（故障分支）

### 问题一：启动脚本报 `JAVA_HOME` 无效 / 日志乱码 / 临时目录创建失败

**现象**：`catalina.bat run` 一闪而过，或日志里路径显示为 `D:\javaEE?..`，或提示 `The JVM has run out of memory` 之类的伪错误。

**原因**：部署目录或项目路径含中文（本项目最初放在 `D:\javaEE高级开发\deploy`）。

**处置**：把 `CATALINA_BASE` 移到纯英文路径（如 `D:\javaee-deploy\tomcat-base`），脚本里也不要出现中文。

### 问题二：`ClassNotFoundException: javax.servlet.http.HttpServlet`

**原因**：用了 Tomcat 10+，它只提供 `jakarta.servlet.*`。

**处置**：换 Tomcat 9.0.x；不要通过加 `jakarta.servlet-api` 依赖来「修」，那会把项目改成 Jakarta EE，违反技术基线。

### 问题三：页面 404，但 Tomcat 启动正常

可能原因与处置：

1. WAR 名不是 `JavaEEwork` → 上下文路径变了；按实际 WAR 名访问，或改 `<finalName>`。
2. WAR 未被解压 → 看 `webapps` 下是否有同名目录；没有就看 `logs\catalina.*.log` 里的部署异常。
3. 访问路径漏了 `.action` 后缀（Struts2 映射）→ 例如书单广场应为 `/booklist_public.action`。

### 问题四：登录后报 500，日志是 `Access denied for user 'root'@'localhost'`

**处置**：核对 `db.properties` 的账号密码；确认 MySQL 服务已启动（`net start | findstr -i mysql`）；确认库名是 `reading_share`。

### 问题五：中文全部变成 `???`

**处置**：确认三处字符集一致——建库建表用 `utf8mb4`、JDBC URL 带 `characterEncoding=utf8`、Tomcat 启动加 `-Dfile.encoding=UTF-8`；MySQL 客户端执行时加 `--default-character-set=utf8mb4`。

### 问题六：端口 8080 被占用（`Address already in use: bind`）

```bat
netstat -ano | findstr :8080
tasklist /FI "PID eq <上一步的PID>"
```

要么停掉占用进程，要么把 `server.xml` 的 Connector 端口改成 8081 并同步修改访问地址。

---

## 10. 部署检查清单（交付前逐项确认）

- [ ] `java -version` 为 1.8，`mvn -v` 的 Java 也是 1.8
- [ ] `catalina.bat version` 为 Apache Tomcat/9.0.x
- [ ] `reading_share` 库 7 张表存在且有数据
- [ ] `db.properties` 指向本机可用账号
- [ ] `mvn clean package` 输出 BUILD SUCCESS，WAR 存在
- [ ] `webapps` 下 WAR 已解压出 `JavaEEwork` 目录
- [ ] `curl` 登录页返回 200
- [ ] `call deploy\verify.bat` 三项均为 200，`health.jsp` 返回 `status=ok`
- [ ] 局域网其它设备能打开登录页
- [ ] 七步业务闭环全部通过（含 4 条业务规则的拒绝提示）
