<template>
  <div class="database-table">
    <div v-for="table in tables" :key="table.name" class="table-card app-card">
      <div class="table-header">
        <div class="table-title">
          <el-icon class="table-icon"><Coin /></el-icon>
          <h3>{{ table.name }}</h3>
          <el-tag size="small" type="info" effect="plain">{{ table.comment }}</el-tag>
        </div>
      </div>
      <el-table
        :data="table.columns"
        border
        size="small"
        style="width: 100%"
        :header-cell-style="{ background: '#fafafa', color: '#606266', fontSize: '13px' }"
      >
        <el-table-column prop="name" label="字段名" min-width="130" />
        <el-table-column prop="type" label="数据类型" min-width="100" />
        <el-table-column prop="comment" label="说明" min-width="150" show-overflow-tooltip />
        <el-table-column label="主键" width="70" align="center">
          <template #default="{ row }">
            <el-icon v-if="row.primaryKey" color="#409EFF"><Select /></el-icon>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="自增" width="70" align="center">
          <template #default="{ row }">
            <el-icon v-if="row.autoIncrement" color="#67c23a"><Select /></el-icon>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="可空" width="70" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.nullable" size="small" type="warning" effect="plain">YES</el-tag>
            <el-tag v-else size="small" type="danger" effect="plain">NO</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { Coin, Select } from '@element-plus/icons-vue'

defineProps({
  tables: {
    type: Array,
    required: true,
    default: () => []
  }
})
</script>

<style scoped>
.database-table {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.table-card {
  padding: 20px;
}

.table-header {
  margin-bottom: 16px;
}

.table-title {
  display: flex;
  align-items: center;
  gap: 8px;
}

.table-title h3 {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin: 0;
}

.table-icon {
  color: #409EFF;
  font-size: 20px;
}
</style>
