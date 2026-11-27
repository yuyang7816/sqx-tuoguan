import {
	createRouter,
	createWebHistory
} from 'vue-router'
import {
	useAuthStore
} from '@/stores/auth'
import {
	protectedRoutes,
	whiteRoutes
} from '@/router/routes'

function normalizeRedirect(target) {
	if (!target || typeof target !== 'string' || target.startsWith('/login')) {
		return '/dashboard'
	}
	return target
}

const routes = [
	...whiteRoutes,
	{
		path: '/',
		component: () => import('@/layouts/AdminLayout.vue'),
		redirect: '/dashboard',
		children: protectedRoutes,
	},
	{
		path: '/:pathMatch(.*)*',
		redirect: '/404',
	},
]

const router = createRouter({
	history: createWebHistory(import.meta.env.BASE_URL),
	routes,
})

router.beforeEach(async (to) => {
	const authStore = useAuthStore()
	let restored = authStore.isLoggedIn

	if (authStore.token && (!authStore.isLoggedIn || !authStore.navLoaded)) {
		restored = await authStore.restore()
	}

	if (to.name === 'login' && authStore.isLoggedIn) {
		return normalizeRedirect(to.query.redirect)
	}

	if (to.name !== 'login' && !authStore.isLoggedIn) {
		return {
			path: '/login',
			query: {
				redirect: normalizeRedirect(to.fullPath)
			}
		}
	}

	if (authStore.token && !restored && to.name !== 'login') {
		return {
			path: '/login',
			query: {
				redirect: normalizeRedirect(to.fullPath)
			}
		}
	}

	if (to.meta?.permission && !authStore.hasPermission(to.meta.permission)) {
		return '/dashboard'
	}
})

router.afterEach((to) => {
	document.title = `${to.meta?.title || '后台管理'} | 托管管理台`
})

export default router
