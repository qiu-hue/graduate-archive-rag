<template>
  <div v-loading="loading" class="resume-page">
    <div class="page-header">
      <div>
        <h2>我的简历</h2>
        <p class="page-subtitle">简历内容根据本人成绩、奖惩和归档材料自动生成</p>
      </div>
      <div class="header-actions">
        <el-tag v-if="profile" :type="profile.aiGenerated ? 'success' : 'info'" effect="plain">
          {{ profile.aiGenerated ? (profile.aiModel || 'DeepSeek') + ' 智能生成' : '本地智能生成' }}
        </el-tag>
        <el-button :icon="Refresh" @click="loadProfile">刷新预览</el-button>
        <el-button type="primary" :icon="Download" :loading="downloading" :disabled="!profile" @click="handleDownload">
          下载 Word
        </el-button>
      </div>
    </div>

    <div class="resume-layout">
      <el-card shadow="never" class="profile-card">
        <div class="avatar-area">
          <el-avatar :size="112" :src="avatarUrl" class="avatar">
            <el-icon :size="38"><UserFilled /></el-icon>
          </el-avatar>
          <el-upload
            action=""
            accept=".jpg,.jpeg,.png"
            :show-file-list="false"
            :http-request="handleAvatarUpload"
          >
            <el-button :icon="Upload" :loading="avatarUploading">上传头像</el-button>
          </el-upload>
          <span class="avatar-tip">JPG / PNG，最大 5MB</span>
        </div>

        <div class="profile-name">{{ profile?.student?.name || '-' }}</div>
        <div class="profile-meta">{{ profile?.student?.studentNo || '-' }} · {{ profile?.student?.major || '-' }}</div>

        <el-divider />

        <div class="stat-grid">
          <div class="stat-item">
            <span class="stat-value">{{ profile?.stats?.courseCount ?? 0 }}</span>
            <span class="stat-label">课程</span>
          </div>
          <div class="stat-item">
            <span class="stat-value">{{ profile?.stats?.creditTotal || '0' }}</span>
            <span class="stat-label">学分</span>
          </div>
          <div class="stat-item">
            <span class="stat-value">{{ profile?.stats?.averageScore || '-' }}</span>
            <span class="stat-label">平均分</span>
          </div>
          <div class="stat-item">
            <span class="stat-value">{{ profile?.stats?.rewardCount ?? 0 }}</span>
            <span class="stat-label">奖励</span>
          </div>
        </div>

        <div class="progress-title">
          <span>档案完整度</span>
          <strong>{{ profile?.stats?.archiveCompleteness || '0/0' }}</strong>
        </div>
        <el-progress
          :percentage="profile?.stats?.archiveCompletenessRate || 0"
          :status="profile?.stats?.archiveCompletenessRate >= 100 ? 'success' : undefined"
        />

        <div v-if="profile?.warnings?.length" class="warning-list">
          <div v-for="warning in profile.warnings" :key="warning" class="warning-item">
            <el-icon><Warning /></el-icon>
            <span>{{ warning }}</span>
          </div>
        </div>
      </el-card>

      <el-card shadow="never" class="preview-card">
        <div v-if="profile" class="resume-sheet">
          <div class="sheet-header">
            <div>
              <h1>{{ profile.student.name }}</h1>
              <p>{{ profile.student.college }} · {{ profile.student.major }} · {{ profile.student.className }}</p>
              <p>{{ profile.student.phone || '电话待完善' }} · {{ profile.student.email || '邮箱待完善' }}</p>
            </div>
            <div class="sheet-student-no">
              <span>学号</span>
              <strong>{{ profile.student.studentNo }}</strong>
            </div>
          </div>

          <section class="resume-section">
            <h3>个人简介</h3>
            <p class="summary-text">{{ profile.summary }}</p>
          </section>

          <section class="resume-section">
            <h3>教育背景</h3>
            <div class="education-line">
              <strong>{{ profile.student.college || '-' }}</strong>
              <span>{{ profile.student.enrollmentYear || '-' }} - {{ profile.student.graduationYear || '-' }}</span>
            </div>
            <p>{{ profile.student.major || '-' }} · {{ profile.student.className || '-' }}</p>
          </section>

          <section class="resume-section">
            <h3>专业技能</h3>
            <div class="skill-tags">
              <el-tag v-for="skill in profile.skills" :key="skill" effect="plain">{{ skill }}</el-tag>
            </div>
          </section>

          <section class="resume-section">
            <h3>核心课程</h3>
            <div class="course-list">
              <div v-for="course in profile.courses.slice(0, 8)" :key="`${course.courseName}-${course.semester}`" class="course-row">
                <span>{{ course.courseName }}</span>
                <span>{{ course.score }} 分</span>
                <span>{{ course.credit ?? '-' }} 学分</span>
              </div>
              <el-empty v-if="!profile.courses.length" :image-size="52" description="暂无课程成绩" />
            </div>
          </section>

          <section class="resume-section">
            <h3>实习与实践</h3>
            <div class="experience-list">
              <div v-for="experience in profile.experiences" :key="`${experience.title}-${experience.period}`" class="experience-item">
                <div class="experience-head">
                  <strong>{{ experience.title }}</strong>
                  <span>{{ experience.period }}</span>
                </div>
                <p>{{ experience.description }}</p>
              </div>
            </div>
          </section>

          <section class="resume-section">
            <h3>荣誉奖励</h3>
            <div class="experience-list">
              <div v-for="reward in profile.rewards" :key="`${reward.name}-${reward.issueDate}`" class="experience-item">
                <div class="experience-head">
                  <strong>{{ reward.name }}</strong>
                  <span>{{ reward.issueDate }}</span>
                </div>
                <p>{{ reward.level }} · {{ reward.issuingUnit }}</p>
              </div>
              <el-empty v-if="!profile.rewards.length" :image-size="52" description="暂无奖励记录" />
            </div>
          </section>

          <section class="resume-section">
            <h3>归档材料</h3>
            <div class="material-grid">
              <div v-for="material in profile.materials" :key="material.materialType" class="material-item">
                <el-icon :color="material.archived ? '#67c23a' : '#e6a23c'">
                  <component :is="material.archived ? CircleCheckFilled : Clock" />
                </el-icon>
                <span>{{ material.name }}</span>
                <small>{{ material.status }}</small>
              </div>
            </div>
          </section>

          <div class="generated-time">生成时间：{{ profile.generatedAt }}</div>
        </div>
        <el-empty v-else description="暂时无法读取简历数据" />
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { CircleCheckFilled, Clock, Download, Refresh, Upload, UserFilled, Warning } from '@element-plus/icons-vue'
import {
  downloadResume,
  getResumeAvatar,
  getResumeProfile,
  uploadResumeAvatar
} from '@/api/resume'

const loading = ref(false)
const downloading = ref(false)
const avatarUploading = ref(false)
const profile = ref(null)
const avatarUrl = ref('')

async function loadProfile() {
  loading.value = true
  try {
    const res = await getResumeProfile()
    if (res.code === 200) {
      profile.value = res.data
    } else {
      ElMessage.error(res.message || '简历数据读取失败')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '简历数据读取失败')
  } finally {
    loading.value = false
  }
}

async function loadAvatar() {
  try {
    const blob = await getResumeAvatar()
    if (!blob.type.startsWith('image/')) {
      if (avatarUrl.value) URL.revokeObjectURL(avatarUrl.value)
      avatarUrl.value = ''
      return
    }
    if (avatarUrl.value) URL.revokeObjectURL(avatarUrl.value)
    avatarUrl.value = URL.createObjectURL(blob)
  } catch {
    if (avatarUrl.value) URL.revokeObjectURL(avatarUrl.value)
    avatarUrl.value = ''
  }
}

async function handleAvatarUpload(options) {
  avatarUploading.value = true
  try {
    const res = await uploadResumeAvatar(options.file)
    if (res.code !== 200) throw new Error(res.message || '头像上传失败')
    await loadAvatar()
    await loadProfile()
    ElMessage.success('头像已更新')
    options.onSuccess?.(res)
  } catch (error) {
    const message = error.response?.data?.message || error.message || '头像上传失败'
    ElMessage.error(message)
    options.onError?.(error)
  } finally {
    avatarUploading.value = false
  }
}

async function handleDownload() {
  downloading.value = true
  try {
    const blob = await downloadResume()
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `个人简历-${profile.value?.student?.name || '学生'}.docx`
    link.click()
    URL.revokeObjectURL(url)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '简历下载失败')
  } finally {
    downloading.value = false
  }
}

onMounted(async () => {
  await loadProfile()
  await loadAvatar()
})

onBeforeUnmount(() => {
  if (avatarUrl.value) URL.revokeObjectURL(avatarUrl.value)
})
</script>

<style scoped>
.resume-page {
  min-height: 100%;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.resume-layout {
  display: grid;
  grid-template-columns: 280px minmax(0, 1fr);
  gap: 18px;
  align-items: start;
}

.profile-card {
  position: sticky;
  top: 16px;
}

.avatar-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
}

.avatar {
  border: 3px solid #e7eef7;
  background: #edf3fa;
}

.avatar-tip {
  color: #8a97aa;
  font-size: 12px;
}

.profile-name {
  margin-top: 16px;
  text-align: center;
  color: #17324d;
  font-size: 20px;
  font-weight: 800;
}

.profile-meta {
  margin-top: 5px;
  text-align: center;
  color: #718096;
  font-size: 13px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.stat-item {
  min-height: 64px;
  padding: 10px 8px;
  border-radius: 6px;
  background: #f5f8fc;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.stat-value {
  color: #1f5f8b;
  font-size: 20px;
  font-weight: 800;
}

.stat-label {
  margin-top: 2px;
  color: #7d8a9e;
  font-size: 12px;
}

.progress-title {
  margin: 18px 0 8px;
  display: flex;
  justify-content: space-between;
  color: #52637a;
  font-size: 13px;
}

.warning-list {
  margin-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.warning-item {
  display: flex;
  gap: 6px;
  align-items: flex-start;
  color: #b7791f;
  font-size: 12px;
  line-height: 1.5;
}

.preview-card {
  min-width: 0;
}

.preview-card :deep(.el-card__body) {
  padding: 18px;
}

.resume-sheet {
  max-width: 900px;
  margin: 0 auto;
  padding: 42px 48px;
  border: 1px solid #dfe6ef;
  background: #fff;
  box-shadow: 0 12px 36px rgba(27, 48, 76, 0.08);
}

.sheet-header {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  padding-bottom: 22px;
  border-bottom: 3px solid #1f5f8b;
}

.sheet-header h1 {
  margin: 0;
  color: #17324d;
  font-size: 30px;
  line-height: 1.2;
}

.sheet-header p {
  margin: 8px 0 0;
  color: #52637a;
  font-size: 13px;
}

.sheet-student-no {
  min-width: 120px;
  padding: 12px 16px;
  border-radius: 6px;
  background: #eef5fb;
  text-align: right;
  align-self: flex-start;
}

.sheet-student-no span,
.sheet-student-no strong {
  display: block;
}

.sheet-student-no span {
  color: #7b8ba1;
  font-size: 12px;
}

.sheet-student-no strong {
  margin-top: 4px;
  color: #1f5f8b;
  font-size: 16px;
}

.resume-section {
  margin-top: 26px;
}

.resume-section h3 {
  margin: 0 0 10px;
  padding-left: 10px;
  border-left: 4px solid #d19e4b;
  color: #1f5f8b;
  font-size: 16px;
  line-height: 1.3;
}

.resume-section p {
  margin: 0;
  color: #35465c;
  font-size: 13px;
  line-height: 1.8;
}

.summary-text {
  padding: 14px 16px;
  border-radius: 6px;
  background: #f6f9fc;
}

.education-line,
.experience-head,
.course-row {
  display: flex;
  justify-content: space-between;
  gap: 16px;
}

.education-line {
  color: #26364a;
  font-size: 14px;
}

.education-line span,
.experience-head span {
  color: #7a879a;
  font-size: 12px;
}

.skill-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.course-list,
.experience-list,
.material-grid {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.course-row {
  padding: 9px 12px;
  border-radius: 4px;
  background: #f7f9fc;
  color: #40536a;
  font-size: 13px;
}

.course-row span:first-child {
  flex: 1;
  color: #26364a;
  font-weight: 600;
}

.experience-item {
  padding: 11px 13px;
  border: 1px solid #e6ebf2;
  border-radius: 5px;
}

.experience-item p {
  margin-top: 5px;
  color: #607086;
  font-size: 12px;
}

.material-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.material-item {
  display: grid;
  grid-template-columns: 18px minmax(0, 1fr) auto;
  gap: 7px;
  align-items: center;
  padding: 10px 12px;
  border-radius: 4px;
  background: #f7f9fc;
  color: #35465c;
  font-size: 13px;
}

.material-item small {
  color: #7d8a9e;
}

.generated-time {
  margin-top: 28px;
  padding-top: 12px;
  border-top: 1px solid #edf0f4;
  color: #9aa6b7;
  font-size: 12px;
  text-align: right;
}

@media (max-width: 980px) {
  .resume-layout {
    grid-template-columns: minmax(0, 1fr);
  }

  .profile-card {
    position: static;
  }
}

@media (max-width: 700px) {
  .header-actions {
    flex-wrap: wrap;
    justify-content: flex-end;
  }

  .resume-sheet {
    padding: 26px 20px;
  }

  .sheet-header {
    flex-direction: column;
  }

  .sheet-student-no {
    align-self: stretch;
    text-align: left;
  }

  .material-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
