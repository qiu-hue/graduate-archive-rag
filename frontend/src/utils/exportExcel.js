import * as XLSX from 'xlsx'

export function exportRowsToExcel(rows, columns, filename, sheetName = '数据') {
  const data = rows.map(row => {
    const item = {}
    columns.forEach(column => {
      item[column.title] = typeof column.value === 'function' ? column.value(row) : row[column.value]
    })
    return item
  })
  const sheet = XLSX.utils.json_to_sheet(data)
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, sheetName)
  XLSX.writeFile(book, filename)
}

export function todayText() {
  return new Date().toISOString().slice(0, 10)
}
