<template>
  <div class="assistant-root">
    <transition name="assistant-panel">
      <aside v-if="open" class="assistant-panel" aria-label="档案智能助手">
        <header class="assistant-header">
          <div class="assistant-heading">
            <span class="assistant-mark">
              <el-icon><ChatDotRound /></el-icon>
            </span>
            <div>
              <strong>档案智能助手</strong>
              <small>{{ userStore.roleLabel || '当前用户' }} · 知识库问答</small>
            </div>
          </div>
          <div class="assistant-actions">
            <el-tooltip content="清空当前会话" placement="bottom">
              <el-button text circle aria-label="清空当前会话" @click="clearMessages">
                <el-icon><Delete /></el-icon>
              </el-button>
            </el-tooltip>
            <el-tooltip content="关闭助手" placement="bottom">
              <el-button text circle aria-label="关闭助手" @click="open = false">
                <el-icon><Close /></el-icon>
              </el-button>
            </el-tooltip>
          </div>
        </header>

        <div ref="messageViewport" class="assistant-messages" aria-live="polite">
          <article
            v-for="(message, index) in messages"
            :key="`${message.role}-${index}`"
            class="message-row"
            :class="message.role"
          >
            <div v-if="message.role === 'assistant'" class="message-avatar assistant-avatar">
              <el-icon><Service /></el-icon>
            </div>
            <div class="message-content">
              <div class="message-bubble">
                <div
                  v-if="message.streaming && !message.content"
                  class="typing-inline"
                  aria-label="助手正在思考"
                >
                  <span />
                  <span />
                  <span />
                </div>
                <p v-else class="message-answer">
                  {{ message.content }}<span v-if="message.streaming" class="stream-cursor" />
                </p>

                <div v-if="message.steps?.length" class="answer-section">
                  <div class="answer-label">操作步骤</div>
                  <ol class="answer-steps">
                    <li v-for="step in message.steps" :key="step">{{ step }}</li>
                  </ol>
                </div>

                <div v-if="message.sources?.length" class="answer-section">
                  <div class="answer-label">参考来源</div>
                  <div class="source-list">
                    <span v-for="source in message.sources" :key="source.id" class="source-chip">
                      {{ source.title }} · {{ source.section }}
                    </span>
                  </div>
                </div>

                <div v-if="message.suggestedRoute" class="answer-section">
                  <el-button type="primary" plain size="small" @click="goToRoute(message.suggestedRoute)">
                    <el-icon><Position /></el-icon>
                    前往相关页面
                  </el-button>
                </div>

                <div v-if="message.relatedQuestions?.length" class="answer-section related-section">
                  <div class="answer-label">你可能还想问</div>
                  <button
                    v-for="item in message.relatedQuestions"
                    :key="item"
                    type="button"
                    class="related-question"
                    @click="askSuggested(item)"
                  >
                    {{ item }}
                  </button>
                </div>
              </div>
              <small class="message-time">{{ message.time }}</small>
            </div>
            <div v-if="message.role === 'user'" class="message-avatar user-avatar">
              {{ userStore.userInfo?.realName?.charAt(0) || '我' }}
            </div>
          </article>

        </div>

        <div v-if="messages.length <= 1 && !loading" class="suggestion-area">
          <span class="suggestion-label">可以这样问</span>
          <button
            v-for="question in suggestions"
            :key="question"
            type="button"
            class="suggestion-button"
            @click="askSuggested(question)"
          >
            {{ question }}
          </button>
        </div>

        <footer class="assistant-composer">
          <el-input
            v-model="draft"
            type="textarea"
            :autosize="{ minRows: 1, maxRows: 4 }"
            maxlength="500"
            resize="none"
            placeholder="描述你遇到的问题..."
            @keydown.enter.exact.prevent="sendMessage"
          />
          <div class="composer-footer">
            <span>Enter 发送 · Shift + Enter 换行</span>
            <el-button
              type="primary"
              circle
              :loading="loading"
              :disabled="!draft.trim()"
              aria-label="发送问题"
              @click="sendMessage"
            >
              <el-icon v-if="!loading"><Promotion /></el-icon>
            </el-button>
          </div>
        </footer>
      </aside>
    </transition>

    <el-tooltip v-if="!open" content="档案智能客服" placement="left">
      <button type="button" class="assistant-launcher" aria-label="打开档案智能客服" @click="openAssistant">
        <el-icon><ChatDotRound /></el-icon>
        <span>智能客服</span>
      </button>
    </el-tooltip>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ChatDotRound,
  Close,
  Delete,
  Position,
  Promotion,
  Service
} from '@element-plus/icons-vue'
import { streamAssistant } from '@/api/assistant'
import { useUserStore } from '@/stores/userStore'
import { ROLES } from '@/utils/constants'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const open = ref(false)
const loading = ref(false)
const draft = ref('')
const messageViewport = ref(null)
const messages = ref([createGreeting()])
let activeController = null
let pendingStreamText = ''
let streamTimer = null
let streamTargetMessage = null
let streamDrainWaiters = []

const STREAM_TICK_MS = 24
const STREAM_CHARS_PER_TICK = 2

const suggestionsByRole = {
  [ROLES.STUDENT]: [
    '为什么我现在不能申请调档？',
    '四项必需材料分别是什么？',
    '怎么查看我的档案进度？'
  ],
  [ROLES.COUNSELOR]: [
    '上传材料为什么提示跨学院？',
    '成绩导入后为什么没有成绩单？',
    '已退回的材料怎么重新上传？'
  ],
  [ROLES.REVIEWER]: [
    '初审通过后下一步是什么？',
    '初审和终审有什么区别？',
    '材料退回时必须填写什么？'
  ],
  [ROLES.ARCHIVIST]: [
    '终审通过后什么时候自动归档？',
    '调档申请各状态怎么流转？',
    '为什么不能确认签收？'
  ],
  [ROLES.ADMIN]: [
    '学生导入后为什么查不到？',
    '用户学院填错会影响什么？',
    '怎么排查材料审核问题？'
  ]
}

const suggestions = computed(() => suggestionsByRole[userStore.role] || [])

function createGreeting() {
  return {
    role: 'assistant',
    content: greetingForRole(useUserStore().role),
    steps: [],
    sources: [],
    suggestedRoute: '',
    relatedQuestions: [],
    time: currentTime()
  }
}

function greetingForRole(role) {
  const greetings = {
    [ROLES.STUDENT]: '你好，我可以帮你查询材料要求、档案进度、调档条件和系统操作。',
    [ROLES.COUNSELOR]: '你好，我可以帮你处理学生导入、成绩导入、材料上传和本学院权限问题。',
    [ROLES.REVIEWER]: '你好，我可以说明学院初审规则、退回要求和两级审核流程。',
    [ROLES.ARCHIVIST]: '你好，我可以说明终审归档、调档审核、寄出和签收流程。',
    [ROLES.ADMIN]: '你好，我可以帮你排查学生导入、账号权限、系统配置和业务流程问题。'
  }
  return greetings[role] || '你好，请描述你遇到的系统问题，我会依据知识库给出操作指导。'
}

function openAssistant() {
  open.value = true
  scrollToBottom()
}

function clearMessages() {
  activeController?.abort()
  activeController = null
  stopStreamQueue()
  loading.value = false
  messages.value = [createGreeting()]
  draft.value = ''
}

function askSuggested(question) {
  draft.value = question
  sendMessage()
}

async function sendMessage() {
  const question = draft.value.trim()
  if (!question || loading.value) return

  const history = messages.value
    .slice(-6)
    .map(message => ({ role: message.role, content: message.content }))

  messages.value.push({
    role: 'user',
    content: question,
    time: currentTime()
  })
  messages.value.push({
    role: 'assistant',
    content: '',
    steps: [],
    sources: [],
    suggestedRoute: '',
    relatedQuestions: [],
    time: currentTime(),
    streaming: true
  })
  const assistantMessage = messages.value[messages.value.length - 1]
  draft.value = ''
  loading.value = true
  scrollToBottom()

  activeController = new AbortController()
  try {
    await streamAssistant(
      {
        question,
        currentRoute: route.path,
        history
      },
      {
        onDelta: content => {
          enqueueStreamText(assistantMessage, content)
        },
        onDone: data => {
          assistantMessage.steps = data?.steps || []
          assistantMessage.sources = data?.sources || []
          assistantMessage.suggestedRoute = data?.suggestedRoute || ''
          assistantMessage.relatedQuestions = data?.relatedQuestions || []
          const displayedText = assistantMessage.content + pendingStreamText
          if (data?.fallback && data?.answer && displayedText !== data.answer) {
            stopStreamQueue()
            assistantMessage.content = ''
            enqueueStreamText(assistantMessage, data.answer)
          } else if (!displayedText && data?.answer) {
            enqueueStreamText(assistantMessage, data.answer)
          }
          scrollToBottom()
        }
      },
      activeController.signal
    )
    await waitForStreamDrain()
  } catch (error) {
    stopStreamQueue()
    if (error.name !== 'AbortError') {
      const message = error.message || '智能助手暂时不可用，请稍后重试。'
      assistantMessage.content = assistantMessage.content
        ? `${assistantMessage.content}\n\n${message}`
        : message
    }
  } finally {
    assistantMessage.streaming = false
    loading.value = false
    activeController = null
    scrollToBottom()
  }
}

function enqueueStreamText(message, content) {
  if (!content) return
  if (!pendingStreamText) streamTargetMessage = message
  pendingStreamText += content
  if (streamTimer === null) pumpStreamText()
}

function pumpStreamText() {
  streamTimer = null
  if (!streamTargetMessage || !pendingStreamText) {
    finishStreamQueue()
    return
  }

  const next = pendingStreamText.slice(0, STREAM_CHARS_PER_TICK)
  pendingStreamText = pendingStreamText.slice(STREAM_CHARS_PER_TICK)
  streamTargetMessage.content += next
  scrollToBottom()

  if (pendingStreamText) {
    streamTimer = setTimeout(pumpStreamText, STREAM_TICK_MS)
  } else {
    finishStreamQueue()
  }
}

function finishStreamQueue() {
  pendingStreamText = ''
  streamTargetMessage = null
  streamDrainWaiters.splice(0).forEach(resolve => resolve())
}

function waitForStreamDrain() {
  if (!pendingStreamText && streamTimer === null) return Promise.resolve()
  return new Promise(resolve => streamDrainWaiters.push(resolve))
}

function stopStreamQueue() {
  if (streamTimer !== null) {
    clearTimeout(streamTimer)
    streamTimer = null
  }
  finishStreamQueue()
}

function goToRoute(path) {
  if (!path || !path.startsWith('/') || path.startsWith('//')) return
  router.push(path)
  open.value = false
}

function currentTime() {
  return new Intl.DateTimeFormat('zh-CN', {
    hour: '2-digit',
    minute: '2-digit'
  }).format(new Date())
}

function scrollToBottom() {
  nextTick(() => {
    const viewport = messageViewport.value
    if (viewport) viewport.scrollTop = viewport.scrollHeight
  })
}

onBeforeUnmount(() => {
  activeController?.abort()
  stopStreamQueue()
})
</script>

<style scoped>
.assistant-root {
  position: relative;
  z-index: 30;
}

.assistant-launcher {
  position: fixed;
  right: 26px;
  bottom: 26px;
  height: 52px;
  padding: 0 18px 0 15px;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  border: 1px solid rgba(255, 255, 255, 0.42);
  border-radius: 26px;
  background: #0f609b;
  color: #fff;
  font: inherit;
  font-size: 14px;
  font-weight: 700;
  box-shadow: 0 12px 30px rgba(13, 65, 104, 0.3);
  cursor: pointer;
  transition: transform 0.18s ease, box-shadow 0.18s ease, background 0.18s ease;
}

.assistant-launcher:hover {
  transform: translateY(-2px);
  background: #0d527f;
  box-shadow: 0 15px 34px rgba(13, 65, 104, 0.36);
}

.assistant-launcher .el-icon {
  font-size: 20px;
}

.assistant-panel {
  position: fixed;
  right: 24px;
  bottom: 24px;
  width: min(430px, calc(100vw - 32px));
  height: min(690px, calc(100vh - 48px));
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border: 1px solid rgba(13, 65, 104, 0.2);
  border-radius: 10px;
  background: #fbfaf6;
  box-shadow: 0 24px 70px rgba(13, 37, 58, 0.28);
}

.assistant-header {
  min-height: 68px;
  padding: 13px 14px 13px 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  border-bottom: 1px solid rgba(13, 65, 104, 0.12);
  background: #fffdf8;
}

.assistant-heading {
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 11px;
}

.assistant-heading div {
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.assistant-heading strong {
  color: #173a5a;
  font-size: 15px;
  line-height: 20px;
}

.assistant-heading small {
  margin-top: 2px;
  overflow: hidden;
  color: #738093;
  font-size: 11px;
  line-height: 16px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.assistant-mark {
  flex: 0 0 38px;
  width: 38px;
  height: 38px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 9px;
  background: #0f609b;
  color: #fff;
  font-size: 20px;
  box-shadow: 0 7px 16px rgba(15, 96, 155, 0.24);
}

.assistant-actions {
  flex: 0 0 auto;
  display: flex;
  align-items: center;
}

.assistant-messages {
  flex: 1;
  min-height: 0;
  padding: 18px 14px 12px;
  overflow-y: auto;
  background:
    linear-gradient(180deg, rgba(232, 242, 248, 0.48), transparent 130px),
    #f8f7f2;
}

.message-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-bottom: 15px;
}

.message-row.user {
  justify-content: flex-end;
}

.message-avatar {
  flex: 0 0 30px;
  width: 30px;
  height: 30px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 800;
}

.assistant-avatar {
  background: #e4f0f7;
  color: #0f609b;
}

.user-avatar {
  background: #d19e4b;
  color: #fff;
}

.message-content {
  max-width: calc(100% - 46px);
  display: flex;
  flex-direction: column;
}

.message-row.user .message-content {
  align-items: flex-end;
}

.message-bubble {
  padding: 11px 13px;
  border: 1px solid rgba(13, 65, 104, 0.1);
  border-radius: 4px 10px 10px;
  background: #fffdf8;
  color: #26364f;
  font-size: 13px;
  line-height: 1.68;
  box-shadow: 0 5px 15px rgba(32, 48, 66, 0.05);
}

.message-row.user .message-bubble {
  border-color: #0f609b;
  border-radius: 10px 4px 10px 10px;
  background: #0f609b;
  color: #fff;
  box-shadow: 0 7px 16px rgba(15, 96, 155, 0.18);
}

.message-answer {
  margin: 0;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

.answer-section {
  margin-top: 11px;
  padding-top: 10px;
  border-top: 1px solid rgba(13, 65, 104, 0.1);
}

.answer-label {
  margin-bottom: 6px;
  color: #607087;
  font-size: 11px;
  font-weight: 700;
}

.answer-steps {
  margin: 0;
  padding-left: 19px;
}

.answer-steps li + li {
  margin-top: 4px;
}

.source-list {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
}

.source-chip {
  padding: 3px 7px;
  border: 1px solid #c9dce8;
  border-radius: 4px;
  background: #f3f9fc;
  color: #42647b;
  font-size: 11px;
  line-height: 17px;
}

.related-section {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 5px;
}

.related-question {
  padding: 0;
  border: 0;
  background: transparent;
  color: #0f609b;
  font: inherit;
  font-size: 12px;
  line-height: 1.5;
  text-align: left;
  cursor: pointer;
}

.related-question:hover {
  text-decoration: underline;
}

.message-time {
  margin-top: 4px;
  color: #9299a3;
  font-size: 10px;
}

.typing-inline {
  min-width: 54px;
  min-height: 20px;
  display: flex;
  gap: 5px;
  align-items: center;
  justify-content: center;
}

.typing-inline span {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #7da2b9;
  animation: typing 1.1s infinite ease-in-out;
}

.typing-inline span:nth-child(2) {
  animation-delay: 0.16s;
}

.typing-inline span:nth-child(3) {
  animation-delay: 0.32s;
}

.stream-cursor {
  width: 2px;
  height: 1em;
  display: inline-block;
  margin-left: 2px;
  background: #0f609b;
  vertical-align: -0.12em;
  animation: stream-cursor 0.8s steps(2, jump-none) infinite;
}

@keyframes typing {
  0%,
  60%,
  100% {
    opacity: 0.35;
    transform: translateY(0);
  }
  30% {
    opacity: 1;
    transform: translateY(-3px);
  }
}

@keyframes stream-cursor {
  0%,
  45% {
    opacity: 1;
  }
  46%,
  100% {
    opacity: 0.15;
  }
}

.suggestion-area {
  padding: 10px 14px 12px;
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  border-top: 1px solid rgba(13, 65, 104, 0.08);
  background: #f8f7f2;
}

.suggestion-label {
  width: 100%;
  color: #747f8e;
  font-size: 11px;
}

.suggestion-button {
  padding: 6px 9px;
  border: 1px solid #cfdbe3;
  border-radius: 5px;
  background: #fffdf8;
  color: #294c64;
  font: inherit;
  font-size: 11px;
  line-height: 16px;
  text-align: left;
  cursor: pointer;
}

.suggestion-button:hover {
  border-color: #0f609b;
  color: #0f609b;
}

.assistant-composer {
  padding: 11px 13px 10px;
  border-top: 1px solid rgba(13, 65, 104, 0.12);
  background: #fffdf8;
}

.assistant-composer :deep(.el-textarea__inner) {
  padding: 8px 10px;
  font-family: inherit;
  line-height: 1.55;
  box-shadow: 0 0 0 1px rgba(13, 65, 104, 0.15) inset;
}

.assistant-composer :deep(.el-textarea__inner:focus) {
  box-shadow: 0 0 0 1px #0f609b inset;
}

.composer-footer {
  min-height: 34px;
  padding-top: 7px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.composer-footer > span {
  color: #8a929e;
  font-size: 10px;
}

.assistant-panel-enter-active,
.assistant-panel-leave-active {
  transition: opacity 0.18s ease, transform 0.18s ease;
}

.assistant-panel-enter-from,
.assistant-panel-leave-to {
  opacity: 0;
  transform: translateY(10px) scale(0.98);
}

@media (max-width: 600px) {
  .assistant-launcher {
    right: 16px;
    bottom: 16px;
    width: 50px;
    height: 50px;
    padding: 0;
    justify-content: center;
    border-radius: 50%;
  }

  .assistant-launcher span {
    display: none;
  }

  .assistant-panel {
    inset: 0;
    width: 100vw;
    height: 100dvh;
    border: 0;
    border-radius: 0;
  }
}
</style>
