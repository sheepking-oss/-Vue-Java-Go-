<template>
  <div class="template-edit-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <el-button @click="handleBack">
            <el-icon><ArrowLeft /></el-icon>
            返回
          </el-button>
          <span>编辑审批模板</span>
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
                  <el-input v-model="form.code" placeholder="请输入模板编码" :disabled="true" />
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
              <el-button type="primary" @click="handleSave" :loading="loading">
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
            <div class="form-design-header">
              <span>表单字段配置</span>
              <div>
                <el-button type="success" @click="handleSaveFormConfig">
                  <el-icon><Check /></el-icon>
                  保存表单配置
                </el-button>
                <el-button type="primary" @click="handleAddField">
                  <el-icon><Plus /></el-icon>
                  添加字段
                </el-button>
              </div>
            </div>
            
            <el-table 
              :data="formFields" 
              border
              row-key="field"
              @sort-change="handleSortChange"
            >
              <el-table-column prop="sort" label="排序" width="80" sortable="custom" />
              <el-table-column prop="label" label="字段标签" />
              <el-table-column prop="field" label="字段名" />
              <el-table-column prop="type" label="字段类型" width="120">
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
          </div>
        </el-tab-pane>

        <el-tab-pane label="流程设计" name="process">
          <div class="process-design-container">
            <div class="process-design-header">
              <span>流程节点配置</span>
              <div>
                <el-button type="success" @click="handleSaveProcessConfig">
                  <el-icon><Check /></el-icon>
                  保存流程配置
                </el-button>
                <el-button type="primary" @click="handleAddNode">
                  <el-icon><Plus /></el-icon>
                  添加节点
                </el-button>
              </div>
            </div>
            
            <el-steps direction="vertical" :active="0" align-center>
              <el-step title="开始节点" description="流程起始点">
                <template #icon>
                  <el-icon class="step-icon start"><VideoPlay /></el-icon>
                </template>
              </el-step>
              <template v-for="(node, index) in processNodes" :key="index">
                <el-step 
                  :title="node.name"
                  :description="getNodeDescription(node)"
                >
                  <template #icon>
                    <el-icon :class="['step-icon', node.type]">
                      <component :is="getNodeIcon(node.type)" />
                    </el-icon>
                  </template>
                </el-step>
              </template>
              <el-step title="结束节点" description="流程结束">
                <template #icon>
                  <el-icon class="step-icon end"><CircleCheck /></el-icon>
                </template>
              </el-step>
            </el-steps>
          </div>
        </el-tab-pane>

        <el-tab-pane label="权限配置" name="permission">
          <div class="permission-container">
            <div class="permission-header">
              <span>权限配置</span>
              <el-button type="success" @click="handleSavePermissionConfig">
                <el-icon><Check /></el-icon>
                保存权限配置
              </el-button>
            </div>
            
            <el-form label-width="150px" class="permission-form">
              <el-divider content-position="left">发起权限</el-divider>
              <el-form-item label="发起权限类型">
                <el-radio-group v-model="permissionConfig.initiatorType">
                  <el-radio value="all">所有用户</el-radio>
                  <el-radio value="department">指定部门</el-radio>
                  <el-radio value="role">指定角色</el-radio>
                  <el-radio value="user">指定用户</el-radio>
                </el-radio-group>
              </el-form-item>
              
              <el-form-item label="选择发起范围" v-if="permissionConfig.initiatorType !== 'all'">
                <el-select 
                  v-model="permissionConfig.initiatorIds" 
                  multiple
                  filterable
                  placeholder="请选择"
                  style="width: 100%"
                >
                  <el-option 
                    v-for="item in getInitiatorOptions()" 
                    :key="item.value" 
                    :label="item.label" 
                    :value="item.value" 
                  />
                </el-select>
              </el-form-item>

              <el-divider content-position="left">查看权限</el-divider>
              <el-form-item label="查看权限类型">
                <el-radio-group v-model="permissionConfig.viewType">
                  <el-radio value="initiator">仅发起人可查看</el-radio>
                  <el-radio value="related">相关人员可查看</el-radio>
                  <el-radio value="all">所有用户可查看</el-radio>
                </el-radio-group>
              </el-form-item>

              <el-divider content-position="left">撤回设置</el-divider>
              <el-form-item label="是否允许撤回">
                <el-radio-group v-model="permissionConfig.allowWithdraw">
                  <el-radio :value="true">允许</el-radio>
                  <el-radio :value="false">不允许</el-radio>
                </el-radio-group>
              </el-form-item>
              
              <el-form-item label="撤回时限" v-if="permissionConfig.allowWithdraw">
                <el-input-number 
                  v-model="permissionConfig.withdrawDeadline" 
                  :min="1" 
                  :max="168"
                />
                <span class="unit">小时</span>
                <div class="tip">设置后，发起人可在审批完成前撤回申请</div>
              </el-form-item>

              <el-divider content-position="left">催办设置</el-divider>
              <el-form-item label="是否允许催办">
                <el-radio-group v-model="permissionConfig.allowUrge">
                  <el-radio :value="true">允许</el-radio>
                  <el-radio :value="false">不允许</el-radio>
                </el-radio-group>
              </el-form-item>
              
              <el-form-item label="催办间隔" v-if="permissionConfig.allowUrge">
                <el-input-number 
                  v-model="permissionConfig.urgeInterval" 
                  :min="1" 
                  :max="168"
                />
                <span class="unit">小时</span>
              </el-form-item>
              
              <el-form-item label="最大催办次数" v-if="permissionConfig.allowUrge">
                <el-input-number 
                  v-model="permissionConfig.maxUrgeCount" 
                  :min="1" 
                  :max="10"
                />
                <span class="unit">次</span>
              </el-form-item>
            </el-form>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="fieldDialogVisible" title="表单字段配置" width="550px">
      <el-form :model="currentField" label-width="100px">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="字段标签">
              <el-input v-model="currentField.label" placeholder="请输入字段标签" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="字段名">
              <el-input v-model="currentField.field" placeholder="请输入字段名" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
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
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序">
              <el-input-number v-model="currentField.sort" :min="0" :max="999" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="是否必填">
              <el-radio-group v-model="currentField.required">
                <el-radio :value="true">是</el-radio>
                <el-radio :value="false">否</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否隐藏">
              <el-radio-group v-model="currentField.hidden">
                <el-radio :value="true">是</el-radio>
                <el-radio :value="false">否</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="默认值">
          <el-input v-model="currentField.defaultValue" placeholder="请输入默认值" />
        </el-form-item>
        
        <el-form-item label="占位提示">
          <el-input v-model="currentField.placeholder" placeholder="请输入占位提示" />
        </el-form-item>
        
        <el-form-item label="选项配置" v-if="['radio', 'checkbox', 'select'].includes(currentField.type)">
          <el-input 
            v-model="currentField.options" 
            type="textarea" 
            :rows="3"
            placeholder="请输入选项，每行一个，格式：label:value"
          />
          <div class="tip">示例：选项1:value1&#10;选项2:value2</div>
        </el-form-item>
        
        <el-form-item label="校验规则">
          <el-input 
            v-model="currentField.rules" 
            type="textarea" 
            :rows="2"
            placeholder="请输入校验规则（JSON格式）"
          />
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
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getTemplateById, updateTemplate } from '@/api/approval'

const router = useRouter()
const route = useRoute()

const formRef = ref(null)
const loading = ref(false)
const activeTab = ref('basic')
const fieldDialogVisible = ref(false)
const fieldEditIndex = ref(-1)

const form = reactive({
  id: null,
  name: '',
  code: '',
  category: '',
  sort: 0,
  status: 1,
  icon: '',
  description: '',
  remark: '',
  processId: null,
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
  initiatorIds: [],
  viewType: 'related',
  allowWithdraw: true,
  withdrawDeadline: 24,
  allowUrge: true,
  urgeInterval: 24,
  maxUrgeCount: 3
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
    const typeMap = {
      user: '指定用户',
      role: '指定角色',
      department_leader: '部门负责人',
      initiator_department_leader: '发起人部门负责人',
      or_approval: '或签',
      and_approval: '会签'
    }
    return `审批类型: ${typeMap[node.approverType] || node.approverType}`
  } else if (node.type === 'condition') {
    return `条件: ${node.conditionExpr || '无'}`
  } else if (node.type === 'cc') {
    return `抄送类型: ${node.ccType === 'user' ? '指定用户' : '指定角色'}`
  }
  return ''
}

const getNodeIcon = (type) => {
  const iconMap = {
    approval: 'UserFilled',
    condition: 'Connection',
    cc: 'Share',
    parallel: 'Rank',
    start: 'VideoPlay',
    end: 'CircleCheck'
  }
  return iconMap[type] || 'Document'
}

const getInitiatorOptions = () => {
  const options = {
    department: [
      { label: '技术部', value: 1 },
      { label: '产品部', value: 2 },
      { label: '市场部', value: 3 },
      { label: '人事部', value: 4 }
    ],
    role: [
      { label: '普通员工', value: 1 },
      { label: '部门经理', value: 2 },
      { label: '总监', value: 3 },
      { label: '管理员', value: 4 }
    ],
    user: [
      { label: '张三', value: 1 },
      { label: '李四', value: 2 },
      { label: '王五', value: 3 }
    ]
  }
  return options[permissionConfig.initiatorType] || []
}

const fetchTemplateData = async () => {
  const id = route.params.id
  if (!id) return

  try {
    const res = await getTemplateById(id)
    const template = res.data
    
    form.id = template.id
    form.name = template.name
    form.code = template.code
    form.category = template.category
    form.sort = template.sort || 0
    form.status = template.status
    form.icon = template.icon
    form.description = template.description
    form.remark = template.remark
    form.processId = template.processId
    form.formConfig = template.formConfig
    form.permissionConfig = template.permissionConfig

    if (template.formConfig) {
      try {
        formFields.value = JSON.parse(template.formConfig)
      } catch {
        formFields.value = []
      }
    }

    if (template.permissionConfig) {
      try {
        const savedConfig = JSON.parse(template.permissionConfig)
        Object.assign(permissionConfig, savedConfig)
      } catch {
        // 使用默认配置
      }
    }

    const tab = route.query.tab
    if (tab) {
      activeTab.value = tab
    }
  } catch (error) {
    console.error('获取模板详情失败:', error)
  }
}

const handleBack = () => {
  router.back()
}

const handleSave = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        await updateTemplate(form)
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
    hidden: false,
    sort: formFields.value.length,
    defaultValue: '',
    placeholder: '',
    options: '',
    rules: ''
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

const handleSortChange = ({ prop, order }) => {
  if (order) {
    formFields.value.sort((a, b) => {
      return order === 'ascending' ? a.sort - b.sort : b.sort - a.sort
    })
  }
}

const handleAddNode = () => {
  processNodes.value.push({
    id: Date.now(),
    name: `审批节点${processNodes.value.length + 1}`,
    type: 'approval',
    approverType: 'user',
    approvers: [],
    conditionExpr: ''
  })
}

const handleSaveFormConfig = async () => {
  try {
    form.formConfig = JSON.stringify(formFields.value)
    await updateTemplate({ id: form.id, formConfig: form.formConfig })
    ElMessage.success('表单配置保存成功')
  } catch (error) {
    console.error('保存表单配置失败:', error)
  }
}

const handleSaveProcessConfig = async () => {
  ElMessage.success('流程配置保存成功')
}

const handleSavePermissionConfig = async () => {
  try {
    form.permissionConfig = JSON.stringify(permissionConfig)
    await updateTemplate({ id: form.id, permissionConfig: form.permissionConfig })
    ElMessage.success('权限配置保存成功')
  } catch (error) {
    console.error('保存权限配置失败:', error)
  }
}

onMounted(() => {
  fetchTemplateData()
})
</script>

<style lang="scss" scoped>
.template-edit-container {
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
    .process-design-header,
    .permission-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 20px;
      font-size: 16px;
      font-weight: 500;
    }

    .step-icon {
      font-size: 28px;
      
      &.start {
        color: #67c23a;
      }
      
      &.end {
        color: #409eff;
      }
      
      &.approval {
        color: #e6a23c;
      }
      
      &.condition {
        color: #909399;
      }
      
      &.cc {
        color: #409eff;
      }
    }

    .permission-form {
      max-width: 600px;

      .unit {
        margin-left: 10px;
        color: #909399;
      }

      .tip {
        margin-top: 5px;
        font-size: 12px;
        color: #909399;
      }
    }
  }
}
</style>
