<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import { QuillEditor } from '@vueup/vue-quill'
import '@vueup/vue-quill/dist/vue-quill.snow.css'
import AppDialog from '@/components/common/AppDialog.vue'
import {
  getSystemConfigListApi,
  updateSystemConfigApi,
  uploadSystemConfigImageApi,
} from '@/api/modules/system-config'
import { validateForm } from '@/utils/form'
import { showError, showSuccess } from '@/utils/modal'
import { isAuth } from '@/utils/tool'

const tabList = ref([])
const activeTab = ref('')
const loading = ref(false)
const dialogVisible = ref(false)
const dialogLoading = ref(false)
const imageUploading = ref(false)
const formRef = ref()
const editorRef = ref()
const tableData = ref([])
let quillInstance = null

const editorToolbar = [
  [{ header: [1, 2, 3, false] }],
  ['bold', 'italic', 'underline', 'strike'],
  [{ color: [] }, { background: [] }],
  [{ list: 'ordered' }, { list: 'bullet' }],
  [{ align: [] }],
  ['blockquote', 'link', 'image'],
  ['clean'],
]

const form = reactive({
  id: '',
  paramKey: '',
  paramValue: '',
  status: '1',
  remark: '',
  paramType: '',
  paramTypeDesc: '',
})

const rules = {
  paramValue: [{ validator: validateConfigValue, trigger: 'blur' }],
}

function validateConfigValue(_rule, value, callback) {
  if (isRichTextType(form.paramType)) {
    if (!stripHtml(value).length) {
      callback(new Error('请输入内容'))
      return
    }
    callback()
    return
  }
  if (!String(value ?? '').trim()) {
    callback(new Error('请输入内容'))
    return
  }
  callback()
}

function stripHtml(value = '') {
  return String(value).replace(/<[^>]+>/g, ' ').replace(/\s+/g, ' ').trim()
}

function isRichTextType(type = '') {
  return ['agreement', 'protocol', 'xieyi'].includes(String(type).toLowerCase())
}

function isImageType(row = {}) {
  if (String(row.paramType).toLowerCase() === 'image') return true
  if (/image|img|logo|avatar|icon|banner|pic/i.test(String(row.paramKey || ''))) return true
  if (/image|img|logo|avatar|icon|banner|pic|图片|头像|封面/i.test(String(row.remark || ''))) return true
  const value = String(row.paramValue || '')
  return /^https?:\/\//i.test(value) && /\.(png|jpe?g|gif|webp|bmp|svg)(\?.*)?$/i.test(value)
}

function getStatusLabel(status) {
  return String(status) === '1' ? '启用' : '停用'
}

function getStatusTagType(status) {
  return String(status) === '1' ? 'success' : 'info'
}

function resetForm() {
  Object.assign(form, {
    id: '',
    paramKey: '',
    paramValue: '',
    status: '1',
    remark: '',
    paramType: '',
    paramTypeDesc: '',
  })
}

async function loadData() {
  loading.value = true
  try {
    const data = await getSystemConfigListApi()
    tabList.value = data
    if (!tabList.value.length) {
      activeTab.value = ''
      tableData.value = []
      return
    }
    if (!tabList.value.some((item) => item.paramType === activeTab.value)) {
      activeTab.value = tabList.value[0].paramType
    }
    syncTableData()
  } finally {
    loading.value = false
  }
}

function syncTableData() {
  const currentGroup = tabList.value.find((item) => item.paramType === activeTab.value)
  tableData.value = currentGroup?.sysConfigEntityList || []
}

function handleTabChange() {
  syncTableData()
}

async function openEdit(row) {
  Object.assign(form, {
    id: row.id,
    paramKey: row.paramKey,
    paramValue: row.paramValue,
    status: String(row.status ?? '1'),
    remark: row.remark,
    paramType: row.paramType,
    paramTypeDesc: row.paramTypeDesc,
  })
  dialogVisible.value = true
  await nextTick()
  formRef.value?.clearValidate()
}

function buildSubmitPayload() {
  return {
    id: form.id,
    paramKey: form.paramKey,
    paramValue: form.paramValue,
    status: form.status,
    remark: form.remark,
    paramType: form.paramType,
    paramTypeDesc: form.paramTypeDesc,
  }
}

async function handleSubmit() {
  const valid = await validateForm(formRef)
  if (!valid) return
  dialogLoading.value = true
  try {
    await updateSystemConfigApi(buildSubmitPayload())
    dialogVisible.value = false
    showSuccess('配置已更新')
    await loadData()
  } finally {
    dialogLoading.value = false
  }
}

function handleDialogVisible(value) {
  dialogVisible.value = value
  if (!value) {
    resetForm()
  }
}

function handleEditorReady(quill) {
  quillInstance = quill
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

function insertEditorImage(url) {
  const quill = quillInstance || editorRef.value?.getQuill?.()
  if (!quill) {
    form.paramValue = `${form.paramValue || ''}<p><img src="${url}" /></p>`
    return
  }
  const range = quill.getSelection(true)
  const index = range ? range.index : quill.getLength()
  quill.insertEmbed(index, 'image', url, 'user')
  quill.setSelection(index + 1, 0, 'silent')
  quill.focus()
  form.paramValue = quill.root.innerHTML
}

function handleEditorContentChange() {
  formRef.value?.validateField('paramValue').catch(() => false)
}

function handleEditorImageUpload() {
  const input = createImageInput()
  input.click()
  input.onchange = async () => {
    const file = input.files?.[0]
    if (!file) {
      return
    }
    imageUploading.value = true
    try {
      const data = await uploadSystemConfigImageApi(file)
      const imageUrl = extractUploadUrl(data)
      if (!imageUrl) {
        throw new Error('未获取到图片地址')
      }
      insertEditorImage(imageUrl)
      handleEditorContentChange()
    } catch (error) {
      showError(error?.message || '图片上传失败')
    } finally {
      imageUploading.value = false
      input.value = ''
    }
  }
}

async function handleConfigImageUpload(file) {
  imageUploading.value = true
  try {
    const data = await uploadSystemConfigImageApi(file)
    const imageUrl = extractUploadUrl(data)
    if (!imageUrl) {
      throw new Error('未获取到图片地址')
    }
    form.paramValue = imageUrl
    formRef.value?.validateField('paramValue').catch(() => false)
    showSuccess('图片上传成功')
  } catch (error) {
    showError(error?.message || '图片上传失败')
  } finally {
    imageUploading.value = false
  }
}

onMounted(loadData)
</script>

<template>
  <el-card shadow="never" class="page-card">
    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <el-tab-pane v-for="item in tabList" :key="item.paramType" :label="item.paramTypeDesc || item.paramType" :name="item.paramType">
        <el-table v-loading="loading" :data="tableData" border>
          <el-table-column prop="id" label="ID" align="center" width="80" />
          <el-table-column prop="remark" label="类型" min-width="320" show-overflow-tooltip />
          <el-table-column prop="paramValue" label="内容" min-width="420">
            <template #default="{ row }">
              <el-image
                v-if="isImageType(row) && row.paramValue"
                :src="row.paramValue"
                fit="cover"
                class="config-image-preview-table"
                :preview-src-list="[row.paramValue]"
                preview-teleported
              />
              <div v-else class="config-value-clamp">{{ row.paramValue || '-' }}</div>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="120" fixed="right" align="center">
            <template #default="{ row }">
            <div class="table-ops">
              <el-button v-if="isAuth('allocationList:update')" size="small" type="primary" @click="openEdit(row)">编辑</el-button>
            </div>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <AppDialog
      :model-value="dialogVisible"
      title="修改"
      :loading="dialogLoading"
      width="860px"
      @update:modelValue="handleDialogVisible"
      @confirm="handleSubmit"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="类型">
          <el-input v-model="form.remark" readonly />
        </el-form-item>
        <el-form-item label="内容" prop="paramValue">
          <div v-if="isRichTextType(form.paramType)" v-loading="imageUploading" class="config-editor-wrap">
            <QuillEditor
              ref="editorRef"
              v-model:content="form.paramValue"
              content-type="html"
              theme="snow"
              :toolbar="editorToolbar"
              @ready="handleEditorReady"
              @update:content="handleEditorContentChange"
            />
          </div>
          <div v-else-if="isImageType(form)" class="config-image-box">
            <el-image v-if="form.paramValue" :src="form.paramValue" fit="cover" class="config-image-preview" :preview-src-list="[form.paramValue]" preview-teleported />
            <div v-else class="config-image-placeholder">暂无图片</div>
            <el-upload
              :show-file-list="false"
              :http-request="({ file }) => handleConfigImageUpload(file)"
              accept="image/*"
            >
              <el-button type="primary" :loading="imageUploading">上传图片</el-button>
            </el-upload>
          </div>
            <el-input
              v-else
              v-model="form.paramValue"
              type="textarea"
              :rows="6"
              placeholder="请输入内容"
            />
        </el-form-item>
      </el-form>
    </AppDialog>
  </el-card>
</template>

<style scoped>
.config-value-clamp {
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
  line-height: 22px;
  max-height: 66px;
  word-break: break-all;
}

.config-editor-wrap {
  width: 100%;
}

.config-image-box {
  display: flex;
  align-items: center;
  gap: 16px;
}

.config-image-preview-table {
  width: 52px;
  height: 52px;
  border-radius: 8px;
  border: 1px solid #ebeef5;
}

.config-image-preview,
.config-image-placeholder {
  width: 140px;
  height: 140px;
  border: 1px dashed #d0d7de;
  border-radius: 8px;
}

.config-image-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #909399;
  background: #fafafa;
}

:deep(.config-editor-wrap .ql-toolbar.ql-snow) {
  border-radius: 8px 8px 0 0;
}

:deep(.config-editor-wrap .ql-container.ql-snow) {
  min-height: 280px;
  border-radius: 0 0 8px 8px;
}

:deep(.config-editor-wrap .ql-editor) {
  min-height: 280px;
  font-size: 14px;
  line-height: 1.7;
}
</style>
