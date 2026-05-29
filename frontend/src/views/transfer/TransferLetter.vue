<template>
  <div>
    <div class="page-header">
      <h2>调档函</h2>
      <div>
        <el-button @click="handlePrint">打印</el-button>
        <el-button type="primary">下载 PDF</el-button>
      </div>
    </div>

    <el-card shadow="never" style="max-width: 800px; margin: 0 auto;">
      <div class="letter">
        <div class="letter-title">XX大学毕业生档案调档函</div>
        <div class="letter-no">编号：{{ transferNo }}</div>

        <div style="margin: 24px 0;">
          <p><strong>{{ receiverUnit }}：</strong></p>
          <p style="text-indent: 2em;">兹有我校 <strong>{{ college }}</strong> <strong>{{ major }}</strong> 专业 <strong>{{ className }}</strong> 班毕业生 <strong>{{ studentName }}</strong>（学号：{{ studentNo }}），因 <strong>{{ reason }}</strong>，需将个人档案转递至贵单位。</p>
        </div>

        <div style="margin: 24px 0;">
          <p><strong>档案材料清单：</strong></p>
          <table class="letter-table">
            <tr><th>序号</th><th>材料名称</th><th>份数</th><th>备注</th></tr>
            <tr><td>1</td><td>毕业生登记表</td><td>1</td><td></td></tr>
            <tr><td>2</td><td>体检表</td><td>1</td><td></td></tr>
            <tr><td>3</td><td>实习报告</td><td>1</td><td></td></tr>
            <tr><td>4</td><td>奖惩记录</td><td>2</td><td>优秀学生奖学金、ACM二等奖</td></tr>
          </table>
        </div>

        <div style="margin-top: 40px; display: flex; justify-content: space-between;">
          <div>经办人：_________________</div>
          <div>联系电话：_________________</div>
        </div>
        <div style="margin-top: 20px; display: flex; justify-content: space-between;">
          <div>
            <div style="border: 1px dashed #999; width: 120px; height: 40px; display: inline-block; text-align: center; line-height: 40px; color: #999; font-size: 12px;">盖章处</div>
          </div>
          <div>日期：{{ date }}</div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ElMessage } from 'element-plus'

// Mock data - in real app from route params + API
const transferNo = 'TF-20260415-001'
const receiverUnit = 'XX科技有限公司'
const college = '计算机学院'
const major = '软件工程'
const className = '软件2101'
const studentName = '张三'
const studentNo = '20210001'
const reason = '就业'
const date = '2026-05-22'

function handlePrint() {
  ElMessage.success('正在准备打印...')
  window.print()
}
</script>

<style scoped>
.page-header { margin-bottom: 16px; display: flex; align-items: center; justify-content: space-between; }
.page-header h2 { font-size: 18px; font-weight: 600; color: #333; }
.letter { padding: 40px; font-size: 15px; line-height: 2; }
.letter-title { text-align: center; font-size: 22px; font-weight: 700; margin-bottom: 8px; }
.letter-no { text-align: center; color: #999; font-size: 13px; }
.letter-table { width: 100%; border-collapse: collapse; }
.letter-table th, .letter-table td { border: 1px solid #333; padding: 6px 12px; text-align: center; font-size: 14px; }
@media print {
  .page-header { display: none; }
  .el-card { box-shadow: none !important; border: none !important; }
}
</style>
