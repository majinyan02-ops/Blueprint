<template>
  <div class="er-diagram-render">
    <div class="diagram-toolbar">
      <el-button-group>
        <el-button size="small" @click="zoomIn">
          <el-icon><ZoomIn /></el-icon>
          放大
        </el-button>
        <el-button size="small" @click="zoomOut">
          <el-icon><ZoomOut /></el-icon>
          缩小
        </el-button>
        <el-button size="small" @click="resetZoom">
          <el-icon><FullScreen /></el-icon>
          重置
        </el-button>
      </el-button-group>
    </div>
    <div
      class="diagram-container"
      ref="containerRef"
      @mousedown="startDrag"
      @mousemove="onDrag"
      @mouseup="stopDrag"
      @mouseleave="stopDrag"
      @wheel="onWheel"
    >
      <div
        class="diagram-content"
        :style="{ transform: `scale(${scale}) translate(${translateX}px, ${translateY}px)` }"
      >
        <div ref="mermaidRef" class="mermaid-chart"></div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, watch, nextTick } from 'vue'
import mermaid from 'mermaid'
import { ZoomIn, ZoomOut, FullScreen } from '@element-plus/icons-vue'

const props = defineProps({
  definition: {
    type: String,
    default: ''
  }
})

const containerRef = ref(null)
const mermaidRef = ref(null)
const scale = ref(1.5)
const translateX = ref(0) 
const translateY = ref(0)
const isDragging = ref(false)
const startX = ref(0)
const startY = ref(0)

// 初始化 Mermaid
onMounted(() => {
  mermaid.initialize({
    startOnLoad: false,
    theme: 'default',
    er: {
      useMaxWidth: false
    }
  })
  if (props.definition) {
    renderDiagram()
  }
})

watch(() => props.definition, () => {
  if (props.definition) {
    renderDiagram()
  }
})

async function renderDiagram() {
  if (!mermaidRef.value || !props.definition) return
  try {
    // 生成唯一 ID，避免重复渲染冲突
    const id = 'er-diagram-' + Date.now() + '-' + Math.random().toString(36).slice(2, 8)
    const { svg } = await mermaid.render(id, props.definition)
    mermaidRef.value.innerHTML = svg
  } catch (err) {
    console.error('Mermaid 渲染失败:', err)
    mermaidRef.value.innerHTML = '<p style="color: #f56c6c; padding: 20px;">ER 图渲染失败，请检查数据格式</p>'
  }
}

function zoomIn() {
  scale.value = Math.min(scale.value + 0.1, 3)
}

function zoomOut() {
  scale.value = Math.max(scale.value - 0.1, 0.3)
}

function resetZoom() {
  scale.value = 1.5
  translateX.value = 0
  translateY.value = 0
}

function startDrag(e) {
  isDragging.value = true
  startX.value = e.clientX - translateX.value
  startY.value = e.clientY - translateY.value
}

function onDrag(e) {
  if (!isDragging.value) return
  translateX.value = e.clientX - startX.value
  translateY.value = e.clientY - startY.value
}

function stopDrag() {
  isDragging.value = false
}

function onWheel(e) {
  e.preventDefault()
  if (e.deltaY < 0) {
    scale.value = Math.min(scale.value + 0.05, 3)
  } else {
    scale.value = Math.max(scale.value - 0.05, 0.3)
  }
}
</script>

<style scoped>
.er-diagram-render {
  width: 100%;
}

.diagram-toolbar {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 12px;
}

.diagram-container {
  width: 100%;
  height: 600px;
  overflow: hidden;
  background: #ffffff;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  cursor: grab;
  position: relative;
}

.diagram-container:active {
  cursor: grabbing;
}

.diagram-content {
  transform-origin: center center;
  transition: transform 0.1s ease;
  display: flex;
  justify-content: center;
  padding: 20px;
  min-width: 100%;
  min-height: 100%;
}

.mermaid-chart {
  display: flex;
  justify-content: center;
}

.mermaid-chart :deep(svg) {
  max-width: 100%;
  height: auto;
}
</style>
