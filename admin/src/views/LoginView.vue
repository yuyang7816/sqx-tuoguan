<script setup>
	import {
		onMounted,
		reactive,
		ref
	} from 'vue'
	import {
		useRoute,
		useRouter
	} from 'vue-router'
	import {
		ElMessage
	} from 'element-plus'
	import {
		useAuthStore
	} from '@/stores/auth'
	import {
		validateForm
	} from '@/utils/form'
	import {
		normalizeRequestErrorMessage
	} from '@/utils/request-error'
	import {
		getCaptchaUrl,
		getUUID
	} from '@/utils/tool'

	const route = useRoute()
	const router = useRouter()
	const authStore = useAuthStore()
	const formRef = ref()
	const loading = ref(false)
	const captchaUrl = ref('')
	const form = reactive({
		username: '',
		password: '',
		captcha: '',
		uuid: ''
	})
	const rules = {
		username: [{
			required: true,
			message: '请输入账号',
			trigger: 'blur'
		}],
		password: [{
			required: true,
			message: '请输入密码',
			trigger: 'blur'
		}],
		captcha: [{
			required: true,
			message: '请输入验证码',
			trigger: 'blur'
		}],
	}

	const featureItems = [
		{
			title: '组织与人员',
			desc: '学校、年级、班级、教师、学员、家长统一管理'
		},
		{
			title: '考勤与接送',
			desc: '学生考勤、接送记录、请假审批全程可溯'
		},
		{
			title: '教学与学情',
			desc: '作业布置批改、错题本录入与订正跟踪'
		},
		{
			title: '财务与合约',
			desc: '首次缴费、续费账单、服务合约与订单中心'
		},
	]

	function getRedirectTarget() {
		const redirect = Array.isArray(route.query.redirect) ? route.query.redirect[0] : route.query.redirect
		if (!redirect || typeof redirect !== 'string' || redirect.startsWith('/login')) {
			return '/dashboard'
		}
		return redirect
	}

	function refreshCaptcha() {
		form.uuid = getUUID()
		captchaUrl.value = getCaptchaUrl(form.uuid)
	}

	async function handleLogin() {
		if (loading.value) {
			return
		}
		const valid = await validateForm(formRef)
		if (!valid) {
			return
		}
		loading.value = true
		try {
			await authStore.login(form)
			ElMessage.success('登录成功')
			router.replace(getRedirectTarget())
		} catch (error) {
			if (!error?.__notified) {
				ElMessage.error(normalizeRequestErrorMessage(error, '登录失败'))
			}
			refreshCaptcha()
			form.captcha = ''
		} finally {
			loading.value = false
		}
	}

	onMounted(refreshCaptcha)
</script>

<template>
	<div class="login-shell">
		<div class="login-panel">
			<section class="login-brand">
				<div class="login-brand__top">
					<div class="login-brand__logo">托</div>
					<span class="login-kicker">省钱兄学生托管系统</span>
					<h1 class="login-title">托管后台</h1>
					<p class="login-desc">
						面向托管机构的运营中台，覆盖组织、教学、接送与财务全链路管理，支撑数据中心与日常业务协同。
					</p>
				</div>
				<ul class="login-features">
					<li v-for="item in featureItems" :key="item.title" class="login-feature">
						<strong>{{ item.title }}</strong>
						<span>{{ item.desc }}</span>
					</li>
				</ul>
			</section>

			<section class="login-card">
				<div class="login-card__inner">
					<div class="login-card__header">
						<strong>账号登录</strong>
						<span>使用管理员账号进入系统</span>
					</div>
					<el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent>
						<el-form-item label="账号" prop="username">
							<el-input v-model="form.username" size="large" placeholder="请输入账号" clearable />
						</el-form-item>
						<el-form-item label="密码" prop="password">
							<el-input v-model="form.password" size="large" type="password" show-password placeholder="请输入密码" />
						</el-form-item>
						<el-form-item label="验证码" prop="captcha">
							<div class="login-captcha">
								<el-input
									v-model="form.captcha"
									size="large"
									placeholder="请输入验证码"
									clearable
									@keyup.enter="handleLogin"
								/>
								<img
									v-if="captchaUrl"
									:src="captchaUrl"
									alt="验证码"
									class="login-captcha__image"
									@click="refreshCaptcha"
								/>
								<button
									v-else
									type="button"
									class="login-captcha__image login-captcha__image--empty"
									@click="refreshCaptcha"
								>
									点击获取
								</button>
							</div>
						</el-form-item>
						<el-button
							native-type="button"
							type="primary"
							size="large"
							:loading="loading"
							class="login-card__submit"
							@click="handleLogin"
						>
							进入系统
						</el-button>
					</el-form>
				</div>
			</section>
		</div>
	</div>
</template>
