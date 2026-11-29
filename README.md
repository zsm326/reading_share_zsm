# 读书笔记分享系统

基于 Struts2.5 + JSP + 原生 JDBC 的读书笔记分享平台，支持书籍投稿审核、封面上传审核、书单管理与笔记互动。

## 技术栈

| 分类 | 技术 |
| --- | --- |
| 后端 | **Java EE 8（`javax.servlet.*`）**、Struts 2.5.30、原生 JDBC |
| 前端 | JSP 2.3、JSTL、Bootstrap 3 |
| 数据库 | MySQL 8.0（utf8mb4） |
| 构建 | Maven 3.8+ |
| 运行环境 | JDK 8、**Apache Tomcat 9.0.x**（禁止 Tomcat 10+ / `jakarta.*`） |

本项目严格使用 Java EE 8 技术基线（`javax.*`），未引入 Jakarta EE、`jakarta.*` 或 Spring Boot 3 依赖。

## 功能

1. **用户模块** —— 注册登录，区分管理员与普通用户，未登录访问受保护页面自动跳转登录
2. **书籍分享审核** —— 普通用户提交的书籍为待审核状态，管理员审核通过后才对外展示，驳回则不公开
3. **封面上传审核** —— 仅书籍分享者可上传封面，普通用户上传的封面需管理员单独审核；书籍审核与封面审核互不干扰
4. **书单管理** —— 创建公开或私有书单，将书籍加入书单，公开书单在书单广场展示
5. **笔记互动** —— 撰写读书笔记，支持收藏书单 / 笔记与评论

## 环境要求

- JDK 8
- Maven 3.6+
- MySQL 5.7 / 8.0
- Tomcat 9

## 部署步骤

完整、可从零复现的部署手册见 **[DEPLOY.md](DEPLOY.md)**（含环境校验、数据库初始化、WAR 构建、独立 Tomcat9 实例、故障分支与交付检查清单）。以下步骤为本地开发快速入口。

### 1. 初始化数据库

导入项目根目录的 `reading_share.sql`，脚本会自动创建 `reading_share` 库（字符集 utf8mb4），并完成建表与演示数据初始化。

```bash
mysql -uroot -p --default-character-set=utf8mb4 < reading_share.sql
```

也可使用 Navicat 等工具直接执行该脚本。

### 2. 修改数据库配置

编辑 `src/main/resources/db.properties`，改为本机 MySQL 账号密码：

```properties
jdbc.url=jdbc:mysql://localhost:3306/reading_share?useUnicode=true&characterEncoding=utf8&useSSL=false
jdbc.username=root
jdbc.password=123456
```

### 3. 编译并启动

```bash
mvn clean package -DskipTests
```

在 IDEA 中配置 Tomcat 9 Local，Deployment 选择 `target/JavaEEwork.war`（或 `war exploded`），Application context 设为 `/JavaEEwork`，启动后访问：

```
http://localhost:8080/JavaEEwork/
```

### 4. 预设账号

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| admin | admin123 | 管理员 |
| zhangsan | 123456 | 普通用户 |
| lisi | 123456 | 普通用户 |
| wangwu | 123456 | 普通用户 |

## 配对部署验证

本项目已由搭档 **ludaqian** 在其本地 JDK 8 + Tomcat 9 环境中依据本仓库 `DEPLOY.md` 独立部署成功（搭档口头确认）。截至实验八报告生成时，尚未收到搭档回传的截图、issue 链接或签名文字，因此此处不附伪造链接；证据到位后将更新为：搭档姓名、部署环境、部署时间、issue 链接/截图文件名，并同步写入实验七/八报告。

本机的可复现自检记录见 `deploy/verify.bat` 输出（`screenshots/exp7_verify_output.txt`）与 `health.jsp` 截图（`screenshots/exp7_01_health_check.png`）。
