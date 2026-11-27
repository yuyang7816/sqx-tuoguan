<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import { QuillEditor } from '@vueup/vue-quill'
import '@vueup/vue-quill/dist/vue-quill.snow.css'
import AppDialog from '@/components/common/AppDialog.vue'
import BasePagination from '@/components/common/BasePagination.vue'
import {
  createHelpClassifyApi,
  createHelpWordApi,
  deleteHelpClassifyApi,
  deleteHelpWordApi,
  getHelpClassifyPage,
  getHelpWordPage,
  uploadHelpEditorImageApi,
  updateHelpClassifyApi,
  updateHelpWordApi,
} from '@/api/modules/help-center'
import { validateForm } from '@/utils/form'
import { confirmAction, showError, showSuccess } from '@/utils/modal'
import { isAuth } from '@/utils/tool'

const activeTab = ref('classify')
const tableLoading = ref(false)
const classifyDialogVisible = ref(false)
const articleDialogVisible = ref(false)
const classifyDialogLoading = ref(false)
const articleDialogLoading = ref(false)
const classifyFormRef = ref()
const articleFormRef = ref()
const articleEditorRef = ref()
const articleImageUploading = ref(false)
let articleQuillInstance = null

const classifyList = ref([])
const articleList = ref([])
const articleTotal = ref(0)
const articlePageNum = ref(1)
const articlePageSize = ref(10)
const selectedCategoryId = ref('')

const classifyFilters = reactive({
  name: '',
})

const articleFilters = reactive({
  title: '',
})

const classifyInitialForm = {
  id: 0,
  name: '',
  sort: 0,
}

const articleInitialForm = {
  id: 0,
  categoryId: '',
  title: '',
  content: '',
  sort: 0,
}

const classifyForm = reactive({ ...classifyInitialForm })
const articleForm = reactive({ ...articleInitialForm })

const editorToolbar = [
  [{ header: [1, 2, 3, false] }],
  ['bold', 'italic', 'underline', 'strike'],
  [{ color: [] }, { background: [] }],
  [{ list: 'ordered' }, { list: 'bullet' }],
  [{ align: [] }],
  ['blockquote', 'link', 'image'],
  ['clean'],
]

const classifyRules = {
  name: [{ required: true, message: '请输入分类名称', trigger: 'blur' }],
}

const articleRules = {
  categoryId: [{ required: true, message: '请选择文章分类', trigger: 'change' }],
  title: [{ required: true, message: '请输入文章标题', trigger: 'blur' }],
  content: [{ validator: validateArticleContent, trigger: 'blur' }],
}

function validateArticleContent(_rule, value, callback) {
  if (!stripHtml(value).length) {
    callback(new Error('请输入文章内容'))
    return
  }
  callback()
}

function stripHtml(value = '') {
  return String(value).replace(/<[^>]+>/g, ' ').replace(/\s+/g, ' ').trim()
}

function insertEditorImage(url) {
  const quill = articleQuillInstance || articleEditorRef.value?.getQuill?.()
  if (!quill) {
    articleForm.content = `${articleForm.content || ''}<p><img src="${url}" /></p>`
    return
  }
  const range = quill.getSelection(true)
  const index = range ? range.index : quill.getLength()
  quill.insertEmbed(index, 'image', url, 'user')
  quill.setSelection(index + 1, 0, 'silent')
  quill.focus()
  articleForm.content = quill.root.innerHTML
}

function handleEditorReady(quill) {
  articleQuillInstance = quill
  quill.getModule('toolbar')?.addHandler('image', handleEditorImageUpload)
}

function createImageInput() {
  const input = document.createElement('input')
  input.type = 'file'
  input.accept = 'image/*'
  return input
}

function extractUploadUrl(data) {
  if (typeof data === 'string') {
    return data
  }
  return data?.url || data?.src || data?.path || ''
}

function handleEditorImageUpload() {
  const input = createImageInput()
  input.click()
  input.onchange = async () => {
    const file = input.files?.[0]
    if (!file) {
      return
    }
    articleImageUploading.value = true
    try {
      const data = await uploadHelpEditorImageApi(file)
      const imageUrl = extractUploadUrl(data)
      if (!imageUrl) {
        throw new Error('未获取到图片地址')
      }
      insertEditorImage(imageUrl)
      handleArticleContentChange()
    } catch (error) {
      showError(error?.message || '图片上传失败')
    } finally {
      articleImageUploading.value = false
      input.value = ''
    }
  }
}

function resetClassifyForm() {
  Object.assign(classifyForm, classifyInitialForm)
}

function resetArticleForm() {
  Object.assign(articleForm, articleInitialForm)
}

function normalizeClassifyRow(item = {}) {
  return {
    ...item,
    id: item.id,
    name: item.name || '',
    sort: Number(item.sort || 0),
    createTime: item.createTime || '',
  }
}

function normalizeArticleRow(item = {}) {
  return {
    ...item,
    id: item.id,
    categoryId: item.categoryId ?? '',
    title: item.title || '',
    content: item.content || '',
    contentText: stripHtml(item.content || ''),
    sort: Number(item.sort || 0),
    createTime: item.createTime || '',
  }
}

function getClassifyNameById(id) {
  return classifyList.value.find((item) => String(item.id) === String(id))?.name || '-'
}

async function loadClassifyList() {
  tableLoading.value = true
  try {
    const data = await getHelpClassifyPage({
      page: 1,
      limit: 100,
      name: classifyFilters.name.trim(),
    })
    classifyList.value = (data.list || []).map(normalizeClassifyRow)
    if (!classifyList.value.length || !classifyList.value.some((item) => String(item.id) === String(selectedCategoryId.value))) {
      selectedCategoryId.value = ''
    }
  } finally {
    tableLoading.value = false
  }
}

async function loadArticleList() {
  tableLoading.value = true
  try {
    const params = {
      title: articleFilters.title.trim(),
      page: articlePageNum.value,
      limit: articlePageSize.value,
    }
    if (selectedCategoryId.value) {
      params.categoryId = selectedCategoryId.value
    }
    const data = await getHelpWordPage(params)
    articleList.value = (data.list || []).map(normalizeArticleRow)
    articleTotal.value = data.total || 0
  } finally {
    tableLoading.value = false
  }
}

async function handleTabChange() {
  if (activeTab.value === 'article') {
    if (!classifyList.value.length) {
      await loadClassifyList()
    }
    await loadArticleList()
  }
}

async function handleClassifySearch() {
  await loadClassifyList()
  if (activeTab.value === 'article') {
    articlePageNum.value = 1
    await loadArticleList()
  }
}

async function handleClassifyReset() {
  classifyFilters.name = ''
  await loadClassifyList()
  if (activeTab.value === 'article') {
    articlePageNum.value = 1
    await loadArticleList()
  }
}

function handleArticleSearch() {
  articlePageNum.value = 1
  loadArticleList()
}

function handleArticleReset() {
  articleFilters.title = ''
  selectedCategoryId.value = ''
  articlePageNum.value = 1
  loadArticleList()
}

async function handleClassifyChange() {
  articlePageNum.value = 1
  await loadArticleList()
}

async function openCreateClassify() {
  resetClassifyForm()
  classifyDialogVisible.value = true
  await nextTick()
  classifyFormRef.value?.clearValidate()
}

async function openEditClassify(row) {
  Object.assign(classifyForm, {
    id: row.id,
    name: row.name,
    sort: row.sort,
  })
  classifyDialogVisible.value = true
  await nextTick()
  classifyFormRef.value?.clearValidate()
}

async function submitClassify() {
  const valid = await validateForm(classifyFormRef)
  if (!valid) return
  classifyDialogLoading.value = true
  try {
    const payload = {
      id: classifyForm.id || undefined,
      name: classifyForm.name.trim(),
      sort: Number(classifyForm.sort || 0),
    }
    if (classifyForm.id) {
      await updateHelpClassifyApi(payload)
      showSuccess('分类已更新')
    } else {
      await createHelpClassifyApi(payload)
      showSuccess('分类已新增')
    }
    classifyDialogVisible.value = false
    await loadClassifyList()
    if (activeTab.value === 'article') {
      await loadArticleList()
    }
  } finally {
    classifyDialogLoading.value = false
  }
}

async function handleDeleteClassify(row) {
  await confirmAction(`确定删除分类“${row.name}”吗？`)
  await deleteHelpClassifyApi(row.id)
  showSuccess('删除成功')
  await loadClassifyList()
  if (activeTab.value === 'article') {
    articlePageNum.value = 1
    await loadArticleList()
  }
}

async function openCreateArticle() {
  if (!classifyList.value.length) {
    showError('请先添加文章分类')
    return
  }
  resetArticleForm()
  articleForm.categoryId = selectedCategoryId.value || classifyList.value[0].id
  articleDialogVisible.value = true
  await nextTick()
  articleFormRef.value?.clearValidate()
}

async function openEditArticle(row) {
  Object.assign(articleForm, {
    id: row.id,
    categoryId: row.categoryId,
    title: row.title,
    content: row.content,
    sort: row.sort,
  })
  articleDialogVisible.value = true
  await nextTick()
  articleFormRef.value?.clearValidate()
}

function handleArticleContentChange() {
  articleFormRef.value?.validateField('content').catch(() => false)
}

async function submitArticle() {
  const valid = await validateForm(articleFormRef)
  if (!valid) return
  articleDialogLoading.value = true
  try {
    const payload = {
      id: articleForm.id || undefined,
      categoryId: articleForm.categoryId,
      title: articleForm.title.trim(),
      content: articleForm.content,
      sort: Number(articleForm.sort || 0),
    }
    if (articleForm.id) {
      await updateHelpWordApi(payload)
      showSuccess('文章已更新')
    } else {
      await createHelpWordApi(payload)
      showSuccess('文章已新增')
    }
    articleDialogVisible.value = false
    await loadArticleList()
  } finally {
    articleDialogLoading.value = false
  }
}

async function handleDeleteArticle(row) {
  await confirmAction(`确定删除文章“${row.title}”吗？`)
  await deleteHelpWordApi(row.id)
  if (articleList.value.length === 1 && articlePageNum.value > 1) {
    articlePageNum.value -= 1
  }
  showSuccess('删除成功')
  await loadArticleList()
}

function handleClassifyDialogVisible(value) {
  classifyDialogVisible.value = value
  if (!value) {
    resetClassifyForm()
  }
}

function handleArticleDialogVisible(value) {
  articleDialogVisible.value = value
  if (!value) {
    resetArticleForm()
  }
}

onMounted(async () => {
  await loadClassifyList()
})
</script>

<template>
  <el-card shadow="never" class="page-card">
    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <el-tab-pane label="分类管理" name="classify">
        <el-form :inline="true" class="search-grid" @submit.prevent>
          <el-form-item label="分类名称">
            <el-input
              v-model="classifyFilters.name"
              clearable
              placeholder="请输入分类名称"
              @keyup.enter="handleClassifySearch"
            />
          </el-form-item>
          <el-form-item>
            <el-space>
              <el-button type="primary" @click="handleClassifySearch">查询</el-button>
              <el-button @click="handleClassifyReset">重置</el-button>
              <el-button v-if="isAuth('materialsList:add')" type="primary" @click="openCreateClassify">添加分类</el-button>
            </el-space>
          </el-form-item>
        </el-form>

        <el-table v-loading="tableLoading" :data="classifyList" border>
          <el-table-column prop="id" label="编号" width="80" align="center" />
          <el-table-column prop="name" label="分类名称" min-width="220" />
          <el-table-column prop="sort" label="排序" width="100" align="center" />
          <el-table-column prop="createTime" label="创建时间" min-width="180" align="center" />
          <el-table-column label="操作" width="160" fixed="right" align="center">
            <template #default="{ row }">
              <div class="table-ops">
                <el-button v-if="isAuth('materialsList:update')" size="small" type="primary" @click="openEditClassify(row)">编辑</el-button>
                <el-button v-if="isAuth('materialsList:delete')" size="small" type="danger" @click="handleDeleteClassify(row)">删除</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="文章管理" name="article">
        <el-form :inline="true" class="search-grid" @submit.prevent>
          <el-form-item label="文章分类">
            <el-select v-model="selectedCategoryId" clearable placeholder="请选择类型" class="article-filter-select" @change="handleClassifyChange">
              <el-option
                v-for="item in classifyList"
                :key="item.id"
                :label="item.name"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="文章名称">
            <el-input
              v-model="articleFilters.title"
              clearable
              placeholder="请输入文章名称"
              @keyup.enter="handleArticleSearch"
            />
          </el-form-item>
          <el-form-item>
            <el-space>
              <el-button type="primary" @click="handleArticleSearch">查询</el-button>
              <el-button @click="handleArticleReset">重置</el-button>
              <el-button v-if="isAuth('materialsList:add')" type="primary" @click="openCreateArticle">添加文章</el-button>
            </el-space>
          </el-form-item>
        </el-form>

        <el-table v-loading="tableLoading" :data="articleList" border>
          <el-table-column prop="id" label="编号" width="80" align="center" />
          <el-table-column prop="title" label="标题" min-width="220">
            <template #default="{ row }">
              <div class="line-clamp-3">{{ row.title }}</div>
            </template>
          </el-table-column>
          <el-table-column label="分类" min-width="140" align="center">
            <template #default="{ row }">{{ getClassifyNameById(row.categoryId) }}</template>
          </el-table-column>
          <el-table-column label="内容" min-width="260">
            <template #default="{ row }">
              <div class="line-clamp-3">{{ row.contentText }}</div>
            </template>
          </el-table-column>
          <el-table-column prop="sort" label="排序" width="100" align="center" />
          <el-table-column prop="createTime" label="创建时间" min-width="180" align="center" />
          <el-table-column label="操作" width="160" fixed="right" align="center">
            <template #default="{ row }">
              <div class="table-ops">
                <el-button v-if="isAuth('materialsList:update')" size="small" type="primary" @click="openEditArticle(row)">编辑</el-button>
                <el-button v-if="isAuth('materialsList:delete')" size="small" type="danger" @click="handleDeleteArticle(row)">删除</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>

        <BasePagination
          :current-page="articlePageNum"
          :page-size="articlePageSize"
          :page-sizes="[10, 20, 30, 50, 100]"
          :total="articleTotal"
          @update:currentPage="articlePageNum = $event; loadArticleList()"
          @update:pageSize="articlePageSize = $event; articlePageNum = 1; loadArticleList()"
        />
      </el-tab-pane>
    </el-tabs>

    <AppDialog
      :model-value="classifyDialogVisible"
      :title="classifyForm.id ? '修改分类' : '添加分类'"
      :loading="classifyDialogLoading"
      width="560px"
      @update:modelValue="handleClassifyDialogVisible"
      @confirm="submitClassify"
    >
      <el-form ref="classifyFormRef" :model="classifyForm" :rules="classifyRules" label-width="88px">
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="classifyForm.name" placeholder="请输入分类名称" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="classifyForm.sort" :min="0" />
        </el-form-item>
      </el-form>
    </AppDialog>

    <AppDialog
      :model-value="articleDialogVisible"
      :title="articleForm.id ? '修改文章' : '添加文章'"
      :loading="articleDialogLoading"
      width="860px"
      @update:modelValue="handleArticleDialogVisible"
      @confirm="submitArticle"
    >
      <el-form ref="articleFormRef" :model="articleForm" :rules="articleRules" label-width="88px">
        <el-form-item label="文章分类" prop="categoryId">
          <el-select v-model="articleForm.categoryId" placeholder="请选择类型" class="form-select-full">
            <el-option
              v-for="item in classifyList"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="articleForm.sort" :min="0" />
        </el-form-item>
        <el-form-item label="文章标题" prop="title">
          <el-input v-model="articleForm.title" placeholder="请输入文章标题" />
        </el-form-item>
        <el-form-item label="文章内容" prop="content">
          <div v-loading="articleImageUploading" class="editor-wrap">
            <QuillEditor
              ref="articleEditorRef"
              v-model:content="articleForm.content"
              content-type="html"
              theme="snow"
              :toolbar="editorToolbar"
              @ready="handleEditorReady"
              @update:content="handleArticleContentChange"
            />
          </div>
        </el-form-item>
      </el-form>
    </AppDialog>
  </el-card>
</template>

<style scoped>
.editor-wrap {
  width: 100%;
}

.article-filter-select {
  width: 220px;
}

:deep(.editor-wrap .ql-toolbar.ql-snow) {
  border-radius: 8px 8px 0 0;
}

:deep(.editor-wrap .ql-container.ql-snow) {
  min-height: 360px;
  border-radius: 0 0 8px 8px;
}

:deep(.editor-wrap .ql-editor) {
  min-height: 360px;
  font-size: 14px;
  line-height: 1.7;
}

.line-clamp-3 {
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
  line-height: 22px;
  max-height: 66px;
}
</style>
