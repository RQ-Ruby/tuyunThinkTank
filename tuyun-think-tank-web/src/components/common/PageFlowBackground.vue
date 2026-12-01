<template>
  <div class="page-flow-bg" :class="`is-${variant}`" aria-hidden="true">
    <svg viewBox="0 0 1600 620" preserveAspectRatio="xMidYMin slice">
      <g class="flow-lines">
        <path v-for="(path, index) in paths" :key="path" class="flow-line" :d="path" :style="{ animationDelay: `${0.02 + index * 0.05}s` }" />
      </g>
      <g class="flow-points">
        <circle v-for="(point, index) in points" :key="`${point[0]}-${point[1]}`" :cx="point[0]" :cy="point[1]" :r="point[2]" :style="{ animationDelay: `${0.18 + index * 0.05}s` }" />
      </g>
    </svg>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

type FlowVariant = 'gallery' | 'space' | 'agent' | 'review'

const props = defineProps<{ variant: FlowVariant }>()

const patterns: Record<FlowVariant, { paths: string[]; points: Array<[number, number, number]> }> = {
  gallery: {
    paths: [
      'M630 18C930 5 1230 82 1510 218C1586 255 1634 303 1658 358',
      'M748 36C1011 31 1260 104 1498 224C1566 260 1610 305 1632 354',
      'M886 54C1104 58 1308 121 1508 232C1562 262 1600 300 1620 340',
      'M1012 74C1187 85 1356 139 1510 238C1550 263 1576 290 1592 318',
    ],
    points: [[1120, 92, 2.2], [1342, 151, 1.8], [1532, 275, 2.4]],
  },
  space: {
    paths: [
      'M115 0C115 132 212 224 352 224C492 224 588 316 588 448C588 526 630 584 704 630',
      'M184 0C184 104 250 166 352 166C454 166 520 232 520 334C520 424 568 492 654 546',
      'M252 0C252 77 294 109 352 109C410 109 452 151 452 209C452 294 514 376 606 434',
      'M1518 46C1380 65 1272 150 1210 276C1166 366 1094 432 994 474',
    ],
    points: [[352, 224, 2.2], [588, 320, 1.8], [994, 474, 2.4]],
  },
  agent: {
    paths: [
      'M720 42C866 25 1018 79 1104 180C1192 284 1302 328 1432 326C1530 324 1600 350 1650 398',
      'M768 84C902 72 1030 120 1112 214C1198 312 1304 360 1438 362C1520 364 1574 382 1614 414',
      'M814 128C936 120 1044 164 1120 252C1200 344 1306 392 1442 398C1496 400 1540 410 1578 428',
      'M944 196C1018 208 1080 252 1130 320',
    ],
    points: [[1104, 180, 2.4], [1432, 326, 2], [1578, 428, 2.6]],
  },
  review: {
    paths: [
      'M20 82C180 82 300 142 378 252C456 362 578 422 738 422C898 422 1018 482 1098 594',
      'M20 142C164 142 268 194 338 292C408 390 520 452 674 454C824 456 940 514 1010 622',
      'M20 202C146 202 236 246 298 332C360 418 466 482 612 486C748 490 858 546 920 640',
      'M1116 54C1260 70 1378 132 1470 240C1514 292 1562 322 1616 338',
    ],
    points: [[378, 252, 2.2], [738, 422, 1.8], [1470, 240, 2.4]],
  },
}

const paths = computed(() => patterns[props.variant].paths)
const points = computed(() => patterns[props.variant].points)
</script>

<style scoped>
.page-flow-bg {
  position: absolute;
  z-index: 0;
  top: 0;
  right: 0;
  left: 0;
  height: min(52vh, 540px);
  overflow: hidden;
  pointer-events: none;
}

.page-flow-bg svg {
  width: 100%;
  height: 100%;
}

.flow-line {
  fill: none;
  stroke: rgba(0, 0, 0, 0.11);
  stroke-width: 1;
  stroke-dasharray: 1900;
  stroke-dashoffset: 1900;
  opacity: 0;
  animation: flow-draw 0.9s cubic-bezier(0.22, 0.7, 0.2, 1) forwards;
}

.is-space .flow-line {
  stroke: rgba(0, 0, 0, 0.085);
}

.is-agent .flow-line {
  stroke: rgba(0, 0, 0, 0.075);
  stroke-dasharray: 1200;
  stroke-dashoffset: 1200;
}

.is-review .flow-line {
  stroke: rgba(0, 0, 0, 0.095);
}

.flow-points circle {
  fill: rgba(0, 0, 0, 0.3);
  opacity: 0;
  transform-box: fill-box;
  transform-origin: center;
  animation: flow-point-in 0.5s ease forwards;
}

@keyframes flow-draw {
  to {
    stroke-dashoffset: 0;
    opacity: 1;
  }
}

@keyframes flow-point-in {
  from { opacity: 0; transform: scale(0.35); }
  to { opacity: 0.32; transform: scale(1); }
}

@media (max-width: 780px) {
  .page-flow-bg { height: 340px; }
}

@media (prefers-reduced-motion: reduce) {
  .flow-line,
  .flow-points circle { animation: none; }
  .flow-line { stroke-dashoffset: 0; opacity: 1; }
  .flow-points circle { opacity: 0.25; }
}
</style>
