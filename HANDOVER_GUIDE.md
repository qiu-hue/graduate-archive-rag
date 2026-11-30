# 毕业生档案管理系统 — 交接指南

最后更新：2026-11-06

---

## 一、快速上手

### 1. 克隆项目

```bash
git clone https://github.com/na1aChen/graduate-archive-system.git
cd graduate-archive-system
```

### 2. 初始化数据库

```bash
mysql -u root -proot -e "DROP DATABASE IF EXISTS graduate_archive; CREATE DATABASE graduate_archive DEFAULT CHARACTER SET utf8mb4 DEFAULT COLLATE utf8mb4_unicode_ci;"
mysql -u root -proot --default-character-set=utf8mb4 graduate_archive < backend/src/main/resources/init.sql
```

> 如果报 ERROR 1050（表已存在），先执行第一行删库重建。如果报 ERROR 1067（Invalid default value），检查是否加了 `--default-character-set=utf8mb4`。

### 3. 启动服务

数据库确保已启动：`net start MySQL80`

**终端 1 — Python RAG 语义检索**：
```powershell
cd graduate-archive-system/rag_service
py -3.12 -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
.\.venv\Scripts\python.exe scripts\build_index.py
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8001
```

第一次构建索引会下载 `BAAI/bge-small-zh-v1.5`。RAG 服务未启动时，普通业务功能仍可使用，但智能客服会提示检索服务不可用。

**终端 2 — 后端**（CMD，不要 PowerShell）：
```bash
cd graduate-archive-system/backend
mvn spring-boot:run
```

**终端 3 — 前端**（CMD，不要 PowerShell）：
```bash
cd graduate-archive-system/frontend
npx vite
```

浏览器访问：**http://localhost:5173**

---

## 二、预设账号（密码均为 `1`）

| 用户名 | 角色 | 职责一句话 | 关联学生 |
|--------|------|-----------|---------|
| `admin` | 教务处管理员 | super admin，什么都能做 | — |
| `counselor1` | 辅导员 | 上传材料/导入成绩/录入奖惩（仅本学院） | — |
| `reviewer1` | 学院审核人员 | 材料初审（仅本学院） | — |
| `archivist1` | 档案馆工作人员 | 材料终审 + 档案转递全流程 | — |
| `student1` | 毕业生 | 提交调档申请、查看本人进度 | 孙七（20210005） |

> counselor1 和 reviewer1 的学院均为"计算机学院"。admin 和 archivist1 无学院限制。

---

## 三、角色与业务流程

```
辅导员上传材料 → 学院审核员初审 → 档案馆终审归档 → 毕业生申请调档 → 档案馆处理转递（审→整→寄→签）
```

- **admin**：不在这条链路上。可代做任何角色的操作（紧急兜底/测试用）。
- **counselor1**：只能上传本学院学生的材料。跨学院会被拦截。
- **reviewer1**：只能初审本学院学生的材料。
- **archivist1**：终审通过后自动检查 3 种必需材料是否齐全 → 齐全则自动置为"已归档"。
- **student1**：只有档案"已归档"后才能提交调档申请。

### 数据隔离规则

| 角色 | 可见范围 |
|------|---------|
| ADMIN / ARCHIVIST | 全校所有数据 |
| COUNSELOR / REVIEWER | 仅本学院数据（按 users.college 过滤） |
| STUDENT | 仅本人数据 |

### 关键约束

1. 同一学生同类型必需材料只能上传一份（DB UNIQUE 约束）
2. 材料退回 → 审核意见必填
3. 仅"待审核"或"已退回"的材料可删除
4. 未归档学生不可申请调档

---

## 四、快速验证测试（5 分钟）

### 前置：准备测试数据

student1 已关联孙七（20210005，计算机学院，已归档）。如果数据库刚初始化，孙七已有"已归档"状态，可直接跳到步骤 4。

### 流程

1. **admin 登录** → 侧边栏应显示：学生管理、材料管理、转递管理、查询服务、用户管理（共 5 组）
2. **counselor1 登录** → 仪表盘"本学院学生"应为 2（张三 + 孙七，都在计算机学院）
3. **counselor1** → 上传材料 → 选孙七 → 逐个上传 dengjibiao/tijianbiao/shixibaogao PDF
4. **reviewer1 登录** → 材料审核 → 初审这 3 条（通过或退回均可）
5. **archivist1 登录** → 材料审核 → 终审通过 → 验证：学生列表里孙七状态变为"已归档"
6. **student1 登录** → 仪表盘应显示个人信息面板 + 档案状态
7. **student1** → 调档申请 → 填写接收单位信息 → 提交
8. **archivist1 登录** → 转递记录 → 审核→整理→寄出→签收

---

## 五、测试文件

| 内容 | 位置（仓库内） |
|------|--------------|
| 学生信息 100 条 | `test-files/学生信息_100条.xlsx` |
| 成绩导入 583 条 | `test-files/成绩导入_583条.xlsx` |
| 成绩模板 | `test-files/成绩模板/成绩导入模板.xlsx` |
| 奖惩模板 | `test-files/奖惩模板/奖惩录入模板.xlsx` |
| 300 个示例 PDF | `test-files/档案材料/示例PDF/` |
| PDF 命名格式 | `dengjibiao_{学号}.pdf` / `tijianbiao_{学号}.pdf` / `shixibaogao_{学号}.pdf` |

PDF 均为最小合法 PDF（占位符，内容为空）。

---

## 六、技术要点

| 项目 | 说明 |
|------|------|
| 前端 | Vue 3 + Element Plus + Vite，`localhost:5173` |
| 后端 | Spring Boot 3.2 + MyBatis-Plus，`localhost:8080` |
| 语义检索 | Python FastAPI + BGE 向量检索 + BM25，`localhost:8001` |
| 数据库 | MySQL 8.0，库名 `graduate_archive`；本地默认 `root/root`，Cloud Studio 使用 `root/11119999` |
| 认证 | JWT（2h 过期），SecurityUtils 工具类可从 SecurityContext 取当前用户信息 |
| 权限 | 三层校验：前端路由 meta.roles → @PreAuthorize 注解 → Service 层数据过滤 |
| 重置密码 | admin 在用户管理页可重置他人密码；导入学生默认密码 `1` |

### 知识库管理

- 仅 `ADMIN` 可访问“系统管理 → 知识库管理”。
- 支持文字型 PDF，单个文件上限 20MB、500 页、30 万字；扫描件需先 OCR。
- 文档可设置适用角色、启用状态、生效时间和失效时间。
- RAG 只读取“已启用且当前在有效期内”的文档。
- 业务上使用“禁用”停止检索，不提供删除接口。
- 已有数据库可执行以下升级脚本：

```powershell
mysql -u root -proot graduate_archive < backend/src/main/resources/db/upgrade_knowledge_documents.sql
```

---

## 七、修改日志

> 每次 clone 后做修改，请在下面追加记录。格式：日期 / 操作人 / 改动摘要。

### 2026-06-05

| 操作人 | 改动 |
|--------|------|
| Claude | **v1.2** — ADMIN 升级为 super admin（后端所有 @PreAuthorize + 前端路由/侧边栏全部放开） |
| Claude | **v1.2** — 学院数据隔离：辅导员和审核员只能查看/操作本学院数据 |
| Claude | **v1.2** — 仪表盘差异化：5 个角色各返回不同的统计卡片 |
| Claude | **v1.2** — 学生仪表盘新增个人信息面板（姓名/学号/学院/专业/班级/档案状态） |
| Claude | **v1.2** — 查询服务角色过滤实现（学生只看本人，辅导员/审核看本学院） |
| Claude | **v1.2** — 材料上传增加辅导员跨学院拦截 |
| Claude | **v1.2** — JWT 扩展 college + studentId 字段，新增 SecurityUtils 工具类 |
| Claude | **v1.2** — 密码统一改为 `1`（init.sql + 导入创号默认密码） |
| Claude | **v1.2** — init.sql 数据修正：孙七学院→计算机学院，student1 关联→student_id=4 |
| Claude | 新增 `test-files/` 和 `docs/` 目录入仓库 |
| Claude | 推送 commit `0413176` |
| | |

### 2026-11-06

| 操作人 | 改动 |
|--------|------|
| Codex | 新增 Python FastAPI 语义检索服务与 RAG 客服 |
| Codex | 新增 ADMIN 知识库 PDF 管理、启停、有效期和索引重建 |
| Codex | 新增 `knowledge_documents` 表及数据库升级脚本 |
| Codex | 交接文档补充 RAG 启动、初始化和云端部署说明 |

### 模板（后续修改请复制此格式）

```
| 日期 | 操作人 | 改动 |
|------|--------|------|
| 2026-xx-xx | xxx | 简要描述 |
```

---

## 八、常见问题

**Q: init.sql 报 ERROR 1067 "Invalid default value"**
A: 数据库字符集不是 utf8mb4。先删库再用 `DEFAULT CHARACTER SET utf8mb4` 重建。

**Q: 前端报 401 / 登录后立即跳回登录页**
A: 后端没启动，或者后端刚重启但前端还在用旧 JWT。清除浏览器 localStorage 重新登录。

**Q: 仪表盘计数显示 0 或不正确**
A: 确认已重新登录（JWT 结构在 v1.2 变更过，旧 token 不含 college 字段）。

**Q: mvn 命令找不到**
A: 需要安装 Maven 并配置环境变量，或用 IDEA 直接打开 backend 目录启动。

**Q: 辅导员上传材料提示"只能上传本学院学生的材料"**
A: 该学生不属于辅导员的学院。counselor1 学院=计算机学院，只能上传计算机学院的学生。

**Q: student1 申请调档提示"档案未归档"**
A: 需要先由 archivist1 对孙七的 3 种必需材料全部终审通过，系统才会自动置为"已归档"。
