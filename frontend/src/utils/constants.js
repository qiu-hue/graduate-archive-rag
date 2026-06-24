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

export const USER_STATUS = {
  NORMAL: '正常',
  DISABLED: '禁用'
}

export const ARCHIVE_STATUS = {
  NOT_ARCHIVED: '未归档',
  ARCHIVED: '已归档'
}

export const REVIEW_STATUS = {
  PENDING: '待审核',
  INITIAL_PASSED: '初审通过',
  FINAL_PASSED: '终审通过',
  RETURNED: '已退回',
  ARCHIVED: '已归档'
}

export const REVIEW_STATUS_META = {
  [REVIEW_STATUS.PENDING]: { label: REVIEW_STATUS.PENDING, type: 'info' },
  [REVIEW_STATUS.INITIAL_PASSED]: { label: REVIEW_STATUS.INITIAL_PASSED, type: 'primary' },
  [REVIEW_STATUS.FINAL_PASSED]: { label: REVIEW_STATUS.FINAL_PASSED, type: 'success' },
  [REVIEW_STATUS.RETURNED]: { label: REVIEW_STATUS.RETURNED, type: 'danger' },
  [REVIEW_STATUS.ARCHIVED]: { label: REVIEW_STATUS.ARCHIVED, type: 'success' }
}

export const TRANSFER_STATUS = {
  PENDING: '待审核',
  APPROVED: '审核通过',
  ORGANIZING: '整理中',
  SHIPPED: '已寄出',
  RECEIVED: '已签收',
  RETURNED: '已退回'
}

export const TRANSFER_STATUS_META = {
  [TRANSFER_STATUS.PENDING]: { label: TRANSFER_STATUS.PENDING, type: 'info' },
  [TRANSFER_STATUS.APPROVED]: { label: TRANSFER_STATUS.APPROVED, type: 'primary' },
  [TRANSFER_STATUS.ORGANIZING]: { label: TRANSFER_STATUS.ORGANIZING, type: 'warning' },
  [TRANSFER_STATUS.SHIPPED]: { label: TRANSFER_STATUS.SHIPPED, type: '' },
  [TRANSFER_STATUS.RECEIVED]: { label: TRANSFER_STATUS.RECEIVED, type: 'success' },
  [TRANSFER_STATUS.RETURNED]: { label: TRANSFER_STATUS.RETURNED, type: 'danger' }
}

export const MATERIAL_TYPES = {
  GRADUATION_FORM: '毕业生登记表',
  PHYSICAL_EXAM: '体检表',
  INTERNSHIP_REPORT: '实习报告',
  REWARD_CERT: '奖励证书',
  DISCIPLINE_DOC: '处分文件',
  OTHER: '其他材料'
}
