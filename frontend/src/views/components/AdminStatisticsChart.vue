<template>
  <div class="statistics-chart" ref="chart" :style="{ height: height + 'px' }"
       role="img" :aria-label="label"></div>
</template>

<script>
import * as echarts from 'echarts/core';
import { BarChart, LineChart, PieChart } from 'echarts/charts';
import { GridComponent, TooltipComponent, LegendComponent } from 'echarts/components';
import { CanvasRenderer } from 'echarts/renderers';

echarts.use([BarChart, LineChart, PieChart, GridComponent, TooltipComponent, LegendComponent, CanvasRenderer]);

export default {
  name: 'AdminStatisticsChart',
  props: {
    option: { type: Object, required: true },
    label: { type: String, required: true },
    height: { type: Number, default: 270 }
  },
  mounted() {
    // 图表实例不放入 Vue 响应式 data。
    this.chartInstance = echarts.init(this.$refs.chart);
    this.draw();
    window.addEventListener('resize', this.resize);
    if (typeof ResizeObserver !== 'undefined') {
      this.chartObserver = new ResizeObserver(this.resize);
      this.chartObserver.observe(this.$refs.chart);
    }
  },
  watch: {
    option() { this.draw(); },
    height() { this.$nextTick(this.resize); }
  },
  beforeDestroy() {
    window.removeEventListener('resize', this.resize);
    if (this.chartObserver) this.chartObserver.disconnect();
    if (this.chartInstance) this.chartInstance.dispose();
    this.chartInstance = null;
  },
  methods: {
    draw() {
      if (this.chartInstance) this.chartInstance.setOption(this.option, true);
    },
    resize() {
      if (this.chartInstance) this.chartInstance.resize();
    }
  }
};
</script>

<style scoped>
.statistics-chart { width: 100%; min-width: 0; }
</style>
