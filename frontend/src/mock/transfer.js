const mockTransfers = [
  { id: 1, transferNo: 'TF-20260415-001', studentId: 1, studentName: '张三', studentNo: '20210001', college: '计算机学院',
    receiverUnit: 'XX科技有限公司', receiverAddress: '北京市海淀区中关村大街1号', receiverContact: '王经理', receiverPhone: '13900001111',
    status: '已签收', expressCompany: '顺丰速运', expressNo: 'SF1234567890', shipDate: '2026-04-20', receiveDate: '2026-04-23',
    applicantName: '张同学', applyTime: '2026-04-15 09:30', reviewTime: '2026-04-16 14:00' },
  { id: 2, transferNo: 'TF-20260418-002', studentId: 2, studentName: '李四', studentNo: '20210002', college: '数学学院',
    receiverUnit: 'YY市教育局', receiverAddress: '上海市浦东新区张江路100号', receiverContact: '赵科长', receiverPhone: '13800002222',
    status: '已寄出', expressCompany: 'EMS', expressNo: 'EMS9876543210', shipDate: '2026-04-25', receiveDate: null,
    applicantName: '李同学', applyTime: '2026-04-18 10:00', reviewTime: '2026-04-19 16:30' },
  { id: 3, transferNo: 'TF-20260422-003', studentId: 3, studentName: '王五', studentNo: '20210003', college: '物理学院',
    receiverUnit: 'ZZ县人社局', receiverAddress: '广州市天河区体育西路88号', receiverContact: '钱主任', receiverPhone: '13700003333',
    status: '整理中', expressCompany: '', expressNo: '', shipDate: null, receiveDate: null,
    applicantName: '王同学', applyTime: '2026-04-22 08:00', reviewTime: '2026-04-23 11:00' },
  { id: 4, transferNo: 'TF-20260501-004', studentId: 5, studentName: '孙七', studentNo: '20210005', college: '文学院',
    receiverUnit: 'AA省档案馆', receiverAddress: '成都市锦江区人民南路200号', receiverContact: '孙主任', receiverPhone: '13600005555',
    status: '待审核', expressCompany: '', expressNo: '', shipDate: null, receiveDate: null,
    applicantName: '孙同学', applyTime: '2026-05-01 14:00', reviewTime: null }
]

export function mockGetTransferList(params) {
  return new Promise((resolve) => {
    setTimeout(() => {
      let list = [...mockTransfers]
      if (params.status) list = list.filter(t => t.status === params.status)
      if (params.studentName) list = list.filter(t => t.studentName.includes(params.studentName))
      const page = params.page || 1; const size = params.size || 20
      const total = list.length
      const records = list.slice((page - 1) * size, page * size)
      resolve({ code: 200, data: { records, total, page, size }, message: 'ok' })
    }, 300)
  })
}

export function mockGetTransferDetail(id) {
  return new Promise((resolve) => {
    const t = mockTransfers.find(x => x.id === Number(id))
    resolve({ code: 200, data: t || null, message: t ? 'ok' : 'not found' })
  })
}

export function mockApplyTransfer() {
  return new Promise((resolve) => {
    setTimeout(() => resolve({ code: 200, message: '申请已提交，请等待审核' }), 500)
  })
}

export { mockTransfers }
