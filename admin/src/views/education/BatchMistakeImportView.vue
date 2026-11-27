<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import PageTopbar from '@/components/common/PageTopbar.vue'
import { saveEduBusinessApi } from '@/api/modules/edu-business'
import { getClassListApi } from '@/api/modules/hosting-org'
import { showError, showSuccess } from '@/utils/modal'

const router = useRouter()

const submitting = ref(false)
const classLoading = ref(false)
const classOptions = ref([])

const subjectOptions = ['语文', '数学', '英语', '物理', '化学', '生物', '历史', '地理', '政治']
const knowledgeOptions = ['阅读理解', '计算应用', '单词语法', '实验探究', '古诗文', '几何证明']
const questionTypeOptions = ['选择题', '填空题', '解答题', '判断题']

const form = reactive({
  classId: '',
  className: '',
  subjectName: '',
  knowledgePoint: '',
  questionType: '解答题',
  batchText: '',
})

const manualRows = ref([
  { questionTitle: '', errorCount: '' },
])

const selectedClass = computed(() =>
  classOptions.value.find((item) => `${item.value}` === `${form.classId}`)?.raw || null,
)

async function loadClasses() {
  classLoading.value = true
  try {
    const list = await getClassListApi({})
    classOptions.value = (list || []).map((item) => ({
      label: item.className || item.name || `班级#${item.id}`,
      value: item.id || item.classId,
      raw: item,
    }))
  } catch (error) {
    classOptions.value = []
    showError(error?.msg || error?.message || '加载班级列表失败')
  } finally {
    classLoading.value = false
  }
}

function addManualRow() {
  manualRows.value.push({ questionTitle: '', errorCount: '' })
}

function removeManualRow(index) {
  if (manualRows.value.length === 1) {
    manualRows.value[0] = { questionTitle: '', errorCount: '' }
    return
  }
  manualRows.value.splice(index, 1)
}

function parseBatchLines() {
  const lines = String(form.batchText || '')
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter(Boolean)
  return lines.map((line) => {
    const parts = line.split('|').map((part) => part.trim())
    return {
      questionTitle: parts[0] || '',
      errorCount: parts[1] || '',
    }
  }).filter((item) => item.questionTitle)
}

function buildPayload(questionTitle) {
  const clazz = selectedClass.value || {}
  return {
    subjectName: form.subjectName,
    grade: clazz.gradeName || clazz.grade || '',
    knowledgePoint: form.knowledgePoint,
    questionType: form.questionType,
    questionTitle,
    classId: form.classId,
    className: clazz.className || clazz.name || form.className,
    source: '管理端批量录入',
  }
}

function collectQuestions() {
  const batchQuestions = parseBatchLines()
  const manualQuestions = manualRows.value
    .map((item) => ({
      questionTitle: String(item.questionTitle || '').trim(),
      errorCount: String(item.errorCount || '').trim(),
    }))
    .filter((item) => item.questionTitle)
  const merged = [...batchQuestions, ...manualQuestions]
  const unique = []
  const seen = new Set()
  merged.forEach((item) => {
    if (seen.has(item.questionTitle)) {
      return
    }
    seen.add(item.questionTitle)
    unique.push(item)
  })
  return unique
}

async function handleSubmit() {
  if (!form.classId) {
    showError('请选择班级')
    return
  }
  if (!form.subjectName) {
    showError('请选择学科')
    return
  }
  const questions = collectQuestions()
  if (!questions.length) {
    showError('请至少录入一道错题')
    return
  }
  submitting.value = true
  let successCount = 0
  try {
    for (const item of questions) {
      await saveEduBusinessApi('mistakes', buildPayload(item.questionTitle))
      successCount += 1
    }
    showSuccess(`已成功录入 ${successCount} 道错题`)
    router.push('/mistake-notebook')
  } catch (error) {
    if (successCount > 0) {
      showError(`部分成功：已录入 ${successCount} 道，后续失败：${error?.msg || error?.message || '提交失败'}`)
      return
    }
    showError(error?.msg || error?.message || '批量录入失败')
  } finally {
    submitting.value = false
  }
}

function handleCancel() {
  router.push('/mistake-notebook')
}

onMounted(() => {
  loadClasses()
})
</script>

<template>
  <div class="batch-page">
    <PageTopbar title="批量录入错题" subtitle="按原型支持批量粘贴或逐题添加，提交后写入错题本管理。" />

    <el-card shadow="never" class="page-card">
      <template #header>
        <strong>选择班级与学科</strong>
      </template>

      <el-form label-width="96px" class="form-grid">
        <el-form-item label="选择班级" required>
          <el-select v-model="form.classId" filterable clearable placeholder="请选择班级" :loading="classLoading" style="width: 360px">
            <el-option v-for="item in classOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="学科" required>
          <el-select v-model="form.subjectName" filterable clearable placeholder="请选择学科" style="width: 360px">
            <el-option v-for="item in subjectOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="知识点">
          <el-select v-model="form.knowledgePoint" filterable clearable allow-create default-first-option placeholder="请选择知识点" style="width: 360px">
            <el-option v-for="item in knowledgeOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="题型">
          <el-select v-model="form.questionType" placeholder="请选择题型" style="width: 360px">
            <el-option v-for="item in questionTypeOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="page-card">
      <template #header>
        <strong>批量录入错题</strong>
      </template>

      <div class="section-title">支持批量粘贴</div>
      <div class="section-desc">每行一题，格式：题目内容 | 错误人数（选填）</div>
      <el-input
        v-model="form.batchText"
        type="textarea"
        :rows="8"
        placeholder="示例：已知一次函数 y=kx+2... | 12"
      />

      <div class="section-title section-gap">或逐题添加</div>
      <div v-for="(row, index) in manualRows" :key="index" class="manual-row">
        <div class="manual-row__title">题目 {{ index + 1 }}</div>
        <el-input v-model="row.questionTitle" type="textarea" :rows="3" placeholder="请输入题目内容" />
        <div class="manual-row__meta">
          <el-input v-model="row.errorCount" placeholder="错误人数（选填）" style="width: 220px" />
          <el-button v-if="manualRows.length > 1" link type="danger" @click="removeManualRow(index)">删除</el-button>
        </div>
      </div>
      <el-button link type="primary" @click="addManualRow">+ 添加一题</el-button>
    </el-card>

    <div class="footer-actions">
      <el-button @click="handleCancel">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">提交批量错题</el-button>
    </div>
  </div>
</template>

<style scoped>
.batch-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-card {
  border-radius: 16px;
}

.form-grid {
  max-width: 760px;
}

.section-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.section-desc {
  margin: 8px 0 12px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.section-gap {
  margin-top: 24px;
}

.manual-row {
  padding: 16px;
  margin-bottom: 12px;
  border: 1px solid var(--el-border-color-light);
  border-radius: 12px;
  background: var(--el-fill-color-blank);
}

.manual-row__title {
  margin-bottom: 10px;
  font-weight: 600;
}

.manual-row__meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 12px;
}

.footer-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
