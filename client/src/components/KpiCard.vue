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
  background: var(--bg-card);
  border-radius: var(--border-radius);
  padding: var(--space-6) var(--space-6);
  border: 1px solid var(--border-color);
  box-shadow: var(--shadow-1);
  transition: box-shadow 0.3s;
}
.kpi-card:hover {
  box-shadow: var(--shadow-2);
}
.kpi-label {
  font-size: var(--text-xs);
  color: var(--text-tertiary);
  margin-bottom: var(--space-2);
}
.kpi-value {
  font-size: var(--text-2xl);
  font-weight: 700;
  line-height: 1.2;
}
.kpi-unit {
  font-size: var(--text-sm);
  font-weight: 400;
  margin-left: var(--space-1);
}
.kpi-trend {
  font-size: var(--text-xs);
  color: var(--color-success);
  margin-top: var(--space-2);
}
</style>
