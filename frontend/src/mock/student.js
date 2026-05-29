const colleges = ['计算机学院', '数学学院', '物理学院', '化学学院', '文学院']
const majors = { '计算机学院': ['软件工程', '计算机科学与技术', '人工智能'], '数学学院': ['应用数学', '统计学'], '物理学院': ['物理学', '光电信息'], '化学学院': ['化学', '材料化学'], '文学院': ['汉语言文学', '新闻学'] }

const mockStudents = []
for (let i = 1; i <= 30; i++) {
  const college = colleges[i % colleges.length]
  const majorList = majors[college]
  const major = majorList[i % majorList.length]
  mockStudents.push({
    id: i,
    studentNo: `2021${String(i).padStart(4, '0')}`,
    name: ['张三', '李四', '王五', '赵六', '孙七', '周八', '吴九', '郑十', '陈一一', '刘二二',
      '黄三三', '林四四', '何五五', '郭六六', '高七七', '罗八八', '梁九九', '宋十十', '唐十一', '韩十二',
      '冯十三', '董十四', '袁十五', '邓十六', '许十七', '傅十八', '沈十九', '曾二十', '彭二一', '吕二二'][i - 1],
    gender: i % 3 === 0 ? '女' : '男',
    college,
    major,
    className: `${major.slice(0, 2)}21${String(i % 3 + 1).padStart(2, '0')}`,
    enrollmentYear: 2021,
    graduationYear: 2025,
    phone: `138${String(10000000 + i).slice(0, 8)}`,
    email: `student${i}@university.edu.cn`,
    archiveStatus: i <= 18 ? '已归档' : '未归档',
    status: i === 25 ? '已离校' : i === 30 ? '已删除' : '正常'
  })
}

export function mockGetStudentList(params) {
  return new Promise((resolve) => {
    setTimeout(() => {
      let list = [...mockStudents].filter(s => s.status !== '已删除')
      if (params.name) list = list.filter(s => s.name.includes(params.name))
      if (params.studentNo) list = list.filter(s => s.studentNo.includes(params.studentNo))
      if (params.college) list = list.filter(s => s.college === params.college)
      if (params.status) list = list.filter(s => s.status === params.status)
      const page = params.page || 1
      const size = params.size || 20
      const total = list.length
      const records = list.slice((page - 1) * size, page * size)
      resolve({ code: 200, data: { records, total, page, size }, message: 'ok' })
    }, 300)
  })
}

export function mockGetStudentDetail(id) {
  return new Promise((resolve) => {
    setTimeout(() => {
      const student = mockStudents.find(s => s.id === Number(id))
      if (student) {
        resolve({ code: 200, data: { ...student, archiveCompleteness: student.archiveStatus === '已归档' ? '3/3' : '2/3' }, message: 'ok' })
      } else {
        resolve({ code: 404, message: '学生不存在', data: null })
      }
    }, 200)
  })
}

export { mockStudents }
