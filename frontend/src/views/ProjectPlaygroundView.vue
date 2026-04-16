<template>
  <ProjectPlayground :project-id="route.params.id" />
</template>

<script setup>
import { useRoute } from 'vue-router'
import ProjectPlayground from '../components/developer-section/developer-project/ProjectPlayground.vue'

const route = useRoute()
</script>

