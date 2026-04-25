<template>
  <div class="todo-container">
    <el-row :gutter="20">
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-item" @click="filterByType('all')">
            <div class="stat-icon all">
              <el-icon><Document /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ statistics.total }}</div>
              <div class="stat-label">全部待办</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-item" @click="filterByType('urgent')">
            <div class="stat-icon urgent">
              <el-icon><Warning /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ statistics.urgent }}</div>
              <div class="stat-label">紧急待办</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-item" @click="filterByType('overdue')">
            <div class="stat-icon overdue">
              <el-icon><Clock /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ statistics.overdue }}</div>
              <div class="stat-label">已逾期</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-item" @click="filterByType('today')">
            <div class="stat-icon today">
              <el-icon><Calendar /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ statistics.today }}</div>
              <div class="stat-label">今日待办</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="list-card">
      <template #header>
        <div class="card-header">
          <el-tabs v-model="activeTab" @tab-change="handleTabChange">
            <el-tab-pane label="待办事项" name="todo" />
            <el-tab-pane label="我发起的" name="my" />
            <el-tab-pane label="抄送我的" name="cc" />
          </el-tabs>
          <div class="search-box">
            <el-input
              v-model="searchForm.keyword"
              placeholder="搜索标题、编号"
              style="width: 200px"
              clearable
              @keyup.enter="handleSearch"
            >
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
            <el-select v-model="searchForm.status" placeholder="状态" clearable style="width: 120px; margin-left: 10px">
              <el-option label="待审批" :value="1" />
              <el-option label="审批中" :value="2" />
              <el-option label="已通过" :value="3" />
              <el-option label="已驳回" :value="4" />
              <el-option label="已撤回" :value="5" />
            </el-select>
            <el-date-picker
              v-model="searchForm.dateRange"
              type="daterange"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              style="margin-left: 10px"
              value-format="YYYY-MM-DD"
            />
            <el-button type="primary" @click="handleSearch" style="margin-left: 10px">
              搜索
            </el-button>
          </div>
        </div>
      </template>

      <div class="task-list" v-loading="loading">
        <div 
          class="task-item" 
          v-for="task in taskList" 
          :key="task.id"
          @click="handleViewDetail(task)"
        >
          <div class="task-left">
            <el-avatar :size="48" :src="task.templateIcon || task.avatar">
              <el-icon><Document /></el-icon>
            </el-avatar>
          </div>
          <div class="task-middle">
            <div class="task-title">
              <span class="title-text">{{ task.title }}</span>
              <el-tag :type="getTaskTagType(task.status)" size="small" class="status-tag">
                {{ getTaskStatusText(task.status) }}
              </el-tag>
              <el-tag v-if="task.isUrgent" type="danger" size="small" class="urgent-tag">
                紧急
              </el-tag>
            </div>
            <div class="task-info">
              <span class="info-item">
                <el-icon><DocumentCopy /></el-icon>
                {{ task.applicationNo }}
              </span>
              <span class="info-item">
                <el-icon><User /></el-icon>
                {{ task.applicantName }}
              </span>
              <span class="info-item">
                <el-icon><OfficeBuilding /></el-icon>
                {{ task.applicantDeptName }}
              </span>
              <span class="info-item">
                <el-icon><Clock /></el-icon>
                提交时间：{{ formatDate(task.submitTime) }}
              </span>
            </div>
            <div class="task-action" v-if="activeTab === 'todo'">
              <el-button type="primary" size="small" @click.stop="handleApprove(task)">
                <el-icon><Check /></el-icon>
                审批
              </el-button>
              <el-button type="warning" size="small" @click.stop="handleTransfer(task)">
                <el-icon><Share /></el-icon>
                转交
              </el-button>
              <el-button type="info" size="small" @click.stop="handleAddSign(task)">
                <el-icon><UserPlus /></el-icon>
                加签
              </el-button>
            </div>
            <div class="task-action" v-else-if="activeTab === 'my'">
              <el-button 
                v-if="task.status === 1 || task.status === 2"
                type="warning" 
                size="small" 
                @click.stop="handleWithdraw(task)"
              >
                <el-icon><Back /></el-icon>
                撤回
              </el-button>
              <el-button 
                v-if="task.status === 1 || task.status === 2"
                type="info" 
                size="small" 
                @click.stop="handleUrge(task)"
              >
                <el-icon><Bell /></el-icon>
                催办
              </el-button>
            </div>
          </div>
          <div class="task-right">
            <div class="task-node" v-if="task.currentNodeName">
              <span class="node-label">当前节点</span>
              <span class="node-name">{{ task.currentNodeName }}</span>
            </div>
            <div class="task-time" v-if="task.expectTime">
              <span class="time-label">预计完成</span>
              <span class="time-value">{{ formatDate(task.expectTime) }}</span>
            </div>
          </div>
        </div>

        <el-empty v-if="taskList.length === 0 && !loading" description="暂无待办事项" />
      </div>

      <el-pagination
        v-model:current-page="pagination.page"
        v-model:page-size="pagination.pageSize"
        :page-sizes="[10, 20, 50, 100]"
        :total="pagination.total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
        class="pagination"
      />
    </el-card>

    <el-dialog v-model="approveDialogVisible" title="审批" width="500px">
      <el-form :model="approveForm" label-width="80px">
        <el-form-item label="审批结果">
          <el-radio-group v-model="approveForm.action">
            <el-radio value="approve">同意</el-radio>
            <el-radio value="reject">驳回</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审批意见">
          <el-input
            v-model="approveForm.comment"
            type="textarea"
            :rows="4"
            placeholder="请输入审批意见"
            :maxlength="500"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="抄送" v-if="approveForm.action === 'approve'">
          <el-select
            v-model="approveForm.ccUserIds"
            multiple
            filterable
            placeholder="选择抄送人（可选）"
            style="width: 100%"
          >
            <el-option
              v-for="user in userList"
              :key="user.id"
              :label="user.name"
              :value="user.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="approveDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitApprove" :loading="submitting">
          确定
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="transferDialogVisible" title="转交" width="500px">
      <el-form :model="transferForm" label-width="80px">
        <el-form-item label="转交人">
          <el-select
            v-model="transferForm.targetUserId"
            filterable
            placeholder="请选择转交人"
            style="width: 100%"
          >
            <el-option
              v-for="user in userList"
              :key="user.id"
              :label="user.name"
              :value="user.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="转交原因">
          <el-input
            v-model="transferForm.comment"
            type="textarea"
            :rows="3"
            placeholder="请输入转交原因"
            :maxlength="200"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="transferDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitTransfer" :loading="submitting">
          确定
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="addSignDialogVisible" title="加签" width="500px">
      <el-form :model="addSignForm" label-width="80px">
        <el-form-item label="加签类型">
          <el-radio-group v-model="addSignForm.type">
            <el-radio value="before">前加签</el-radio>
            <el-radio value="after">后加签</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="加签人">
          <el-select
            v-model="addSignForm.targetUserIds"
            multiple
            filterable
            placeholder="请选择加签人"
            style="width: 100%"
          >
            <el-option
              v-for="user in userList"
              :key="user.id"
              :label="user.name"
              :value="user.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="加签原因">
          <el-input
            v-model="addSignForm.comment"
            type="textarea"
            :rows="3"
            placeholder="请输入加签原因"
            :maxlength="200"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addSignDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitAddSign" :loading="submitting">
          确定
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'
import { getTodoList, approve, reject, transfer, addSign, urge, withdraw, getNodeStatus } from '@/api/approval'
import { useUserStore } from '@/store'

const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const submitting = ref(false)
const activeTab = ref('todo')
const currentTask = ref(null)

const approveDialogVisible = ref(false)
const transferDialogVisible = ref(false)
const addSignDialogVisible = ref(false)

const statistics = reactive({
  total: 0,
  urgent: 0,
  overdue: 0,
  today: 0
})

const searchForm = reactive({
  keyword: '',
  status: null,
  dateRange: []
})

const pagination = reactive({
  page: 1,
  pageSize: 10,
  total: 0
})

const taskList = ref([])
const userList = ref([])

const approveForm = reactive({
  action: 'approve',
  comment: '',
  ccUserIds: []
})

const transferForm = reactive({
  targetUserId: null,
  comment: ''
})

const addSignForm = reactive({
  type: 'after',
  targetUserIds: [],
  comment: ''
})

const statusMap = {
  1: { text: '待审批', type: 'warning' },
  2: { text: '审批中', type: 'primary' },
  3: { text: '已通过', type: 'success' },
  4: { text: '已驳回', type: 'danger' },
  5: { text: '已撤回', type: 'info' }
}

const getTaskStatusText = (status) => {
  return statusMap[status]?.text || '未知'
}

const getTaskTagType = (status) => {
  return statusMap[status]?.type || 'info'
}

const formatDate = (date) => {
  if (!date) return '-'
  return dayjs(date).format('YYYY-MM-DD HH:mm')
}

const fetchStatistics = async () => {
  statistics.total = 12
  statistics.urgent = 3
  statistics.overdue = 1
  statistics.today = 5
}

const fetchTaskList = async () => {
  loading.value = true
  try {
    const params = {
      page: pagination.page,
      size: pagination.pageSize,
      type: activeTab.value,
      ...searchForm
    }

    const res = await getTodoList(params)
    taskList.value = res.data?.records || []
    pagination.total = res.data?.total || 0
  } catch (error) {
    console.error('获取待办列表失败:', error)
    taskList.value = []
    pagination.total = 0
  } finally {
    loading.value = false
  }
}

const filterByType = (type) => {
  switch (type) {
    case 'urgent':
      taskList.value = taskList.value.filter(t => t.isUrgent)
      break
    case 'overdue':
      break
    case 'today':
      break
    default:
      fetchTaskList()
  }
}

const handleTabChange = () => {
  pagination.page = 1
  fetchTaskList()
}

const handleSearch = () => {
  pagination.page = 1
  fetchTaskList()
}

const handleSizeChange = (val) => {
  pagination.pageSize = val
  fetchTaskList()
}

const handleCurrentChange = (val) => {
  pagination.page = val
  fetchTaskList()
}

const handleViewDetail = (task) => {
  router.push(`/application/detail/${task.applicationId || task.id}`)
}

const checkNodeStatus = async (task) => {
  if (!task.applicationId || !task.nodeId) {
    return { available: true }
  }

  try {
    const res = await getNodeStatus({
      applicationId: task.applicationId,
      nodeId: task.nodeId
    })
    if (res.code === 200 && res.data) {
      return {
        available: !res.data.isLocked,
        isLocked: res.data.isLocked,
        lockStatusText: res.data.lockStatusText,
        activeTaskCount: res.data.activeTaskCount
      }
    }
  } catch (error) {
    console.warn('检查节点状态失败:', error)
  }
  return { available: true }
}

const handleApprove = async (task) => {
  const status = await checkNodeStatus(task)
  if (!status.available) {
    ElMessage.warning(`节点正在被其他操作占用：${status.lockStatusText || '加签/转交操作进行中'}，请稍后重试`)
    return
  }

  currentTask.value = task
  approveForm.action = 'approve'
  approveForm.comment = ''
  approveForm.ccUserIds = []
  approveDialogVisible.value = true
}

const handleTransfer = async (task) => {
  const status = await checkNodeStatus(task)
  if (!status.available) {
    ElMessage.warning(`节点正在被其他操作占用：${status.lockStatusText || '加签/审批操作进行中'}，请稍后重试`)
    return
  }

  currentTask.value = task
  transferForm.targetUserId = null
  transferForm.comment = ''
  transferDialogVisible.value = true
}

const handleAddSign = async (task) => {
  const status = await checkNodeStatus(task)
  if (!status.available) {
    ElMessage.warning(`节点正在被其他操作占用：${status.lockStatusText || '转交/审批操作进行中'}，请稍后重试`)
    return
  }

  currentTask.value = task
  addSignForm.type = 'after'
  addSignForm.targetUserIds = []
  addSignForm.comment = ''
  addSignDialogVisible.value = true
}

const handleWithdraw = async (task) => {
  try {
    await ElMessageBox.confirm('确定要撤回该申请吗？撤回后需重新提交。', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await withdraw({ applicationId: task.applicationId || task.id, comment: '' })
    ElMessage.success('撤回成功')
    fetchTaskList()
    fetchStatistics()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('撤回失败:', error)
      ElMessage.error(error.message || '撤回失败')
    }
  }
}

const handleUrge = async (task) => {
  try {
    await ElMessageBox.confirm('确定要催办该申请吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await urge({ applicationId: task.applicationId || task.id, comment: '' })
    ElMessage.success('催办成功')
  } catch (error) {
    if (error !== 'cancel') {
      console.error('催办失败:', error)
    }
  }
}

const submitApprove = async () => {
  if (!currentTask.value) return

  submitting.value = true
  try {
    const params = {
      taskId: currentTask.value.id,
      comment: approveForm.comment,
      ccUserIds: approveForm.ccUserIds
    }

    if (approveForm.action === 'approve') {
      await approve(params)
      ElMessage.success('审批成功')
    } else {
      await reject(params)
      ElMessage.success('驳回成功')
    }

    approveDialogVisible.value = false
    fetchTaskList()
    fetchStatistics()
  } catch (error) {
    console.error('审批失败:', error)
    const errorMsg = error?.response?.data?.message || error?.message || '审批失败'
    if (errorMsg.includes('锁定') || errorMsg.includes('系统繁忙') || errorMsg.includes('占用')) {
      ElMessage.warning(errorMsg + '，请刷新页面后重试')
    } else {
      ElMessage.error(errorMsg)
    }
  } finally {
    submitting.value = false
  }
}

const submitTransfer = async () => {
  if (!currentTask.value || !transferForm.targetUserId) {
    ElMessage.warning('请选择转交人')
    return
  }

  submitting.value = true
  try {
    const params = {
      taskId: currentTask.value.id,
      fromUserId: userStore.userInfo?.id,
      toUserId: transferForm.targetUserId,
      comment: transferForm.comment
    }

    await transfer(params)
    ElMessage.success('转交成功')
    transferDialogVisible.value = false
    fetchTaskList()
    fetchStatistics()
  } catch (error) {
    console.error('转交失败:', error)
    const errorMsg = error?.response?.data?.message || error?.message || '转交失败'
    if (errorMsg.includes('锁定') || errorMsg.includes('系统繁忙') || errorMsg.includes('占用')) {
      ElMessage.warning(errorMsg + '，请刷新页面后重试')
    } else {
      ElMessage.error(errorMsg)
    }
  } finally {
    submitting.value = false
  }
}

const submitAddSign = async () => {
  if (!currentTask.value || addSignForm.targetUserIds.length === 0) {
    ElMessage.warning('请选择加签人')
    return
  }

  submitting.value = true
  try {
    const params = {
      taskId: currentTask.value.id,
      type: addSignForm.type,
      signUserIds: addSignForm.targetUserIds,
      comment: addSignForm.comment
    }

    await addSign(params)
    ElMessage.success('加签成功')
    addSignDialogVisible.value = false
    fetchTaskList()
    fetchStatistics()
  } catch (error) {
    console.error('加签失败:', error)
    const errorMsg = error?.response?.data?.message || error?.message || '加签失败'
    if (errorMsg.includes('锁定') || errorMsg.includes('系统繁忙') || errorMsg.includes('占用')) {
      ElMessage.warning(errorMsg + '，请刷新页面后重试')
    } else {
      ElMessage.error(errorMsg)
    }
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  fetchStatistics()
  fetchTaskList()
})
</script>

<style lang="scss" scoped>
.todo-container {
  .stat-card {
    margin-bottom: 20px;
    cursor: pointer;
    transition: all 0.3s;

    &:hover {
      box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
    }

    .stat-item {
      display: flex;
      align-items: center;
    }

    .stat-icon {
      width: 56px;
      height: 56px;
      border-radius: 8px;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 28px;
      color: #fff;

      &.all {
        background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
      }

      &.urgent {
        background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
      }

      &.overdue {
        background: linear-gradient(135deg, #fa709a 0%, #fee140 100%);
      }

      &.today {
        background: linear-gradient(135deg, #30cfd0 0%, #330867 100%);
      }
    }

    .stat-info {
      margin-left: 16px;

      .stat-value {
        font-size: 28px;
        font-weight: 600;
        color: #303133;
        line-height: 1.2;
      }

      .stat-label {
        font-size: 14px;
        color: #909399;
        margin-top: 4px;
      }
    }
  }

  .list-card {
    .card-header {
      display: flex;
      justify-content: space-between;
      align-items: center;

      .search-box {
        display: flex;
        align-items: center;
      }
    }

    .task-list {
      .task-item {
        display: flex;
        padding: 16px;
        border-bottom: 1px solid #ebeef5;
        cursor: pointer;
        transition: background-color 0.3s;

        &:hover {
          background-color: #f5f7fa;
        }

        &:last-child {
          border-bottom: none;
        }

        .task-left {
          margin-right: 16px;
        }

        .task-middle {
          flex: 1;
          min-width: 0;

          .task-title {
            display: flex;
            align-items: center;
            margin-bottom: 8px;

            .title-text {
              font-size: 16px;
              font-weight: 500;
              color: #303133;
              margin-right: 12px;
            }

            .status-tag, .urgent-tag {
              margin-right: 8px;
            }
          }

          .task-info {
            display: flex;
            flex-wrap: wrap;
            margin-bottom: 12px;
            font-size: 13px;
            color: #909399;

            .info-item {
              display: flex;
              align-items: center;
              margin-right: 20px;
              margin-bottom: 4px;

              .el-icon {
                margin-right: 4px;
              }
            }
          }

          .task-action {
            .el-button {
              margin-right: 8px;
            }
          }
        }

        .task-right {
          min-width: 140px;
          text-align: right;

          .task-node, .task-time {
            margin-bottom: 8px;

            .node-label, .time-label {
              display: block;
              font-size: 12px;
              color: #c0c4cc;
              margin-bottom: 2px;
            }

            .node-name, .time-value {
              font-size: 14px;
              color: #606266;
            }
          }
        }
      }
    }

    .pagination {
      margin-top: 20px;
      display: flex;
      justify-content: flex-end;
    }
  }
}
</style>
