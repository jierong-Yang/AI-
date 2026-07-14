<script setup>
defineProps({
  label: { type: String, required: true },
  value: { type: [String, Number], required: true },
  unit: { type: String, default: '' },
  trend: { type: String, default: '' },
  color: { type: String, default: '#409EFF' }
})
</script>

<template>
  <div class="kpi-card">
    <div class="kpi-label">{{ label }}</div>
    <div class="kpi-value" :style="{ color }">
      {{ value }}<span class="kpi-unit">{{ unit }}</span>
    </div>
    <div class="kpi-trend" v-if="trend">{{ trend }}</div>
  </div>
</template>

<style scoped>
.kpi-card {
  background: #fff;
  border-radius: 8px;
  padding: 20px 24px;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
  transition: box-shadow 0.3s;
}
.kpi-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}
.kpi-label {
  font-size: 13px;
  color: #909399;
  margin-bottom: 8px;
}
.kpi-value {
  font-size: 32px;
  font-weight: 700;
  line-height: 1.2;
}
.kpi-unit {
  font-size: 14px;
  font-weight: 400;
  margin-left: 4px;
}
.kpi-trend {
  font-size: 12px;
  color: #67C23A;
  margin-top: 6px;
}
</style>
