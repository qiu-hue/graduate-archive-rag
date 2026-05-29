# 任务看板 — 毕业生档案管理系统

## 任务卡片格式说明

每张任务卡片 = **背景 + 契约 + 要求 + 验收**，接收人（人或 Agent）不需要额外沟通就能开工。

---

## 阶段 0：项目脚手架

### 任务 0.1：创建 Vue 3 前端项目

**依赖**：无

**执行**：
```bash
cd D:/2026_software_application
npm create vite@latest frontend -- --template vue
cd frontend
npm install vue-router@4 pinia axios element-plus @element-plus/icons-vue
```

创建以下目录结构（空文件先占位）：
```
src/
├── api/
│   └── request.js          # Axios 实例
├── mock/
│   └── index.js            # Mock 开关 + 统一导出
├── components/
│   └── .gitkeep
├── layout/
│   └── .gitkeep
├── router/
│   └── index.js
├── stores/
│   └── .gitkeep
├── utils/
│   └── constants.js        # 状态枚举、角色枚举
├── views/
│   └── .gitkeep
└── assets/
    └── styles/
        └── global.css      # CSS 变量 + 全局样式
```

**验收**：
- [ ] `npm run dev` 能启动，浏览器打开看到 Vite 默认页
- [ ] 目录结构建好，文件存在（空文件可以用 .gitkeep 占位）

---

### 任务 0.2：配置 Axios 实例 + Mock 开关

**依赖**：0.1

**文件**：`src/api/request.js`

**要求**：
- 创建 Axios 实例，baseURL 从环境变量读取，默认 `/api`
- timeout 30s
- 请求拦截器：从 localStorage 读取 token 注入 Authorization 头
- 响应拦截器：解包 `res.data`；401 时清除 token 跳转 `/login`
- 暴露全局开关 `USE_MOCK`（默认 true），放在文件顶部

**数据结构**：
```javascript
// localStorage 存储的 token 键名
const TOKEN_KEY = 'archive_token'

// 统一响应格式（后端约定）
// { code: 200, message: "操作成功", data: {...} }
// { code: 401, message: "Token 已过期", data: null }
```

**验收**：
- [ ] 导入 `request` 后能正常创建请求
- [ ] `USE_MOCK` 变量可被其他文件导入
- [ ] 代码中 import 路径 `@/api/request` 可用（需配 Vite alias）

---

### 任务 0.3：配置 CSS 变量 + 全局样式

**依赖**：0.1

**文件**：`src/assets/styles/global.css`

**CSS 变量**：
```css
:root {
  --el-color-primary: #1677FF;
  --el-border-radius-base: 6px;
  --sidebar-bg: #FAFAFA;
  --sidebar-width: 220px;
  --navbar-height: 48px;
  --content-bg: #F5F5F5;
  --card-bg: #FFFFFF;
}
```

**全局样式**：
- `body` margin 0，font-family 系统默认中文字体
- `#app` 高度 100vh
- 滚动条美化（窄滚动条）

**验收**：
- [ ] `main.js` 中 import 了 global.css
- [ ] 浏览器 DevTools 检查 `:root` 变量存在

---

### 任务 0.4：配置常量枚举

**依赖**：0.1

**文件**：`src/utils/constants.js`

**内容**：

```javascript
// 角色枚举
export const ROLES = {
  ADMIN: 'ADMIN',           // 教务处管理员
  COUNSELOR: 'COUNSELOR',   // 辅导员
  REVIEWER: 'REVIEWER',     // 学院审核人员
  ARCHIVIST: 'ARCHIVIST',   // 档案馆工作人员
  STUDENT: 'STUDENT'        // 毕业生
}

// 角色中文名映射
export const ROLE_LABELS = {
  ADMIN: '教务处管理员',
  COUNSELOR: '辅导员',
  REVIEWER: '学院审核人员',
  ARCHIVIST: '档案馆工作人员',
  STUDENT: '毕业生'
}

// 学生业务状态
export const STUDENT_STATUS = {
  NORMAL: '正常',
  GRADUATED: '已离校',
  DELETED: '已删除'
}

// 档案状态
export const ARCHIVE_STATUS = {
  NOT_ARCHIVED: '未归档',
  ARCHIVED: '已归档'
}

// 材料审核状态 + 对应颜色（Element Plus Tag 的 type）
export const REVIEW_STATUS = {
  PENDING: { label: '待审核', type: 'info' },
  INITIAL_PASSED: { label: '初审通过', type: 'primary' },
  FINAL_PASSED: { label: '终审通过', type: 'success' },
  RETURNED: { label: '已退回', type: 'danger' },
  ARCHIVED: { label: '已归档', type: 'success' }
}

// 转递状态
export const TRANSFER_STATUS = {
  PENDING: '待审核',
  APPROVED: '审核通过',
  ORGANIZING: '整理中',
  SHIPPED: '已寄出',
  RECEIVED: '已签收',
  RETURNED: '已退回'
}
```

**验收**：
- [ ] 文件可被 `import { ROLES } from '@/utils/constants'` 导入

---

### 任务 0.5：配置 Vue Router + 路由表骨架

**依赖**：0.1

**文件**：`src/router/index.js`

**要求**：
- 创建路由表，含以下路由占位（页面组件先写一个简单的 `<div>页面名称</div>`）：
  - `/login` — 公开
  - `/` — MainLayout（占位） + 嵌套子路由：
    - `/dashboard` — 所有角色
    - `/students` — 学生列表（ADMIN/COUNSELOR/REVIEWER/ARCHIVIST）
    - `/students/import` — 学生导入（ADMIN）
    - `/students/:id` — 学生详情（ADMIN/COUNSELOR/REVIEWER/ARCHIVIST）
    - `/grades/import` — 成绩导入（COUNSELOR）
    - `/rewards/entry` — 奖惩录入（COUNSELOR）
    - `/materials` — 材料列表（COUNSELOR/REVIEWER/ARCHIVIST）
    - `/materials/upload` — 材料上传（COUNSELOR）
    - `/materials/review` — 材料审核（REVIEWER/ARCHIVIST）
    - `/transfer/apply` — 调档申请（STUDENT）
    - `/transfer` — 转递记录（ARCHIVIST/STUDENT）
    - `/transfer/letter/:id` — 调档函打印（ARCHIVIST）
    - `/search` — 多条件搜索（所有角色）
  - `/403` — 无权限
  - `/:pathMatch(.*)*` — 404

- 路由守卫（全局前置守卫）：
  - 无 token → 跳 `/login`（`/login` 本身放行）
  - 有 token → 检查 `meta.roles`，角色不匹配跳 `/403`

- 每个路由的 `meta` 含 `roles` 数组和 `title` 字符串

**验收**：
- [ ] URL 手动输入 `/login` 能访问
- [ ] URL 手动输入 `/dashboard` 自动跳转 `/login`（无 token 时）
- [ ] 各路由路径可访问，页面占位文字正确

---

## 阶段 1：登录 + 主布局

### 任务 1.1：Mock 认证数据

**依赖**：0.2

**文件**：`src/mock/auth.js`

**数据内容**：
- 5 个测试用户，每个用户有：
  - id, username, password（明文，Mock 阶段不做加密）, realName, roleCode, college, mustChangePassword

| username | password | realName | role | college |
|----------|----------|----------|------|---------|
| admin | 123456 | 王建国 | ADMIN | — |
| counselor1 | 123456 | 李辅导员 | COUNSELOR | 计算机学院 |
| reviewer1 | 123456 | 张审核 | REVIEWER | 计算机学院 |
| archivist1 | 123456 | 刘馆长 | ARCHIVIST | — |
| student1 | 123456 | 张同学 | STUDENT | 计算机学院 |

**要求**：
- `mockLogin(username, password)` 返回 `{ code: 200, data: { token: 'mock-jwt-xxx', userInfo: {...} } }` 或 `{ code: 401, message: '用户名或密码错误' }`
- `mockGetUserInfo()` 返回当前用户信息（从 localStorage 读 token 反查）

**验收**：
- [ ] admin/123456 登录返回 token
- [ ] admin/wrong 登录返回 401
- [ ] Token 不同用户不一样

---

### 任务 1.2：登录页 P01

**依赖**：0.3, 0.4, 1.1

**文件**：`src/views/login/Login.vue`

**布局要求**：

全屏居中，左右分栏卡片（总宽 800px，居中）：
- 左侧（宽 55%）：渐变蓝色背景（`linear-gradient(135deg, #1677FF, #0958D9)`），白色文字
  - 系统名称"毕业生档案管理系统"（大字 28px 加粗）
  - 副标题"高效 · 安全 · 可追溯"（小字 14px 浅色）
  - 底部装饰小字"Graduate Archive Management System"
- 右侧（宽 45%）：白底表单区
  - 标题"欢迎登录"（20px 加粗）
  - 用户名输入框（placeholder "请输入用户名"，prefix icon user）
  - 密码输入框（placeholder "请输入密码"，prefix icon lock，show-password）
  - 登录按钮（全宽，蓝色，高度 40px）
  - 底部"毕业生档案管理系统 v1.0"（12px 灰色居中）

**交互**：
- 点击登录 → 调用 mockLogin → 成功后存 token + userInfo 到 localStorage + Pinia → `router.push('/dashboard')`
- 失败 → ElMessage.error 提示错误信息
- 登录中 → 按钮显示 loading 状态
- 表单验证：用户名和密码必填，不为空才可提交
- 回车键也可提交

**组件**：el-card 或纯 div（不用 el-card，自定义卡片圆角阴影）+ el-form + el-input + el-button

**验收**：
- [ ] 页面居中显示，左右分栏
- [ ] 左侧渐变蓝色背景，右侧白底表单
- [ ] 输入 admin/123456 点登录 → 跳转仪表盘
- [ ] 输入错误密码 → 红色 toast 提示"用户名或密码错误"
- [ ] 空表单点登录 → 提示必填
- [ ] 登录按钮有 loading 动画

---

### 任务 1.3：主布局 MainLayout

**依赖**：0.3

**文件**：`src/layout/MainLayout.vue`

**布局要求**：

```
┌──────────────────────────────────────────────────┐
│  顶栏 (48px, 白底, 底部 1px 分割线)                │
│  ┌──────────┬───────────────────┬──────────────┐ │
│  │ Logo区域  │   面包屑/标题      │ 🔔 头像 ▼退出 │ │
│  └──────────┴───────────────────┴──────────────┘ │
├──────────┬───────────────────────────────────────┤
│ 侧边栏    │  内容区 (#F5F5F5 背景, padding 20px)   │
│ 宽220px  │                                       │
│ bg       │  <router-view />                      │
│ #FAFAFA  │                                       │
│          │                                       │
│ 导航菜单  │                                       │
│          │                                       │
└──────────┴───────────────────────────────────────┘
```

- 用 `el-container` + `el-header` + `el-aside` + `el-main` 实现
- `el-header` 高度 48px，flex 水平布局，左右两端对齐
- `el-aside` 宽度 220px，背景 #FAFAFA，不折叠
- `el-main` 背景 #F5F5F5，padding 20px，内含 `<router-view />`

**验收**：
- [ ] 三栏布局正确
- [ ] 侧边栏 220px 宽，浅灰背景
- [ ] 内容区可以切换路由（router-view 生效）

---

### 任务 1.4：侧边栏 Sidebar

**依赖**：0.4, 1.3

**文件**：`src/layout/Sidebar.vue`

**要求**：
- 用 `el-menu` 组件，模式 vertical
- 根据当前用户角色（从 userStore 读取）动态显示菜单项
- 点击菜单项 → `router.push(path)`
- 当前路由高亮对应菜单项（`:default-active="$route.path"`）

**菜单结构（按角色）**：

| 菜单项 | 图标 | 路径 | 可见角色 |
|--------|------|------|---------|
| 仪表盘 | Monitor | /dashboard | 全部 |
| 学生管理（子菜单） | User | | |
| — 学生列表 | | /students | ADMIN/COUNSELOR/REVIEWER/ARCHIVIST |
| — 学生导入 | | /students/import | ADMIN |
| — 成绩导入 | | /grades/import | COUNSELOR |
| — 奖惩录入 | | /rewards/entry | COUNSELOR |
| 材料管理（子菜单） | Folder | | |
| — 材料列表 | | /materials | COUNSELOR/REVIEWER/ARCHIVIST |
| — 上传材料 | | /materials/upload | COUNSELOR |
| — 材料审核 | | /materials/review | REVIEWER/ARCHIVIST |
| 转递管理（子菜单） | Promotion | | |
| — 调档申请 | | /transfer/apply | STUDENT |
| — 转递记录 | | /transfer | ARCHIVIST/STUDENT |
| 查询服务 | Search | /search | 全部 |

- 毕业生只看到：仪表盘、调档申请、转递记录、查询服务
- 图标用 `@element-plus/icons-vue` 中的 Monitor/User/Folder/Promotion/Search

**验收**：
- [ ] 切换不同角色登录，侧边栏菜单不同
- [ ] 点击菜单跳转对应路由
- [ ] 当前路由菜单项高亮
- [ ] 子菜单可展开/收起

---

### 任务 1.5：顶栏 Navbar

**依赖**：0.4, 1.3

**文件**：`src/layout/Navbar.vue`

**要求**：
- 左侧：面包屑或固定标题"毕业生档案管理系统"（14px，灰色，可点击回仪表盘）
- 右侧（flex，gap 16px，垂直居中）：
  - 通知铃铛图标（Badge 红点显示未读数，无实际数字时红点即可），点击暂无功能（后续接）
  - 用户头像 + 用户名（el-avatar + 文字），下拉菜单：
    - "修改密码"
    - "退出登录"
- 点击"退出登录"：清除 localStorage token + 清空 userStore → 跳转 `/login`

**验收**：
- [ ] 顶栏显示系统名称 + 用户信息
- [ ] 头像下拉菜单有"退出登录"
- [ ] 点击退出 → 跳回登录页
- [ ] 退出后手动访问 /dashboard → 被路由守卫踢回登录页

---

### 任务 1.6：Pinia userStore

**依赖**：0.1

**文件**：`src/stores/userStore.js`

**State**：
```javascript
{
  token: localStorage.getItem('archive_token') || '',
  userInfo: null,  // { id, username, realName, roleCode, college }
  permissions: []
}
```

**Actions**：
- `login(username, password)` — 调用 mockLogin，存 token + userInfo
- `logout()` — 清空所有 state，清除 localStorage
- `fetchUserInfo()` — 获取当前用户信息（占位，Mock 阶段直接返回 userInfo）

**Getters**：
- `isLoggedIn` — !!token
- `role` — userInfo?.roleCode
- `isAdmin / isCounselor / isReviewer / isArchivist / isStudent` — 角色判断

**验收**：
- [ ] login action 后 state 正确填充
- [ ] logout 后 state 清空、localStorage 清空
- [ ] getters 返回正确的角色布尔值

---

### 任务 1.7：路由守卫完善

**依赖**：1.6

**文件**：`src/router/index.js`（修改 0.5 创建的文件）

**要求**：
- 无 token → 跳 `/login`（白名单：`/login`, `/403`, `/404`）
- 有 token + 无 userInfo → 调 userStore.fetchUserInfo()
- 有 token + 有 userInfo → 检查 `route.meta.roles` 是否包含当前角色
  - 不包含 → 跳 `/403`
  - 包含 → 放行
- 登录后如果 `mustChangePassword` → 弹窗强制修改密码（先占位，弹一个 ElMessageBox 提示"请修改密码"即可）

**验收**：
- [ ] 未登录访问 /dashboard → /login
- [ ] student1 登录后访问 /students/import → /403
- [ ] admin 登录后访问 /students/import → 正常
- [ ] 访问不存在的路由 → /404

---

### 任务 1.8：403 / 404 错误页

**依赖**：无

**文件**：`src/views/error/403.vue`, `src/views/error/404.vue`

**要求**：
- 居中显示，间距合理
- 大号状态码（72px，主色 #1677FF，加粗）
- 描述文字（16px，灰色）：
  - 403："抱歉，您没有权限访问此页面"
  - 404："抱歉，您访问的页面不存在"
- 返回按钮："返回首页"（el-button，点击跳 /dashboard）
- 参考 Ant Design 错误页风格：简洁，留白大

**验收**：
- [ ] 403 页显示正确文案
- [ ] 404 页显示正确文案
- [ ] 点击"返回首页"跳 /dashboard

---

## 阶段 1 总体验收

全部任务完成后，以 admin 身份登录，做以下操作：

- [ ] 登录页视觉效果符合描述
- [ ] 错误密码提示正确
- [ ] 登录后跳转 /dashboard
- [ ] 侧边栏显示全部管理菜单（教务角色）
- [ ] 顶栏显示用户名"王建国"和头像
- [ ] 点击退出回到登录页
- [ ] 切换 student1 登录，侧边栏只显示 4 个菜单项
- [ ] student1 访问 /students/import → 403 页
- [ ] 访问 /abc → 404 页
