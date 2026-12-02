<template>
  <div ref="pageRef" class="about-page" :class="{ 'is-zh': !localeStore.isEnglish }">
    <AboutHero />
    <AboutValue />
    <AboutSystem />
    <AboutWorkflow />
    <AboutAgent />
    <AboutAuthor />
  </div>
</template>

<script setup lang="ts">
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useLocaleStore } from '@/stores/useLocaleStore'
import AboutHero from './AboutHero.vue'
import AboutValue from './AboutValue.vue'
import AboutSystem from './AboutSystem.vue'
import AboutWorkflow from './AboutWorkflow.vue'
import AboutAgent from './AboutAgent.vue'
import AboutAuthor from './AboutAuthor.vue'

const localeStore = useLocaleStore()
const pageRef = ref<HTMLElement | null>(null)
let observer: IntersectionObserver | undefined
let revealNodes: HTMLElement[] = []
let scrollFrame = 0

function revealInView() {
  const threshold = window.innerHeight * 0.92
  revealNodes.forEach((node) => {
    if (node.classList.contains('is-visible')) return
    const rect = node.getBoundingClientRect()
    if (rect.top < threshold && rect.bottom > 0) {
      node.classList.add('is-visible')
      observer?.unobserve(node)
    }
  })
}

function onScroll() {
  if (scrollFrame) return
  scrollFrame = window.requestAnimationFrame(() => {
    revealInView()
    scrollFrame = 0
  })
}

onMounted(async () => {
  await nextTick()
  revealNodes = Array.from(pageRef.value?.querySelectorAll<HTMLElement>('[data-reveal]') ?? [])

  if ('IntersectionObserver' in window) {
    observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (!entry.isIntersecting) return
          entry.target.classList.add('is-visible')
          observer?.unobserve(entry.target)
        })
      },
      { rootMargin: '0px 0px -8% 0px', threshold: 0.06 },
    )
    revealNodes.forEach((node) => observer?.observe(node))
  } else {
    revealNodes.forEach((node) => node.classList.add('is-visible'))
  }

  window.addEventListener('scroll', onScroll, { passive: true })
  window.addEventListener('resize', onScroll)
  window.requestAnimationFrame(revealInView)
  window.setTimeout(revealInView, 160)
})

onBeforeUnmount(() => {
  observer?.disconnect()
  window.removeEventListener('scroll', onScroll)
  window.removeEventListener('resize', onScroll)
  if (scrollFrame) window.cancelAnimationFrame(scrollFrame)
})
</script>

<style src="./about.css"></style>
