import request from './request'

// 审批模板相关
export function getTemplateList(params) {
  return request({
    url: '/approval/template/list',
    method: 'get',
    params
  })
}

export function getTemplateById(id) {
  return request({
    url: `/approval/template/${id}`,
    method: 'get'
  })
}

export function createTemplate(data) {
  return request({
    url: '/approval/template',
    method: 'post',
    data
  })
}

export function updateTemplate(data) {
  return request({
    url: '/approval/template',
    method: 'put',
    data
  })
}

export function deleteTemplate(id) {
  return request({
    url: `/approval/template/${id}`,
    method: 'delete'
  })
}

export function enableTemplate(id) {
  return request({
    url: `/approval/template/${id}/enable`,
    method: 'put'
  })
}

export function disableTemplate(id) {
  return request({
    url: `/approval/template/${id}/disable`,
    method: 'put'
  })
}

// 流程定义相关
export function getProcessList(params) {
  return request({
    url: '/approval/process/list',
    method: 'get',
    params
  })
}

export function getProcessById(id) {
  return request({
    url: `/approval/process/${id}`,
    method: 'get'
  })
}

export function createProcess(data) {
  return request({
    url: '/approval/process',
    method: 'post',
    data
  })
}

export function updateProcess(data) {
  return request({
    url: '/approval/process',
    method: 'put',
    data
  })
}

export function deleteProcess(id) {
  return request({
    url: `/approval/process/${id}`,
    method: 'delete'
  })
}

// 申请单相关
export function createApplication(data) {
  return request({
    url: '/approval/application',
    method: 'post',
    data
  })
}

export function getApplicationById(id) {
  return request({
    url: `/approval/application/${id}`,
    method: 'get'
  })
}

export function getMyApplications(params) {
  return request({
    url: '/approval/application/my',
    method: 'get',
    params
  })
}

// 审批操作相关
export function getTodoList(params) {
  return request({
    url: '/approval/todo/list',
    method: 'get',
    params
  })
}

export function getDoneList(params) {
  return request({
    url: '/approval/done/list',
    method: 'get',
    params
  })
}

export function getCcList(params) {
  return request({
    url: '/approval/cc/list',
    method: 'get',
    params
  })
}

export function approve(data) {
  return request({
    url: '/approval/action/approve',
    method: 'post',
    data
  })
}

export function reject(data) {
  return request({
    url: '/approval/action/reject',
    method: 'post',
    data
  })
}

export function transfer(data) {
  return request({
    url: '/approval/action/transfer',
    method: 'post',
    data
  })
}

export function addSign(data) {
  return request({
    url: '/approval/action/addSign',
    method: 'post',
    data
  })
}

export function cc(data) {
  return request({
    url: '/approval/action/cc',
    method: 'post',
    data
  })
}

export function urge(data) {
  return request({
    url: '/approval/action/urge',
    method: 'post',
    data
  })
}

export function withdraw(data) {
  return request({
    url: '/approval/action/withdraw',
    method: 'post',
    data
  })
}

export function getNodeStatus(params) {
  return request({
    url: '/approval/action/node/status',
    method: 'get',
    params
  })
}

export function getApplicationDetail(applicationId) {
  return request({
    url: `/approval/action/application/detail/${applicationId}`,
    method: 'get'
  })
}

// 审批历史相关
export function getApprovalHistory(applicationId) {
  return request({
    url: `/approval/history/${applicationId}`,
    method: 'get'
  })
}

export function getFlowDiagram(applicationId) {
  return request({
    url: `/approval/flow/${applicationId}`,
    method: 'get'
  })
}

// 动态表单相关
export function getFormFields(templateId) {
  return request({
    url: `/approval/form/fields/${templateId}`,
    method: 'get'
  })
}

export function saveFormData(data) {
  return request({
    url: '/approval/form/data',
    method: 'post',
    data
  })
}
