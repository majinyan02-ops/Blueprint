<template>
  <div class="module-table">
    <el-table
      :data="modules"
      border
      stripe
      style="width: 100%"
      :header-cell-style="{ background: '#f5f7fa', color: '#303133', fontWeight: '600' }"
    >
      <el-table-column prop="name" label="模块名称" min-width="140">
        <template #default="{ row }">
          <div class="module-name-cell">
            <el-icon class="module-icon"><Grid /></el-icon>
            <span>{{ row.name }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="description" label="模块描述" min-width="200" show-overflow-tooltip />
      <el-table-column label="功能列表" min-width="300">
        <template #default="{ row }">
          <div class="operation-list">
            <el-tag
              v-for="(feature, index) in row.features"
              :key="index"
              size="small"
              :type="getOperationType(feature)"
              class="operation-tag"
              effect="plain"
            >
              {{ feature }}
            </el-tag>
          </div>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { Grid } from '@element-plus/icons-vue'

defineProps({
  modules: {
    type: Array,
    required: true,
    default: () => []
  }
})

function getOperationType(op) {
  if (op.includes('增') || op.includes('创建') || op.includes('添加') || op.includes('新增')) return 'success'
  if (op.includes('删') || op.includes('删除') || op.includes('移除')) return 'danger'
  if (op.includes('改') || op.includes('编辑') || op.includes('修改') || op.includes('更新')) return 'warning'
  if (op.includes('查') || op.includes('查看') || op.includes('搜索') || op.includes('列表')) return ''
  return 'info'
}
</script>

<style scoped>
.module-name-cell {
  display: flex;
  align-items: center;
  gap: 6px;
  font-weight: 500;
}

.module-icon {
  color: #409EFF;
}

.operation-list {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.operation-tag {
  border-radius: 4px;
}
</style>
