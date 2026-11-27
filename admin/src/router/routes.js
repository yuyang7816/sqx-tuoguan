export const protectedRoutes = [
  {
    path: '/404',
    name: 'not-found',
    component: () => import('@/views/NotFoundView.vue'),
    meta: { title: '页面不存在', hidden: true },
  },
  {
    path: '/dashboard',
    name: 'dashboard',
    component: () => import('@/views/DashboardView.vue'),
    meta: { title: '工作台', icon: 'DataBoard', affix: true },
  },
  {
    path: '/orders',
    name: 'order-center',
    component: () => import('@/views/education/EduBusinessView.vue'),
    meta: { title: '订单中心', eduKey: 'orders' },
  },
  {
    path: '/first-payment',
    name: 'first-payment',
    component: () => import('@/views/education/FirstPaymentView.vue'),
    meta: { title: '首次缴费录入' },
  },
  {
    path: '/renew-payment',
    name: 'renew-payment',
    component: () => import('@/views/education/RenewPaymentView.vue'),
    meta: { title: '续费账单录入' },
  },
  {
    path: '/finance',
    name: 'finance-center',
    component: () => import('@/views/finance/FinanceCenterView.vue'),
    meta: { title: '财务中心' },
  },
  {
    path: '/users',
    name: 'users',
    component: () => import('@/views/user/UserListView.vue'),
    meta: { title: '用户管理', icon: 'User', permission: 'userList:list' },
  },
  {
    path: '/users/messages',
    name: 'user-message-center',
    component: () => import('@/views/user/MessageCenterView.vue'),
    meta: { title: '消息中心', permission: 'message:list' },
  },
  {
    path: '/users/cancellations',
    name: 'user-cancellation-center',
    component: () => import('@/views/user/CancellationView.vue'),
    meta: { title: '注销信息', permission: 'messageZx:list' },
  },
  {
    path: '/users/integrals',
    name: 'user-integral-details',
    component: () => import('@/views/user/IntegralDetailsView.vue'),
    meta: { title: '积分明细', hidden: true },
  },
  {
    path: '/users/chats',
    name: 'user-chat-records',
    component: () => import('@/views/user/ChatRecordView.vue'),
    meta: { title: '聊天记录' },
  },
  {
    path: '/users/:id',
    name: 'user-detail',
    component: () => import('@/views/UserDetailView.vue'),
    meta: { title: '用户信息', activeMenu: '/users', hidden: true, permission: 'userList:list' },
  },
  {
    path: '/schools',
    name: 'schools',
    component: () => import('@/views/education/EduBusinessView.vue'),
    meta: { title: '学校管理', eduKey: 'schools' },
  },
  {
    path: '/teachers',
    name: 'teachers',
    component: () => import('@/views/education/EduBusinessView.vue'),
    meta: { title: '教师管理', eduKey: 'teachers' },
  },
  {
    path: '/classes',
    name: 'classes',
    component: () => import('@/views/education/EduBusinessView.vue'),
    meta: { title: '班级管理', eduKey: 'classes' },
  },
  {
    path: '/grades',
    name: 'grades',
    component: () => import('@/views/education/EduBusinessView.vue'),
    meta: { title: '年级管理', eduKey: 'grades' },
  },
  {
    path: '/students',
    name: 'students',
    component: () => import('@/views/education/EduBusinessView.vue'),
    meta: { title: '学员管理', eduKey: 'students' },
  },
  {
    path: '/parents',
    name: 'parents',
    component: () => import('@/views/education/EduBusinessView.vue'),
    meta: { title: '家长管理', eduKey: 'parents' },
  },
  {
    path: '/attendance',
    name: 'attendance',
    component: () => import('@/views/education/EduBusinessView.vue'),
    meta: { title: '学生考勤', eduKey: 'attendance' },
  },
  {
    path: '/transfer-records',
    name: 'transfer-records',
    component: () => import('@/views/education/EduBusinessView.vue'),
    meta: { title: '接送记录', eduKey: 'transfers' },
  },
  {
    path: '/leaves',
    name: 'leaves',
    component: () => import('@/views/education/EduBusinessView.vue'),
    meta: { title: '请假管理', eduKey: 'leaves' },
  },
  {
    path: '/homework',
    name: 'homework',
    component: () => import('@/views/education/EduBusinessView.vue'),
    meta: { title: '作业管理', eduKey: 'homework' },
  },
  {
    path: '/mistake-notebook',
    name: 'mistake-notebook',
    component: () => import('@/views/education/EduBusinessView.vue'),
    meta: { title: '错题本管理', eduKey: 'mistakes' },
  },
  {
    path: '/mistake-notebook/batch-import',
    name: 'mistake-batch-import',
    component: () => import('@/views/education/BatchMistakeImportView.vue'),
    meta: { title: '批量录入错题', activeMenu: '/mistake-notebook', hidden: true },
  },
  {
    path: '/configs',
    name: 'configs',
    component: () => import('@/views/education/EduBusinessView.vue'),
    meta: { title: '配置管理', eduKey: 'configs' },
  },
  {
    path: '/services',
    name: 'services',
    component: () => import('@/views/education/EduBusinessView.vue'),
    meta: { title: '服务合约管理', eduKey: 'services' },
  },

  {
    path: '/system',
    name: 'system',
    redirect: '/system/admins',
    meta: { title: '系统管理', icon: 'Setting' },
    children: [
      {
        path: '/system/admins',
        name: 'system-admins',
        component: () => import('@/views/system/AdminManagerView.vue'),
        meta: { title: '管理员管理', permission: 'sys:user:list' },
      },
      {
        path: '/system/roles',
        name: 'system-roles',
        component: () => import('@/views/system/RoleManagerView.vue'),
        meta: { title: '角色权限', permission: 'sys:role:list' },
      },
      {
        path: '/system/menus',
        name: 'system-menus',
        component: () => import('@/views/system/MenuManagerView.vue'),
        meta: { title: '菜单权限', permission: 'sys:menu:list' },
      },
      {
        path: '/system/dicts',
        name: 'system-dicts',
        component: () => import('@/views/system/DictManagerView.vue'),
        meta: { title: '系统字典', hidden: true },
      },
      {
        path: '/system/upgrades',
        name: 'system-upgrades',
        component: () => import('@/views/system/UpgradeConfigView.vue'),
        meta: { title: '升级配置', permission: 'app:list' },
      },
      {
        path: '/system/configs',
        name: 'system-configs',
        component: () => import('@/views/system/SystemConfigView.vue'),
        meta: { title: '系统配置', permission: 'allocationList:list' },
      },
    ],
  },
  {
    path: '/content',
    name: 'content',
    redirect: '/content/help-center',
    meta: { title: '内容运营', icon: 'Files' },
    children: [
      
      {
        path: '/content/help-center',
        name: 'content-help-center',
        component: () => import('@/views/content/HelpCenterView.vue'),
        meta: { title: '帮助中心' },
      },
      {
        path: '/content/cities',
        name: 'content-cities',
        component: () => import('@/views/content/CityManagerView.vue'),
        meta: { title: '城市管理', permission: 'citys:list' },
      },
      {
        path: '/content/decorations',
        name: 'content-decorations',
        component: () => import('@/views/decoration/HomeDecorationView.vue'),
        meta: { title: '首页装修', permission: 'bannerList:list' },
      },
    ],
  },
]

export const whiteRoutes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { title: '登录' },
  },
]
