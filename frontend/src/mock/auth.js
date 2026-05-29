import { TOKEN_KEY } from '@/api/request'

const mockUsers = [
  { id: 1, username: 'admin', password: '123456', realName: '王建国', roleCode: 'ADMIN', college: '', mustChangePassword: false },
  { id: 2, username: 'counselor1', password: '123456', realName: '李辅导员', roleCode: 'COUNSELOR', college: '计算机学院', mustChangePassword: false },
  { id: 3, username: 'reviewer1', password: '123456', realName: '张审核', roleCode: 'REVIEWER', college: '计算机学院', mustChangePassword: false },
  { id: 4, username: 'archivist1', password: '123456', realName: '刘馆长', roleCode: 'ARCHIVIST', college: '', mustChangePassword: false },
  { id: 5, username: 'student1', password: '123456', realName: '张同学', roleCode: 'STUDENT', college: '计算机学院', mustChangePassword: false }
]

function generateToken(user) {
  return `mock-jwt-${user.roleCode.toLowerCase()}-${user.id}-${Date.now()}`
}

export function mockLogin(username, password) {
  return new Promise((resolve) => {
    setTimeout(() => {
      const user = mockUsers.find(u => u.username === username && u.password === password)
      if (user) {
        const token = generateToken(user)
        const { password, ...userInfo } = user
        localStorage.setItem(TOKEN_KEY, token)
        localStorage.setItem('archive_user', JSON.stringify(userInfo))
        resolve({ code: 200, message: '登录成功', data: { token, userInfo } })
      } else {
        resolve({ code: 401, message: '用户名或密码错误', data: null })
      }
    }, 500)
  })
}

export function mockGetUserInfo() {
  return new Promise((resolve) => {
    const userInfo = JSON.parse(localStorage.getItem('archive_user') || 'null')
    if (userInfo) {
      resolve({ code: 200, data: userInfo, message: 'ok' })
    } else {
      resolve({ code: 401, message: '未登录', data: null })
    }
  })
}
