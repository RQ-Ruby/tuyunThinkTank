import { createRouter, createWebHistory } from 'vue-router'
import HomeView  from '@/views/HomeView.vue'
/**
 * 路由配置
 */
const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
  {
    path: '/',
    name: '主页',
    component: HomeView,
  },
  {
    path: '/explore',
    name: '图库检索',
    component: () => import('@/views/ExploreView.vue'),
  },
    {
      path: '/add_picture',
      name: '新建图片',
      component: () => import('@/views/Picture/AddPictureView.vue'),
      meta: { requiresAuth: true },
    },
    {
      path: '/add_picture/batch',
      name: '批量创建图片',
      component: () => import('@/views/Picture/AddPictureBatchView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true },
    },
  {
    path: '/user/login',
    name: '用户登录',
    component: () => import('@/views/user/UserLoginView.vue'),
    meta: { hideLayout: true }
  },
  {
    path: '/user/register',
    name: '用户注册',
    component: () => import('@/views/user/UserRegisterView.vue'),
    meta: { hideLayout: true }
  },
  {
    path: '/user/profile',
    name: '个人中心',
    component: () => import('@/views/user/userProfile.vue'),
    meta: { requiresAuth: true },
  },
  {
    path: '/favorites',
    name: '我的收藏',
    component: () => import('@/views/user/MyFavoritesView.vue'),
    meta: { requiresAuth: true },
  },
  {
    path: '/my_uploads',
    name: '我的上传',
    component: () => import('@/views/user/MyUploadsView.vue'),
    meta: { requiresAuth: true },
  },


  {
    path: '/tag-explore',
    name: '标签探索',
    component: () => import('@/views/TagExploreView.vue'),
  },
  {
    path: '/admin',
    name: '管理概览',
    component: () => import('@/views/admin/AdminHomeView.vue'),
    meta: { requiresAuth: true, requiresAdmin: true },
  },
  {
    path: '/admin/vectorManage',
    name: '向量索引管理',
    component: () => import('@/views/admin/VectorManageView.vue'),
    meta: { requiresAuth: true, requiresAdmin: true },
  },
  {
    path: '/admin/agentManage',
    name: 'Agent 工具管理',
    component: () => import('@/views/admin/AgentManageView.vue'),
    meta: { requiresAuth: true, requiresAdmin: true },
  },
  {
    path: '/admin/graphManage',
    name: '图谱同步管理',
    component: () => import('@/views/admin/GraphManageView.vue'),
    meta: { requiresAuth: true, requiresAdmin: true },
  },  {
    path: '/admin/userManage',
    name: '用户管理',
    component: () => import('@/views/admin/UserManageView.vue'),
    meta: { requiresAuth: true, requiresAdmin: true },
  },
  {
    path: '/admin/pictureManage',
    name: '图片管理',
    component: () => import('@/views/admin/PictureManageView.vue'),
    meta: { requiresAuth: true, requiresAdmin: true },
  },
    {
      path: '/admin/spaceManage',
      name: '空间管理',
      component: () => import('@/views/admin/SpaceManageView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true },
    },
    {
      path: '/picture/:id',
      name: '图片详情',
      component: () => import('@/views/Picture/PictureInformationView.vue'),
      props: true,
    },
    {
      path: '/add_space',
      name: '创建空间',
      component: () => import('@/views/space/AddSpaceView.vue'),
      meta: { requiresAuth: true },
    },
    {
      path: '/space/edit/:id',
      name: '编辑空间',
      component: () => import('@/views/space/AddSpaceView.vue'),
      props: true,
      meta: { requiresAuth: true },
    },
    {
      path: '/my_space',
      name: '我的空间',
      component: () => import('@/views/space/MySpaceView.vue'),
      meta: { requiresAuth: true },
    },
    {
      path: '/space/:id',
      name: '空间详情',
      component: () => import('@/views/space/SpaceDetailView.vue'),
      props: true,
      meta: { requiresAuth: true },
    },
    {
      path: '/spaceUserManage/:id',
      name: '空间成员管理',
      component: () => import('@/views/space/SpaceUserManageView.vue'),
      props: true,
      meta: { requiresAuth: true },
    },

    {
      path: '/agent',
      name: 'AI 策展工作台',
      component: () => import('@/views/agent/AgentView.vue'),
      meta: { requiresAuth: true },
    },
    {
      path: '/about',
      name: '关于',
      component: () => import('@/views/about/AboutView.vue'),
    },
    {
      path: '/:pathMatch(.*)*',
      name: '页面未找到',
      component: () => import('@/views/NotFoundView.vue'),
    },
  ],
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition
    if (to.hash) return { el: to.hash, behavior: 'smooth', top: 90 }
    return { top: 0 }
  },
})





export default router
