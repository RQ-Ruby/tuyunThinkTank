<template>
  <section id="story" class="ab-section ab-story" data-reveal>
    <div class="ty-container">
      <div class="ab-section__marker">
        <span class="ab-kicker"><i></i>02 / STORY</span>
        <span class="ab-mono">{{ localeStore.ll('WHY IT EXISTS', '为什么做图云') }}</span>
      </div>

      <div class="ab-story__intro">
        <h2>{{ localeStore.ll('It began with a real problem.', '从一个真实的问题开始。') }}</h2>
        <p>
          {{ localeStore.ll('I did not want to build a feature list. I wanted to solve a recurring frustration of my own: images keep growing, but the one I actually need becomes harder to find.', '我并不想把图云做成一个功能清单，而是想解决自己在整理视觉素材时反复遇到的困扰：图片越来越多，真正需要的画面却越来越难找。') }}
        </p>
      </div>

      <div class="ab-story__grid">
        <article class="ab-story__card">
          <span>01 / WHY</span>
          <h3>{{ localeStore.ll('Start with your own problem.', '先解决自己的问题。') }}</h3>
          <p>{{ localeStore.ll('Every useful product begins as a small, personal inconvenience. I built the first version for the way I collect, compare and remember images.', '每个有用的产品都从一个具体的麻烦开始。我按照自己收集、比较和记住图片的方式，做了第一版。') }}</p>
        </article>
        <article class="ab-story__card">
          <span>02 / CARE</span>
          <h3>{{ localeStore.ll('Keep the reason behind a choice.', '让每次选择留下理由。') }}</h3>
          <p>{{ localeStore.ll('A selected image is not just a file. It carries a direction, a reference and a conversation. TUYUN tries to keep that context close to the work.', '一张被选中的图片不只是文件，它还带着方向、参考和沟通过程。图云希望这些上下文能跟着作品一起被保留下来。') }}</p>
        </article>
        <article class="ab-story__card">
          <span>03 / TIME</span>
          <h3>{{ localeStore.ll('Make something that can stay.', '把作品留在时间里。') }}</h3>
          <p>{{ localeStore.ll('I want this to remain an honest independent project: small enough to stay close to the craft, open enough for other people to make it better.', '我希望它一直是一个诚实的个人项目：足够小，能贴近真实的创作过程；也足够开放，能让其他人把它做得更好。') }}</p>
        </article>
      </div>

      <blockquote class="ab-story__quote">
        {{ localeStore.ll('What I hope TUYUN leaves behind is not only a collection of images, but a record of how a person learned to see, choose and organize them.', '我希望图云最终留下的，不只是一批图片，而是一个人如何理解、选择和组织视觉内容的过程。') }}
      </blockquote>

      <div class="ab-story__value" data-reveal>
        <div class="ab-story__value-head">
          <span>03 / VALUE</span>
          <h3>{{ localeStore.ll('This matters beyond one person.', '这件事情的意义，不只属于我一个人。') }}</h3>
        </div>
        <div class="ab-story__value-grid">
          <article>
            <span>01</span>
            <strong>{{ localeStore.ll('For creators', '对创作者') }}</strong>
            <p>{{ localeStore.ll('Less time spent searching for files, and more room to remember why an image mattered in the first place.', '少花一点时间翻找文件，多留一点空间记住一张图片最初为什么重要。') }}</p>
          </article>
          <article>
            <span>02</span>
            <strong>{{ localeStore.ll('For teams', '对团队') }}</strong>
            <p>{{ localeStore.ll('A shared visual language keeps context, permissions and decisions together when work changes hands.', '共同的视觉语言让上下文、权限和决定在交接时仍然留在一起。') }}</p>
          </article>
          <article>
            <span>03</span>
            <strong>{{ localeStore.ll('For visual culture', '对公共视觉文化') }}</strong>
            <p>{{ localeStore.ll('Images become findable, traceable and reusable pieces of memory instead of loose files that disappear over time.', '图片不再只是慢慢消失的零散文件，而会成为可找到、可追溯、可继续使用的记忆。') }}</p>
          </article>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { useLocaleStore } from '@/stores/useLocaleStore'

const localeStore = useLocaleStore()
</script>
