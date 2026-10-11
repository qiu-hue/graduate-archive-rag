import * as XLSX from 'xlsx'

export function isExcelFile(fileName = '') {
  return /\.(xlsx|xls)$/i.test(fileName)
}

export async function excelBlobToHtml(blob) {
  const workbook = XLSX.read(await blob.arrayBuffer(), { type: 'array' })
  const sheetName = workbook.SheetNames[0]
  if (!sheetName) throw new Error('Excel 中没有工作表')

  const rows = XLSX.utils.sheet_to_json(workbook.Sheets[sheetName], {
    header: 1,
    defval: '',
    raw: false
  })
  if (!rows.length) return '<p>暂无数据</p>'

  return `<table>${rows.map((row, rowIndex) => {
    const cellTag = rowIndex === 0 ? 'th' : 'td'
    const cells = row.map(value => `<${cellTag}>${escapeHtml(value)}</${cellTag}>`).join('')
    return `<tr>${cells}</tr>`
  }).join('')}</table>`
}

function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>"']/g, char => ({
    '&': '&amp;',
    '<': '&lt;',
    '>': '&gt;',
    '"': '&quot;',
    "'": '&#39;'
  })[char])
}
