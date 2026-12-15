import { createApp } from 'vue'
import { VueQueryPlugin } from '@tanstack/vue-query'
import { router } from './app/router'
import { queryClient } from './app/query-client'
import './style.css'
import App from './App.vue'

createApp(App)
  .use(VueQueryPlugin, { queryClient })
  .use(router)
  .mount('#app')
