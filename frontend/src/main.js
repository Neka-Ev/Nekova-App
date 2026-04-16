import { createApp } from 'vue'
import './style.css'
import App from './App.vue'
import router from './router'
import { setupTelemetry } from './services/userTelemetryService'

setupTelemetry(router)

createApp(App)
    .use(router)
    .mount('#app')
