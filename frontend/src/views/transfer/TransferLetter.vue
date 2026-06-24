<template>
  <div class="letter-page">
    <div class="letter-toolbar">
      <div>
        <h2>调档函预览</h2>
        <p>确认内容后可直接打印或保存为 PDF</p>
      </div>
      <div class="toolbar-actions">
        <el-button @click="$router.back()">返回</el-button>
        <el-button @click="handlePrint">打印</el-button>
        <el-button type="primary" @click="handlePrint">下载 PDF</el-button>
      </div>
    </div>

    <div v-loading="loading" class="letter-card">
      <el-empty v-if="!loading && !transfer" description="未找到调档记录" />
      <div v-else-if="transfer" class="letter">
        <div class="letter-head">
          <div class="school-name">毕业生档案管理系统</div>
          <div class="letter-title">毕业生档案调档函</div>
          <div class="letter-no">编号：{{ transfer.transferNo }}</div>
        </div>

        <div class="letter-section">
          <p><strong>{{ transfer.receiverUnit }}：</strong></p>
          <p class="indent">
            兹有我校 <strong>{{ transfer.college || '____' }}</strong>
            <strong>{{ transfer.major || '____' }}</strong> 专业
            <strong>{{ transfer.className || '____' }}</strong> 班毕业生
            <strong>{{ transfer.studentName }}</strong>
            （学号：{{ transfer.studentNoField }}），因毕业生档案转递需要，需将个人档案转递至贵单位。
          </p>
        </div>

        <div class="letter-section">
          <p><strong>接收信息：</strong></p>
          <table class="letter-table">
            <tbody>
              <tr><th>接收单位</th><td>{{ transfer.receiverUnit }}</td></tr>
              <tr><th>接收地址</th><td>{{ transfer.receiverAddress }}</td></tr>
              <tr><th>联系人</th><td>{{ transfer.receiverContact }}</td></tr>
              <tr><th>联系电话</th><td>{{ transfer.receiverPhone }}</td></tr>
            </tbody>
          </table>
        </div>

        <div class="letter-section">
          <p><strong>档案材料清单：</strong></p>
          <table class="letter-table">
            <thead>
              <tr><th>序号</th><th>材料名称</th><th>份数</th><th>备注</th></tr>
            </thead>
            <tbody>
              <tr><td>1</td><td>毕业生登记表</td><td>1</td><td></td></tr>
              <tr><td>2</td><td>体检表</td><td>1</td><td></td></tr>
              <tr><td>3</td><td>实习报告</td><td>1</td><td></td></tr>
              <tr><td>4</td><td>成绩、奖惩及其他归档材料</td><td>若干</td><td>以系统归档记录为准</td></tr>
            </tbody>
          </table>
        </div>

        <div class="letter-footer">
          <div>经办人：_________________</div>
          <div>联系电话：________________</div>
        </div>
        <div class="letter-footer stamp-row">
          <div class="stamp">盖章处</div>
          <div>日期：{{ today }}</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { printLetter } from '@/api/transfer'

const route = useRoute()
const loading = ref(false)
const transfer = ref(null)
const today = computed(() => new Date().toISOString().slice(0, 10))

onMounted(loadLetter)

async function loadLetter() {
  loading.value = true
  try {
    const res = await printLetter(route.params.id)
    if (res.code === 200) {
      transfer.value = res.data
    } else {
      ElMessage.error(res.message || '加载调档函失败')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载调档函失败')
  } finally {
    loading.value = false
  }
}

function handlePrint() {
  window.print()
}
</script>

<style scoped>
.letter-page {
  min-height: 100vh;
  padding: 32px 24px 48px;
  background:
    radial-gradient(circle at 14% 0%, rgba(209, 158, 75, 0.16), transparent 28%),
    radial-gradient(circle at 88% 8%, rgba(15, 96, 155, 0.16), transparent 30%),
    #eeeae1;
}

.letter-toolbar {
  width: min(100%, 980px);
  margin: 0 auto 18px;
  padding: 16px 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  border: 1px solid rgba(16, 75, 113, 0.18);
  border-radius: 8px;
  background: rgba(255, 253, 248, 0.96);
  box-shadow: 0 12px 32px rgba(32, 48, 66, 0.12);
}

.letter-toolbar h2 {
  margin: 0;
  font-size: 20px;
  font-weight: 800;
  color: #123855;
}

.letter-toolbar p {
  margin-top: 4px;
  color: #5d6d7e;
  font-size: 13px;
}

.toolbar-actions {
  display: flex;
  gap: 8px;
}

.letter-card {
  width: min(100%, 980px);
  min-height: 980px;
  margin: 0 auto;
  padding: 0;
  border: 1px solid #ddd8cc;
  border-radius: 4px;
  background: #fff;
  box-shadow: 0 22px 58px rgba(31, 41, 55, 0.18);
}

.letter {
  width: 794px;
  min-height: 1123px;
  margin: 0 auto;
  padding: 72px 82px 64px;
  color: #172538;
  font-size: 16px;
  line-height: 2.05;
  background: #fff;
}

.letter-head {
  text-align: center;
  margin-bottom: 36px;
  border-bottom: 2px solid #123855;
  padding-bottom: 20px;
}

.school-name {
  color: #123855;
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 2px;
  margin-bottom: 14px;
}

.letter-title {
  font-size: 28px;
  line-height: 1.25;
  font-weight: 800;
  margin-bottom: 8px;
}

.letter-no {
  color: #5d6d7e;
  font-size: 14px;
}

.letter-section {
  margin: 24px 0;
}

.indent {
  text-indent: 2em;
}

.letter-table {
  width: 100%;
  border-collapse: collapse;
}

.letter-table th,
.letter-table td {
  border: 1px solid #333;
  padding: 8px 12px;
  text-align: center;
  font-size: 15px;
}

.letter-footer {
  margin-top: 40px;
  display: flex;
  justify-content: space-between;
}

.stamp-row {
  margin-top: 20px;
}

.stamp {
  border: 1px dashed #999;
  width: 120px;
  height: 40px;
  text-align: center;
  line-height: 40px;
  color: #999;
  font-size: 12px;
}

@media print {
  @page {
    size: A4;
    margin: 0;
  }

  html,
  body {
    background: #fff !important;
  }

  .letter-page {
    padding: 0;
    background: #fff;
  }

  .letter-toolbar {
    display: none;
  }

  .letter-card {
    width: 100%;
    min-height: auto;
    margin: 0;
    box-shadow: none !important;
    border: none !important;
  }

  .letter {
    width: 794px;
    min-height: 1123px;
    padding: 72px 82px 64px;
  }
}
</style>
