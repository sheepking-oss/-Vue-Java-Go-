<template>
  <div class="template-create-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <el-button @click="handleBack">
            <el-icon><ArrowLeft /></el-icon>
            返回
          </el-button>
          <span>创建审批模板</span>
          <div></div>
        </div>
      </template>

      <el-tabs v-model="activeTab">
        <el-tab-pane label="基本信息" name="basic">
          <el-form 
            ref="formRef" 
            :model="form" 
            :rules="rules" 
            label-width="120px"
            class="template-form"
          >
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="模板名称" prop="name">
                  <el-input v-model="form.name" placeholder="请输入模板名称" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="模板编码" prop="code">
                  <el-input v-model="form.code" placeholder="请输入模板编码" />
                </el-form-item>
              </el-col>
            </el-row>

            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="模板分类" prop="category">
                  <el-select v-model="form.category" placeholder="请选择分类" style="width: 100%">
                    <el-option label="请假审批" value="leave" />
                    <el-option label="报销审批" value="reimbursement" />
                    <el-option label="采购审批" value="purchase" />
                    <el-option label="用印审批" value="seal" />
                    <el-option label="出差审批" value="business_trip" />
                    <el-option label="其他审批" value="other" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="排序" prop="sort">
                  <el-input-number 
                    v-model="form.sort" 
                    :min="0" 
                    :max="999"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
            </el-row>

            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="状态" prop="status">
                  <el-radio-group v-model="form.status">
                    <el-radio :value="1">启用</el-radio>
                    <el-radio :value="0">禁用</el-radio>
                  </el-radio-group>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="图标">
                  <el-input v-model="form.icon" placeholder="请输入图标名称" />
                </el-form-item>
              </el-col>
            </el-row>

            <el-form-item label="模板描述">
              <el-input 
                v-model="form.description" 
                type="textarea" 
                :rows="3"
                placeholder="请输入模板描述"
              />
            </el-form-item>

            <el-form-item label="备注">
              <el-input 
                v-model="form.remark" 
                type="textarea" 
                :rows="2"
                placeholder="请输入备注信息"
              />
            </el-form-item>

            <el-form-item>
              <el-button type="primary" @click="handleSubmit" :loading="loading">
                保存并下一步
              </el-button>
              <el-button @click="handleSave">
                保存
              </el-button>
              <el-button @click="handleCancel">
                取消
              </el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="表单设计" name="form">
          <div class="form-design-container">
            <el-alert 
              title="请先保存基本信息后再进行表单设计" 
              type="info" 
              :closable="false"
              v-if="!templateId"
            />
            <template v-else>
              <div class="form-design-header">
                <span>表单字段配置</span>
                <el-button type="primary" @click="handleAddField">
                  <el-icon><Plus /></el-icon>
                  添加字段
                </el-button>
              </div>
              
              <el-table :data="formFields" border>
                <el-table-column prop="label" label="字段标签" />
                <el-table-column prop="field" label="字段名" />
                <el-table-column prop="type" label="字段类型">
                  <template #default="{ row }">
                    {{ getFieldTypeLabel(row.type) }}
                  </template>
                </el-table-column>
                <el-table-column prop="required" label="是否必填" width="100">
                  <template #default="{ row }">
                    <el-tag :type="row.required ? 'danger' : 'info'">
                      {{ row.required ? '是' : '否' }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="sort" label="排序" width="80" />
                <el-table-column label="操作" width="200">
                  <template #default="{ row, $index }">
                    <el-button type="primary" link @click="handleEditField(row, $index)">
                      编辑
                    </el-button>
                    <el-button type="danger" link @click="handleDeleteField($index)">
                      删除
                    </el-button>
                  </template>
                </el-table-column>
              </el-table>
            </template>
          </div>
        </el-tab-pane>

        <el-tab-pane label="流程设计" name="process">
          <div class="process-design-container">
            <el-alert 
              title="请先保存基本信息后再进行流程设计" 
              type="info" 
              :closable="false"
              v-if="!templateId"
            />
            <template v-else>
              <div class="process-design-header">
                <span>流程节点配置</span>
                <el-button type="primary" @click="handleAddNode">
                  <el-icon><Plus /></el-icon>
                  添加节点
                </el-button>
              </div>
              
              <el-steps direction="vertical" :active="0">
                <el-step title="开始节点" description="流程起始点">
                  <template #icon>
                    <el-icon class="step-icon"><Start /></el-icon>
                  </template>
                </el-step>
                <el-step 
                  v-for="(node, index) in processNodes" 
                  :key="index"
                  :title="node.name"
                  :description="getNodeDescription(node)"
                >
                  <template #icon>
                    <el-icon class="step-icon">
                      <component :is="getNodeIcon(node.type)" />
                    </el-icon>
                  </template>
                </el-step>
                <el-step title="结束节点" description="流程结束">
                  <template #icon>
                    <el-icon class="step-icon"><Finish /></el-icon>
                  </template>
                </el-step>
              </el-steps>
            </template>
          </div>
        </el-tab-pane>

        <el-tab-pane label="权限配置" name="permission">
          <div class="permission-container">
            <el-alert 
              title="请先保存基本信息后再进行权限配置" 
              type="info" 
              :closable="false"
              v-if="!templateId"
            />
            <template v-else>
              <el-form label-width="120px">
                <el-form-item label="发起权限">
                  <el-select 
                    v-model="permissionConfig.initiatorType" 
                    placeholder="选择发起权限类型"
                    style="width: 300px"
                  >
                    <el-option label="所有用户" value="all" />
                    <el-option label="指定部门" value="department" />
                    <el-option label="指定角色" value="role" />
                    <el-option label="指定用户" value="user" />
                  </el-select>
                </el-form-item>

                <el-form-item label="查看权限">
                  <el-select 
                    v-model="permissionConfig.viewType" 
                    placeholder="选择查看权限类型"
                    style="width: 300px"
                  >
                    <el-option label="仅发起人可查看" value="initiator" />
                    <el-option label="相关人员可查看" value="related" />
                    <el-option label="所有用户可查看" value="all" />
                  </el-select>
                </el-form-item>

                <el-form-item label="撤回设置">
                  <el-radio-group v-model="permissionConfig.allowWithdraw">
                    <el-radio :value="true">允许撤回</el-radio>
                    <el-radio :value="false">不允许撤回</el-radio>
                  </el-radio-group>
                  <div class="withdraw-tip" v-if="permissionConfig.allowWithdraw">
                    <el-input 
                      v-model="permissionConfig.withdrawDeadline" 
                      type="number"
                      placeholder="撤回时限（小时）"
                      style="width: 200px"
                    />
                    <span class="tip-text">小时内可撤回</span>
                  </div>
                </el-form-item>
              </el-form>
            </template>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="fieldDialogVisible" title="表单字段配置" width="500px">
      <el-form :model="currentField" label-width="100px">
        <el-form-item label="字段标签">
          <el-input v-model="currentField.label" placeholder="请输入字段标签" />
        </el-form-item>
        <el-form-item label="字段名">
          <el-input v-model="currentField.field" placeholder="请输入字段名" />
        </el-form-item>
        <el-form-item label="字段类型">
          <el-select v-model="currentField.type" placeholder="请选择字段类型" style="width: 100%">
            <el-option label="单行文本" value="input" />
            <el-option label="多行文本" value="textarea" />
            <el-option label="数字" value="number" />
            <el-option label="金额" value="money" />
            <el-option label="日期" value="date" />
            <el-option label="日期范围" value="daterange" />
            <el-option label="单选" value="radio" />
            <el-option label="多选" value="checkbox" />
            <el-option label="下拉选择" value="select" />
            <el-option label="人员选择" value="user" />
            <el-option label="部门选择" value="department" />
            <el-option label="附件上传" value="file" />
            <el-option label="图片上传" value="image" />
          </el-select>
        </el-form-item>
        <el-form-item label="是否必填">
          <el-radio-group v-model="currentField.required">
            <el-radio :value="true">是</el-radio>
            <el-radio :value="false">否</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="currentField.sort" :min="0" :max="999" />
        </el-form-item>
        <el-form-item label="默认值">
          <el-input v-model="currentField.defaultValue" placeholder="请输入默认值" />
        </el-form-item>
        <el-form-item label="占位提示">
          <el-input v-model="currentField.placeholder" placeholder="请输入占位提示" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="fieldDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSaveField">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createTemplate } from '@/api/approval'

const router = useRouter()
const route = useRoute()

const formRef = ref(null)
const loading = ref(false)
const activeTab = ref('basic')
const templateId = ref(null)
const fieldDialogVisible = ref(false)
const fieldEditIndex = ref(-1)

const form = reactive({
  name: '',
  code: '',
  category: '',
  sort: 0,
  status: 1,
  icon: '',
  description: '',
  remark: '',
  formConfig: '',
  permissionConfig: ''
})

const rules = {
  name: [{ required: true, message: '请输入模板名称', trigger: 'blur' }],
  code: [{ required: true, message: '请输入模板编码', trigger: 'blur' }],
  category: [{ required: true, message: '请选择模板分类', trigger: 'change' }]
}

const formFields = ref([])
const processNodes = ref([])
const currentField = ref({})

const permissionConfig = reactive({
  initiatorType: 'all',
  viewType: 'related',
  allowWithdraw: true,
  withdrawDeadline: 24
})

const fieldTypeMap = {
  input: '单行文本',
  textarea: '多行文本',
  number: '数字',
  money: '金额',
  date: '日期',
  daterange: '日期范围',
  radio: '单选',
  checkbox: '多选',
  select: '下拉选择',
  user: '人员选择',
  department: '部门选择',
  file: '附件上传',
  image: '图片上传'
}

const getFieldTypeLabel = (type) => {
  return fieldTypeMap[type] || type
}

const getNodeDescription = (node) => {
  if (node.type === 'approval') {
    return `审批人: ${node.approverType === 'user' ? '指定用户' : node.approverType === 'role' ? '指定角色' : '部门负责人'}`
  } else if (node.type === 'condition') {
    return `条件分支: ${node.conditionExpr || '无'}`
  }
  return '抄送节点'
}

const getNodeIcon = (type) => {
  const iconMap = {
    approval: 'UserFilled',
    condition: 'Connection',
    cc: 'Share',
    start: 'Start',
    end: 'Finish'
  }
  return iconMap[type] || 'Document'
}

const handleBack = () => {
  router.back()
}

const handleSubmit = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        form.formConfig = JSON.stringify(formFields.value)
        form.permissionConfig = JSON.stringify(permissionConfig)
        
        const res = await createTemplate(form)
        templateId.value = res.data.id
        ElMessage.success('保存成功')
        activeTab.value = 'form'
      } catch (error) {
        console.error('保存失败:', error)
      } finally {
        loading.value = false
      }
    }
  })
}

const handleSave = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        form.formConfig = JSON.stringify(formFields.value)
        form.permissionConfig = JSON.stringify(permissionConfig)
        
        const res = await createTemplate(form)
        templateId.value = res.data.id
        ElMessage.success('保存成功')
      } catch (error) {
        console.error('保存失败:', error)
      } finally {
        loading.value = false
      }
    }
  })
}

const handleCancel = () => {
  router.back()
}

const handleAddField = () => {
  currentField.value = {
    label: '',
    field: '',
    type: 'input',
    required: false,
    sort: formFields.value.length,
    defaultValue: '',
    placeholder: ''
  }
  fieldEditIndex.value = -1
  fieldDialogVisible.value = true
}

const handleEditField = (row, index) => {
  currentField.value = { ...row }
  fieldEditIndex.value = index
  fieldDialogVisible.value = true
}

const handleDeleteField = (index) => {
  formFields.value.splice(index, 1)
}

const handleSaveField = () => {
  if (fieldEditIndex.value >= 0) {
    formFields.value[fieldEditIndex.value] = { ...currentField.value }
  } else {
    formFields.value.push({ ...currentField.value })
  }
  fieldDialogVisible.value = false
  ElMessage.success('保存成功')
}

const handleAddNode = () => {
  processNodes.value.push({
    name: `审批节点${processNodes.value.length + 1}`,
    type: 'approval',
    approverType: 'user',
    approvers: []
  })
}
</script>

<style lang="scss" scoped>
.template-create-container {
  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .template-form {
    max-width: 800px;
    padding: 20px 0;
  }

  .form-design-container,
  .process-design-container,
  .permission-container {
    padding: 20px 0;

    .form-design-header,
    .process-design-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 20px;
      font-size: 16px;
      font-weight: 500;
    }

    .step-icon {
      font-size: 24px;
    }

    .withdraw-tip {
      display: flex;
      align-items: center;
      margin-top: 10px;

      .tip-text {
        margin-left: 10px;
        color: #909399;
      }
    }
  }
}
</style>
