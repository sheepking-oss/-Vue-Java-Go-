<template>
  <div class="dynamic-form">
    <el-form 
      ref="formRef" 
      :model="formData" 
      :rules="formRules"
      :label-width="labelWidth"
      label-position="right"
    >
      <el-row :gutter="20">
        <template v-for="field in visibleFields" :key="field.field">
          <el-col :span="getFieldSpan(field)">
            <el-form-item 
              :label="field.label" 
              :prop="field.field"
              :required="field.required"
              v-if="!field.hidden"
            >
              <template v-if="isViewMode">
                <span class="form-value">
                  {{ getDisplayValue(field) }}
                </span>
              </template>
              <template v-else>
                <template v-if="field.type === 'input'">
                  <el-input
                    v-model="formData[field.field]"
                    :placeholder="field.placeholder || '请输入' + field.label"
                    :disabled="field.readonly"
                    :maxlength="getRuleValue(field, 'maxLength')"
                    :minlength="getRuleValue(field, 'minLength')"
                    clearable
                  />
                </template>

                <template v-else-if="field.type === 'textarea'">
                  <el-input
                    v-model="formData[field.field]"
                    type="textarea"
                    :rows="4"
                    :placeholder="field.placeholder || '请输入' + field.label"
                    :disabled="field.readonly"
                    :maxlength="getRuleValue(field, 'maxLength')"
                    show-word-limit
                  />
                </template>

                <template v-else-if="field.type === 'number'">
                  <el-input-number
                    v-model="formData[field.field]"
                    :placeholder="field.placeholder || '请输入' + field.label"
                    :disabled="field.readonly"
                    :min="getRuleValue(field, 'min')"
                    :max="getRuleValue(field, 'max')"
                    :precision="0"
                    controls-position="right"
                    style="width: 100%"
                  />
                </template>

                <template v-else-if="field.type === 'money'">
                  <el-input-number
                    v-model="formData[field.field]"
                    :placeholder="field.placeholder || '请输入' + field.label"
                    :disabled="field.readonly"
                    :min="getRuleValue(field, 'min', 0)"
                    :max="getRuleValue(field, 'max')"
                    :precision="2"
                    controls-position="right"
                    style="width: 100%"
                  >
                    <template #prefix>¥</template>
                  </el-input-number>
                </template>

                <template v-else-if="field.type === 'date'">
                  <el-date-picker
                    v-model="formData[field.field]"
                    type="date"
                    :placeholder="field.placeholder || '请选择' + field.label"
                    :disabled="field.readonly"
                    value-format="YYYY-MM-DD"
                    style="width: 100%"
                  />
                </template>

                <template v-else-if="field.type === 'daterange'">
                  <el-date-picker
                    v-model="formData[field.field]"
                    type="daterange"
                    :placeholder="['开始日期', '结束日期']"
                    :disabled="field.readonly"
                    value-format="YYYY-MM-DD"
                    start-placeholder="开始日期"
                    end-placeholder="结束日期"
                    style="width: 100%"
                  />
                </template>

                <template v-else-if="field.type === 'radio'">
                  <el-radio-group v-model="formData[field.field]" :disabled="field.readonly">
                    <el-radio 
                      v-for="option in parseOptions(field.options)" 
                      :key="option.value" 
                      :value="option.value"
                    >
                      {{ option.label }}
                    </el-radio>
                  </el-radio-group>
                </template>

                <template v-else-if="field.type === 'checkbox'">
                  <el-checkbox-group v-model="formData[field.field]" :disabled="field.readonly">
                    <el-checkbox 
                      v-for="option in parseOptions(field.options)" 
                      :key="option.value" 
                      :value="option.value"
                    >
                      {{ option.label }}
                    </el-checkbox>
                  </el-checkbox-group>
                </template>

                <template v-else-if="field.type === 'select'">
                  <el-select
                    v-model="formData[field.field]"
                    :placeholder="field.placeholder || '请选择' + field.label"
                    :disabled="field.readonly"
                    clearable
                    multiple
                    :multiple-limit="getRuleValue(field, 'maxSelect')"
                    style="width: 100%"
                  >
                    <el-option
                      v-for="option in parseOptions(field.options)"
                      :key="option.value"
                      :label="option.label"
                      :value="option.value"
                    />
                  </el-select>
                </template>

                <template v-else-if="field.type === 'user'">
                  <el-select
                    v-model="formData[field.field]"
                    :placeholder="field.placeholder || '请选择' + field.label"
                    :disabled="field.readonly"
                    filterable
                    multiple
                    clearable
                    style="width: 100%"
                  >
                    <el-option
                      v-for="user in userList"
                      :key="user.id"
                      :label="user.name"
                      :value="user.id"
                    />
                  </el-select>
                </template>

                <template v-else-if="field.type === 'department'">
                  <el-select
                    v-model="formData[field.field]"
                    :placeholder="field.placeholder || '请选择' + field.label"
                    :disabled="field.readonly"
                    filterable
                    multiple
                    clearable
                    style="width: 100%"
                  >
                    <el-option
                      v-for="dept in departmentList"
                      :key="dept.id"
                      :label="dept.name"
                      :value="dept.id"
                    />
                  </el-select>
                </template>

                <template v-else-if="field.type === 'file'">
                  <el-upload
                    :action="uploadUrl"
                    :headers="uploadHeaders"
                    v-model:file-list="getFileList(field.field)"
                    :multiple="true"
                    :limit="getRuleValue(field, 'maxFiles', 10)"
                    :disabled="field.readonly"
                    :on-success="handleUploadSuccess"
                    :on-remove="handleUploadRemove"
                  >
                    <el-button type="primary" :disabled="field.readonly">
                      <el-icon><Upload /></el-icon>
                      上传附件
                    </el-button>
                    <template #tip>
                      <div class="el-upload__tip">
                        支持 jpg、png、pdf、doc、xlsx 等格式，单个文件不超过 10MB
                      </div>
                    </template>
                  </el-upload>
                </template>

                <template v-else-if="field.type === 'image'">
                  <el-upload
                    :action="uploadUrl"
                    :headers="uploadHeaders"
                    v-model:file-list="getFileList(field.field)"
                    list-type="picture-card"
                    :multiple="true"
                    :limit="getRuleValue(field, 'maxFiles', 9)"
                    :disabled="field.readonly"
                    :on-success="handleUploadSuccess"
                    :on-remove="handleUploadRemove"
                    accept="image/*"
                  >
                    <el-icon><Plus /></el-icon>
                  </el-upload>
                </template>

                <template v-else>
                  <el-input
                    v-model="formData[field.field]"
                    :placeholder="field.placeholder || '请输入' + field.label"
                    :disabled="field.readonly"
                    clearable
                  />
                </template>
              </template>
            </el-form-item>
          </el-col>
        </template>
      </el-row>

      <el-form-item v-if="showActions && !isViewMode">
        <el-button type="primary" @click="handleSubmit">
          {{ submitText }}
        </el-button>
        <el-button @click="handleReset" v-if="showReset">
          重置
        </el-button>
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { useUserStore } from '@/store'

const props = defineProps({
  fields: {
    type: Array,
    default: () => []
  },
  modelValue: {
    type: Object,
    default: () => ({})
  },
  isViewMode: {
    type: Boolean,
    default: false
  },
  labelWidth: {
    type: String,
    default: '100px'
  },
  showActions: {
    type: Boolean,
    default: false
  },
  showReset: {
    type: Boolean,
    default: true
  },
  submitText: {
    type: String,
    default: '提交'
  },
  userList: {
    type: Array,
    default: () => []
  },
  departmentList: {
    type: Array,
    default: () => []
  }
})

const emit = defineEmits(['update:modelValue', 'submit', 'validate'])

const formRef = ref(null)
const userStore = useUserStore()

const formData = reactive({})
const fileLists = reactive({})
const uploadUrl = '/api/common/upload'
const uploadHeaders = computed(() => ({
  'Authorization': `Bearer ${localStorage.getItem('token') || ''}`
}))

const visibleFields = computed(() => {
  return props.fields.filter(field => !field.hidden)
})

const formRules = computed(() => {
  const rules = {}
  props.fields.forEach(field => {
    if (field.required && !field.hidden) {
      rules[field.field] = [{
        required: true,
        message: field.label + '不能为空',
        trigger: ['blur', 'change']
      }]

      if (field.rules) {
        try {
          const fieldRules = JSON.parse(field.rules)
          if (fieldRules.minLength) {
            rules[field.field].push({
              min: fieldRules.minLength,
              message: `长度不能少于${fieldRules.minLength}个字符`,
              trigger: 'blur'
            })
          }
          if (fieldRules.maxLength) {
            rules[field.field].push({
              max: fieldRules.maxLength,
              message: `长度不能超过${fieldRules.maxLength}个字符`,
              trigger: 'blur'
            })
          }
        } catch (e) {
          console.warn('解析规则失败:', e)
        }
      }
    }
  })
  return rules
})

watch(() => props.modelValue, (newVal) => {
  if (newVal) {
    Object.assign(formData, newVal)
  }
}, { immediate: true, deep: true })

watch(formData, (newVal) => {
  emit('update:modelValue', { ...newVal })
}, { deep: true })

const getFieldSpan = (field) => {
  if (field.config) {
    try {
      const config = JSON.parse(field.config)
      if (config.span) {
        return config.span
      }
    } catch (e) {
      // 忽略
    }
  }
  return 12
}

const getRuleValue = (field, key, defaultValue = undefined) => {
  if (field.rules) {
    try {
      const rules = JSON.parse(field.rules)
      return rules[key] !== undefined ? rules[key] : defaultValue
    } catch (e) {
      return defaultValue
    }
  }
  return defaultValue
}

const parseOptions = (optionsStr) => {
  if (!optionsStr) return []
  
  try {
    return JSON.parse(optionsStr)
  } catch (e) {
    // 尝试解析文本格式
    const lines = optionsStr.split('\n')
    return lines.map(line => {
      const parts = line.split(':')
      return {
        label: parts[0]?.trim() || line.trim(),
        value: parts[1]?.trim() || line.trim()
      }
    }).filter(item => item.label)
  }
}

const getDisplayValue = (field) => {
  const value = formData[field.field]
  if (value === undefined || value === null || value === '') {
    return '-'
  }

  if (field.type === 'radio' || field.type === 'select') {
    const options = parseOptions(field.options)
    const option = options.find(o => o.value === value)
    return option ? option.label : value
  }

  if (field.type === 'checkbox') {
    const options = parseOptions(field.options)
    const values = Array.isArray(value) ? value : [value]
    return values.map(v => {
      const option = options.find(o => o.value === v)
      return option ? option.label : v
    }).join(', ')
  }

  if (field.type === 'user') {
    const values = Array.isArray(value) ? value : [value]
    return values.map(v => {
      const user = props.userList.find(u => u.id === v)
      return user ? user.name : v
    }).join(', ')
  }

  if (field.type === 'department') {
    const values = Array.isArray(value) ? value : [value]
    return values.map(v => {
      const dept = props.departmentList.find(d => d.id === v)
      return dept ? dept.name : v
    }).join(', ')
  }

  if (field.type === 'daterange' && Array.isArray(value)) {
    return value.join(' 至 ')
  }

  if (field.type === 'file' || field.type === 'image') {
    const files = fileLists[field.field] || []
    return files.length > 0 ? `${files.length} 个文件` : '无'
  }

  return value
}

const getFileList = (field) => {
  if (!fileLists[field]) {
    fileLists[field] = []
  }
  return fileLists[field]
}

const handleUploadSuccess = (response, file, fileList) => {
  if (response.code === 200) {
    file.url = response.data.url
    file.name = response.data.name
  }
}

const handleUploadRemove = (file, fileList) => {
  // 文件移除处理
}

const validate = async () => {
  if (!formRef.value) return false
  
  try {
    await formRef.value.validate()
    emit('validate', true)
    return true
  } catch (e) {
    emit('validate', false)
    return false
  }
}

const handleSubmit = async () => {
  const valid = await validate()
  if (valid) {
    emit('submit', { ...formData })
  }
}

const handleReset = () => {
  if (formRef.value) {
    formRef.value.resetFields()
  }
}

defineExpose({
  validate,
  resetFields: handleReset
})
</script>

<style lang="scss" scoped>
.dynamic-form {
  .form-value {
    display: inline-block;
    min-height: 32px;
    line-height: 32px;
    color: #606266;
  }
}
</style>
