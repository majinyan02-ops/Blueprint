<template>
  <div class="api-table">
    <div v-for="group in apiGroups" :key="group.name" class="api-group app-card">
      <div class="group-header">
        <el-icon class="group-icon"><Folder /></el-icon>
        <h3 class="group-name">{{ group.name }}</h3>
        <el-tag size="small" type="info" effect="plain">{{ group.apis.length }} 个接口</el-tag>
      </div>
      <el-table
        :data="group.apis"
        border
        size="small"
        style="width: 100%"
        :header-cell-style="{ background: '#fafafa', color: '#606266', fontSize: '13px' }"
      >
        <el-table-column label="方法" width="100" align="center">
          <template #default="{ row }">
            <el-tag
              :type="getMethodType(row.method)"
              size="small"
              effect="dark"
              class="method-tag"
            >
              {{ row.method }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="path" label="URL" width="200" show-overflow-tooltip />
        <el-table-column label="说明" width="140" show-overflow-tooltip>
          <template #default="{ row }">
            {{ row.name || row.description || row.remark || '' }}
          </template>
        </el-table-column>
        <el-table-column label="请求参数" min-width="320">
          <template #default="{ row }">
            <div class="param-list" v-if="getAllParams(row).length">
              <el-tag
                v-for="(param, index) in getAllParams(row)"
                :key="index"
                size="small"
                type="info"
                effect="plain"
                class="param-tag"
              >
                {{ param.name }}: {{ param.type }}
              </el-tag>
            </div>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        <el-table-column label="返回值" width="100" show-overflow-tooltip>
          <template #default="{ row }">
            <code class="return-type">{{ row.returnType || 'JSON' }}</code>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { Folder } from '@element-plus/icons-vue'

defineProps({
  apiGroups: {
    type: Array,
    required: true,
    default: () => []
  }
})

function getMethodType(method) {
  const map = {
    'GET': 'success',
    'POST': 'primary',
    'PUT': 'warning',
    'DELETE': 'danger',
    'PATCH': 'info'
  }
  return map[method.toUpperCase()] || 'info'
}

/**
 * 合并 requestParams（URL/query 参数）和 requestBody（body 参数）
 * 让请求参数列能同时显示两种参数
 */
function getAllParams(row) {
  const params = []

  // URL / query 参数
  if (row.requestParams && row.requestParams.length) {
    row.requestParams.forEach(p => {
      params.push({ name: p.name + (p.location === 'path' ? ' (路径)' : ''), type: p.type })
    })
  }

  // body 参数
  if (row.requestBody && row.requestBody.properties) {
    const props = row.requestBody.properties
    Object.keys(props).forEach(key => {
      const prop = props[key]
      const type = prop.type || 'Object'
      const required = row.requestBody.required && row.requestBody.required.includes(key) ? ' (必填)' : ''
      params.push({ name: key + required, type })
    })
  }

  return params
}
</script>

<style scoped>
.api-table {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.api-group {
  padding: 20px;
}

.group-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 16px;
}

.group-icon {
  color: #409EFF;
  font-size: 20px;
}

.group-name {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin: 0;
}

.method-tag {
  font-weight: 600;
  letter-spacing: 0.5px;
  min-width: 60px;
}

.param-list {
  display: flex;
  flex-wrap: wrap;
  row-gap: 8px;
  column-gap: 6px;
  padding: 2px 0;
}

.param-tag {
  font-size: 11px;
  border-radius: 3px;
  line-height: 1.8;
}

.no-data {
  color: #c0c4cc;
}

.return-type {
  font-family: 'Consolas', monospace;
  font-size: 12px;
  color: #409EFF;
  background: #ecf5ff;
  padding: 2px 6px;
  border-radius: 3px;
}
</style>
