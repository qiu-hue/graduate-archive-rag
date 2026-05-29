export const ROLES = {
  ADMIN: 'ADMIN',
  COUNSELOR: 'COUNSELOR',
  REVIEWER: 'REVIEWER',
  ARCHIVIST: 'ARCHIVIST',
  STUDENT: 'STUDENT'
}

export const ROLE_LABELS = {
  ADMIN: '教务处管理员',
  COUNSELOR: '辅导员',
  REVIEWER: '学院审核人员',
  ARCHIVIST: '档案馆工作人员',
  STUDENT: '毕业生'
}

export const STUDENT_STATUS = {
  NORMAL: '正常',
  GRADUATED: '已离校',
  DELETED: '已删除'
}

export const ARCHIVE_STATUS = {
  NOT_ARCHIVED: '未归档',
  ARCHIVED: '已归档'
}

export const REVIEW_STATUS = {
  PENDING: { label: '待审核', type: 'info' },
  INITIAL_PASSED: { label: '初审通过', type: 'primary' },
  FINAL_PASSED: { label: '终审通过', type: 'success' },
  RETURNED: { label: '已退回', type: 'danger' },
  ARCHIVED: { label: '已归档', type: 'success' }
}

export const TRANSFER_STATUS = {
  PENDING: '待审核',
  APPROVED: '审核通过',
  ORGANIZING: '整理中',
  SHIPPED: '已寄出',
  RECEIVED: '已签收',
  RETURNED: '已退回'
}

export const MATERIAL_TYPES = {
  GRADUATION_FORM: '毕业生登记表',
  PHYSICAL_EXAM: '体检表',
  INTERNSHIP_REPORT: '实习报告',
  REWARD_CERT: '奖励证书',
  DISCIPLINE_DOC: '处分文件',
  OTHER: '其他材料'
}
