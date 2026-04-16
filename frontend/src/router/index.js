import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import LoginView from '../views/LoginView.vue'
import RegisterView from '../views/RegisterView.vue'
import ProjectPlaygroundView from '../views/ProjectPlaygroundView.vue'
import KnowledgePlaygroundView from '../views/KnowledgePlaygroundView.vue'
import NewsFeedView from '../views/NewsFeedView.vue'
import ForumView from '../views/ForumView.vue'
import PostDetailView from '../views/PostDetailView.vue'
import UserCenterView from '../views/UserCenterView.vue'
import AllPapersView from '../views/AllPapersView.vue'
import StudyCenterView from '../views/StudyCenterView.vue'
import WebManualView from '../views/web-manual.vue'
const routes = [
  {
    path: '/',
    name: 'Home',
    component: HomeView
  },
  {
    path: '/login',
    name: 'Login',
    component: LoginView
  },
  {
    path: '/register',
    name: 'Register',
    component: RegisterView
  },
  {
    path: '/reset-password',
    name: 'ResetPassword',
    component: () => import('../views/ResetPasswordView.vue')
  },
  {
    path: '/course/:courseId', 
    name: 'CourseDetail',
    component: () => import('../views/CourseView.vue')
  },
  {
    path: '/project/:id',
    name: 'ProjectPlayground',
    component: ProjectPlaygroundView
  },
  {
    path: '/knowledge/:id',
    name: 'KnowledgePlayground',
    component: KnowledgePlaygroundView
  },
  { path: '/news-feed',
    name: 'NewsFeed',
    component: NewsFeedView
  },
  {
      path: '/forum',
      name: 'forum',
      component: ForumView
  },
  {
      path: '/user-center/:id?',
      name: 'UserCenter',
      component: UserCenterView
  },
  {
      path: '/news/:id',
      name: 'NewsDetail',
      component: () => import('../views/NewsDetailView.vue')
  },
  {
      path: '/forum/post/:id',
      name: 'postDetail',
      component: PostDetailView
  },
  {
      path: '/all-papers',
      name: 'AllPapers',
      component: AllPapersView
  },
  {
      path: '/study-center',
      name: 'StudyCenter',
      component: StudyCenterView
  },
  {
      path: '/web-manual',
      name: 'WebManual',
      component: WebManualView
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    // 始终滚动到顶部
    return { top: 0 }
  }
})

export default router
