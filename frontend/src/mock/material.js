const mockMaterials = [
  { id: 1, materialNo: 'MAT-CS-20210001-001', studentId: 1, studentName: '张三', studentNo: '20210001', college: '计算机学院',
    materialType: 'GRADUATION_FORM', materialTypeLabel: '毕业生登记表', fileName: '登记表_张三.pdf', fileSize: 2048000,
    uploadUserName: '李辅导员', uploadTime: '2026-04-01 14:30',
    reviewStatus: '已归档', precheckFlags: ['READABLE', 'FORMAT_MATCH', 'SIZE_VALID'],
    initialReviewComment: '材料完整，签字齐全', finalReviewComment: '符合归档标准' },
  { id: 2, materialNo: 'MAT-CS-20210001-002', studentId: 1, studentName: '张三', studentNo: '20210001', college: '计算机学院',
    materialType: 'PHYSICAL_EXAM', materialTypeLabel: '体检表', fileName: '体检表_张三.pdf', fileSize: 1536000,
    uploadUserName: '李辅导员', uploadTime: '2026-04-02 10:15',
    reviewStatus: '已归档', precheckFlags: ['READABLE', 'FORMAT_MATCH', 'SIZE_VALID'],
    initialReviewComment: '通过', finalReviewComment: '通过' },
  { id: 3, materialNo: 'MAT-CS-20210001-003', studentId: 1, studentName: '张三', studentNo: '20210001', college: '计算机学院',
    materialType: 'INTERNSHIP_REPORT', materialTypeLabel: '实习报告', fileName: '实习报告_张三.pdf', fileSize: 3210000,
    uploadUserName: '李辅导员', uploadTime: '2026-04-03 09:00',
    reviewStatus: '待审核', precheckFlags: ['READABLE', 'FORMAT_MATCH', 'SIZE_VALID'],
    initialReviewComment: '', finalReviewComment: '' },
  { id: 4, materialNo: 'MAT-CS-20210002-001', studentId: 2, studentName: '李四', studentNo: '20210002', college: '数学学院',
    materialType: 'GRADUATION_FORM', materialTypeLabel: '毕业生登记表', fileName: '登记表_李四.pdf', fileSize: 1890000,
    uploadUserName: '李辅导员', uploadTime: '2026-04-01 16:00',
    reviewStatus: '初审通过', precheckFlags: ['READABLE', 'FORMAT_MATCH', 'SIZE_VALID'],
    initialReviewComment: '初审通过', finalReviewComment: '' },
  { id: 5, materialNo: 'MAT-CS-20210002-002', studentId: 2, studentName: '李四', studentNo: '20210002', college: '数学学院',
    materialType: 'PHYSICAL_EXAM', materialTypeLabel: '体检表', fileName: '体检表_李四.pdf', fileSize: 1450000,
    uploadUserName: '李辅导员', uploadTime: '2026-04-02 11:00',
    reviewStatus: '已退回', precheckFlags: ['READABLE', 'FORMAT_MISMATCH', 'SIZE_VALID'],
    initialReviewComment: '文件格式不符合要求，请重新扫描上传', finalReviewComment: '' },
  { id: 6, materialNo: 'MAT-CS-20210003-001', studentId: 3, studentName: '王五', studentNo: '20210003', college: '物理学院',
    materialType: 'GRADUATION_FORM', materialTypeLabel: '毕业生登记表', fileName: '登记表_王五.pdf', fileSize: 2100000,
    uploadUserName: '李辅导员', uploadTime: '2026-04-05 08:30',
    reviewStatus: '待审核', precheckFlags: ['READABLE', 'FORMAT_MATCH', 'SIZE_VALID'],
    initialReviewComment: '', finalReviewComment: '' }
]

export function mockGetMaterialList(params) {
  return new Promise((resolve) => {
    setTimeout(() => {
      let list = [...mockMaterials]
      if (params.reviewStatus) list = list.filter(m => m.reviewStatus === params.reviewStatus)
      if (params.materialType) list = list.filter(m => m.materialType === params.materialType)
      if (params.studentName) list = list.filter(m => m.studentName.includes(params.studentName))
      const page = params.page || 1
      const size = params.size || 20
      const total = list.length
      const records = list.slice((page - 1) * size, page * size)
      resolve({ code: 200, data: { records, total, page, size }, message: 'ok' })
    }, 300)
  })
}

export function mockGetMaterialDetail(id) {
  return new Promise((resolve) => {
    const m = mockMaterials.find(x => x.id === Number(id))
    resolve({ code: 200, data: m || null, message: m ? 'ok' : 'not found' })
  })
}

export function mockUploadMaterial() {
  return new Promise((resolve) => {
    setTimeout(() => resolve({ code: 200, message: '上传成功', data: { precheckFlags: ['READABLE', 'FORMAT_MATCH', 'SIZE_VALID'] } }), 500)
  })
}

export { mockMaterials }
