<template>
  <el-card class="role-card" shadow="hover">
    <div class="role-card-header">
      <div class="role-avatar">
        <el-icon :size="32"><User /></el-icon>
      </div>
      <div class="role-info">
        <h3 class="role-name">{{ role.name }}</h3>
        <p class="role-desc">{{ role.description }}</p>
      </div>
    </div>
    <el-divider />
    <div class="role-permissions">
      <h4 class="perm-title">权限与功能</h4>
      <div class="perm-list">
        <el-tag
          v-for="(perm, index) in role.permissions"
          :key="index"
          type="primary"
          size="small"
          class="perm-tag"
          effect="plain"
        >
          {{ perm }}
        </el-tag>
      </div>
    </div>
  </el-card>
</template>

<script setup>
import { User } from '@element-plus/icons-vue'

defineProps({
  role: {
    type: Object,
    required: true,
    default: () => ({
      name: '',
      description: '',
      permissions: []
    })
  }
})
</script>

<style scoped>
.role-card {
  border-radius: 8px;
  transition: transform 0.3s ease, box-shadow 0.3s ease;
  width: 100%;
  min-width: 280px;
}

.role-card:hover {
  transform: translateY(-2px);
}

.role-card-header {
  display: flex;
  align-items: center;
  gap: 16px;
}

.role-avatar {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: linear-gradient(135deg, #409EFF, #66b1ff);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #ffffff;
  flex-shrink: 0;
}

.role-info {
  flex: 1;
  min-width: 0;
}

.role-name {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.role-desc {
  font-size: 13px;
  color: #909399;
  line-height: 1.5;
  word-break: break-word;
}

.role-permissions {
  padding-top: 4px;
}

.perm-title {
  font-size: 14px;
  font-weight: 500;
  color: #606266;
  margin-bottom: 10px;
}

.perm-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.perm-tag {
  border-radius: 4px;
}
</style>
