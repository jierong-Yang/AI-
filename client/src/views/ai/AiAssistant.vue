<script setup>
import { ref, nextTick, watch, onMounted, computed } from 'vue'
import { streamAiAssistant } from '@/api/index'
import MarkdownIt from 'markdown-it'
import { User, Service, Loading, CircleCheck } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const md = new MarkdownIt()
const input = ref('')
const loading = ref(false)
const defaultMessages = [
  {
    role: 'assistant',
    content: '你好！我是你的智能教学助手。我可以帮你分析成绩、生成报告、发送通知、批量操作等。\n\n试试下面的快捷操作，或者直接输入你的问题。',
    type: 'text'
  }
]
const messages = ref([...defaultMessages])
const chatContainer = ref(null)
const storageKey = computed(() => {
  const info = userStore.userInfo || {}
  const userId = info.id || info.username || info.name || info.role || 'guest'
  return `ai_assistant_messages_${userId}`
})

const scrollToBottom = async () => {
  await nextTick()
  if (chatContainer.value) {
    chatContainer.value.scrollTop = chatContainer.value.scrollHeight
  }
}

const loadMessages = () => {
  try {
    const raw = localStorage.getItem(storageKey.value)
    if (!raw) return
    const parsed = JSON.parse(raw)
    if (Array.isArray(parsed) && parsed.length > 0) {
      messages.value = parsed
    }
  } catch (e) {
    messages.value = [...defaultMessages]
  }
}

const clearMessages = () => {
  messages.value = [...defaultMessages]
  input.value = ''
  localStorage.removeItem(storageKey.value)
  scrollToBottom()
}

const handleSend = async () => {
  const text = input.value.trim()
  if (!text) return
  if (loading.value) return

  messages.value.push({
    role: 'user',
    content: text,
    type: 'text'
  })
  input.value = ''
  loading.value = true
  scrollToBottom()

  const assistantMsg = ref({
      role: 'assistant',
      content: '', 
      type: 'text',
      thinking: '', 
      tools: [], 
      isStreaming: true
  })
  messages.value.push(assistantMsg.value)

  try {
    await streamAiAssistant({ question: text }, userStore.token, (event) => {
        if (event.type === 'thinking') {
            assistantMsg.value.thinking = event.content
        } else if (event.type === 'tool_start') {
            assistantMsg.value.tools = event.tool_calls.map(t => ({...t, status: 'executing'}))
        } else if (event.type === 'tool_end') {
            const results = event.results
            assistantMsg.value.tools = assistantMsg.value.tools.map(t => {
                const res = results.find(r => r.name === t.name)
                return { ...t, status: 'done', result: res ? res.result : null }
            })
        } else if (event.type === 'answer') {
            assistantMsg.value.content += event.content
            scrollToBottom()
        } else if (event.type === 'error') {
            assistantMsg.value.content += '\n[错误: ' + event.content + ']'
        }
    })
  } catch (error) {
    console.error(error)
    assistantMsg.value.content += '\n[发生错误: ' + (error.message || '网络异常') + ']'
  } finally {
    loading.value = false
    assistantMsg.value.isStreaming = false
    if (assistantMsg.value.thinking) {
      assistantMsg.value.thinking = '已完成'
    }
    scrollToBottom()
  }
}

const handleKeydown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
        e.preventDefault()
        handleSend()
    }
}

const quickActions = computed(() => {
  const role = userStore.userInfo?.role
  if (role === 'ADMIN' || role === 'TEACHER') {
    return [
      { label: '成绩分析', text: '帮我分析成绩情况' },
      { label: '生成报告', text: '生成班级学情报告' },
      { label: '预警扫描', text: '扫描不及格学生' },
      { label: '批量操作', text: '我需要批量操作' }
    ]
  }
  return [
    { label: '我的成绩', text: '查看我的成绩' },
    { label: '成绩分析', text: '分析我的成绩情况' },
    { label: '学习建议', text: '给我一些学习建议' }
  ]
})

const quickSend = (text) => {
  input.value = text
  handleSend()
}

watch(messages, (val) => {
  try {
    localStorage.setItem(storageKey.value, JSON.stringify(val))
  } catch (e) {
  }
}, { deep: true })

watch(storageKey, () => {
  messages.value = [...defaultMessages]
  loadMessages()
  scrollToBottom()
})

onMounted(() => {
  loadMessages()
  scrollToBottom()
})
</script>

<template>
  <div class="ai-container">
    <div class="action-bar">
      <el-button size="small" :disabled="loading" @click="clearMessages">重置</el-button>
    </div>
    <div class="quick-actions" v-if="messages.length <= 1 && !loading">
      <el-button
        v-for="action in quickActions"
        :key="action.label"
        size="small"
        type="primary"
        plain
        @click="quickSend(action.text)"
      >{{ action.label }}</el-button>
    </div>
    <div class="chat-history" ref="chatContainer">
      <div v-for="(msg, index) in messages" :key="index" :class="['message-row', msg.role === 'user' ? 'user-row' : 'assistant-row']">
        
        <div class="avatar" v-if="msg.role === 'assistant'">
            <el-icon size="24" color="#409EFF"><Service /></el-icon>
        </div>

        <div class="message-content-wrapper">
             <div class="message-content" :class="msg.role">
                <div v-if="msg.thinking" class="thinking-process">
                    <el-icon v-if="msg.isStreaming" class="is-loading"><Loading /></el-icon>
                    <el-icon v-else class="done-icon"><CircleCheck /></el-icon>
                    {{ msg.thinking }}
                </div>
                <div v-if="msg.role === 'assistant'">
                    <div v-html="md.render(msg.content)" class="markdown-body"></div>
                    <span v-if="msg.isStreaming" class="cursor"></span>
                </div>
                <div v-else>{{ msg.content }}</div>
             </div>
             
             <div v-if="msg.tools && msg.tools.length > 0" class="tool-calls">
                <el-collapse>
                    <el-collapse-item title="思考过程 (工具调用)">
                        <div v-for="(tool, tIndex) in msg.tools" :key="tIndex" class="tool-item">
                            <div class="tool-header">
                                <span class="tool-name">{{ tool.name }}</span>
                                <el-tag size="small" :type="tool.status === 'done' ? 'success' : 'warning'">{{ tool.status }}</el-tag>
                            </div>
                            <pre class="tool-args">{{ JSON.stringify(tool.args, null, 2) }}</pre>
                            <div v-if="tool.result" class="tool-result">
                                <strong>结果:</strong>
                                <pre>{{ JSON.stringify(tool.result, null, 2) }}</pre>
                            </div>
                        </div>
                    </el-collapse-item>
                </el-collapse>
             </div>
        </div>

        <div class="avatar" v-if="msg.role === 'user'">
             <el-icon size="24" color="#67C23A"><User /></el-icon>
        </div>
      </div>
    </div>

    <div class="input-area">
      <el-input
        v-model="input"
        type="textarea"
        :rows="3"
        placeholder="输入你的问题... (Shift+Enter 换行, Enter 发送)"
        resize="none"
        @keydown="handleKeydown"
      />
      <div class="send-btn-wrapper">
         <el-button type="primary" :loading="loading" @click="handleSend">发送</el-button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.ai-container {
  display: flex;
  flex-direction: column;
  height: 85vh; /* Approximate height to fit in main area without double scrollbar */
  padding: 0;
  box-sizing: border-box;
}

.action-bar {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 10px;
}

.quick-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 12px;
  padding: 0 4px;
}

.chat-history {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05);
  margin-bottom: 20px;
}

.message-row {
  display: flex;
  margin-bottom: 20px;
  align-items: flex-start;
}

.user-row {
  justify-content: flex-end;
}

.assistant-row {
  justify-content: flex-start;
}

.avatar {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f0f2f5;
  border-radius: 50%;
  margin: 0 10px;
  flex-shrink: 0;
}

.message-content-wrapper {
    max-width: 70%;
    display: flex;
    flex-direction: column;
}

.message-content {
  padding: 12px 16px;
  border-radius: 8px;
  font-size: 14px;
  line-height: 1.6;
  word-wrap: break-word;
}

.message-content.user {
  background-color: #95d475;
  color: #303133;
  border-top-right-radius: 0;
}

.message-content.assistant {
  background-color: #ecf5ff;
  color: #303133;
  border-top-left-radius: 0;
}

.thinking-process {
    font-size: 12px;
    color: #909399;
    margin-bottom: 8px;
    display: flex;
    align-items: center;
    gap: 5px;
    font-style: italic;
    border-bottom: 1px dashed #dcdfe6;
    padding-bottom: 5px;
}

.done-icon {
    color: #67C23A;
}

.cursor {
    display: inline-block;
    width: 2px;
    height: 14px;
    background-color: #409EFF;
    animation: blink 1s infinite;
    vertical-align: middle;
    margin-left: 2px;
}

@keyframes blink {
    0%, 100% { opacity: 1; }
    50% { opacity: 0; }
}

.input-area {
  background: white;
  padding: 15px;
  border-radius: 8px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05);
  display: flex;
  flex-direction: column;
}

.send-btn-wrapper {
    margin-top: 10px;
    display: flex;
    justify-content: flex-end;
}

.tool-calls {
    margin-top: 8px;
    font-size: 12px;
}

.tool-item {
    margin-bottom: 10px;
    border-bottom: 1px solid #ebeef5;
    padding-bottom: 10px;
}

.tool-item:last-child {
    border-bottom: none;
    padding-bottom: 0;
}

.tool-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 5px;
}

.tool-name {
    font-weight: bold;
    color: #409EFF;
}

.tool-args {
    background: #f5f7fa;
    padding: 5px;
    border-radius: 4px;
    font-family: monospace;
    font-size: 11px;
    margin: 5px 0;
}

.tool-result {
    margin-top: 5px;
}

.tool-result pre {
    background: #f0f9eb;
    padding: 5px;
    border-radius: 4px;
    font-family: monospace;
    font-size: 11px;
    margin: 5px 0;
    max-height: 200px;
    overflow-y: auto;
}

/* Markdown Styles */
:deep(.markdown-body p) {
    margin-bottom: 0.5em;
}
:deep(.markdown-body p:last-child) {
    margin-bottom: 0;
}
:deep(.markdown-body ul, .markdown-body ol) {
    padding-left: 20px;
}
</style>
