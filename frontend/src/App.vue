<template>
  <!-- 使用 MainLayout 作为全局基础布局 -->
  <MainLayout>
    <router-view v-slot="{ Component }">
      <transition name="scale" mode="out-in">
        <component :is="Component" />
      </transition>
    </router-view>
  </MainLayout>
</template>

<script setup>
import MainLayout from './components/layout/MainLayout.vue'
</script>

<style>

:root {
  --primary-color: #3eaf7c;  /* 类似 Vue 的主题绿 */
  --bg-color-main: #f4f5f5;  /* 网页底部浅灰背景色 */
  --bg-color-dark: #2c2c32;  /* 原图上半部分的深色背景 */
  --text-color: #333333;
}

html, body {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
  background-color: var(--bg-color-main);
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
  color: var(--text-color);
  -webkit-font-smoothing: antialiased; 
}

*, *::before, *::after {
  box-sizing: inherit;
}

a {
  text-decoration: none;
  color: inherit;
}

ul, li {
  list-style: none;
  margin: 0;
  padding: 0;
}
</style>