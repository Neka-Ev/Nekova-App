<template>
  <KnowledgePlayground :knowledge-id="route.params.id" />
</template>

<script setup>
import { useRoute } from 'vue-router'
import KnowledgePlayground from '../components/developer-section/developer-knowledge/KnowledgePlayground.vue'

const route = useRoute()
</script>

