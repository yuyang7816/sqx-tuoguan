export const TEACHER_THEME_STORAGE_KEY = 'teacher_dark_mode';
export const TEACHER_THEME_EVENT = 'teacher-theme-change';

export function isTeacherDarkModeEnabled() {
	return uni.getStorageSync(TEACHER_THEME_STORAGE_KEY) === '1';
}

export function resolveTeacherDarkMode(systemTheme) {
	if (isTeacherDarkModeEnabled()) {
		return true;
	}
	const theme = systemTheme || getSystemTheme();
	return theme === 'dark';
}

export function getSystemTheme() {
	try {
		return uni.getSystemInfoSync().theme || 'light';
	} catch (error) {
		return 'light';
	}
}

export function applyTeacherTheme(systemTheme) {
	const isDark = resolveTeacherDarkMode(systemTheme);
	// #ifdef H5
	try {
		const root = document.documentElement;
		root.classList.toggle('teacher-theme-dark', isDark);
		root.setAttribute('data-teacher-theme', isDark ? 'dark' : 'light');
	} catch (error) {}
	// #endif
	// #ifdef MP-WEIXIN
	try {
		uni.setBackgroundColor({
			backgroundColor: isDark ? '#0f172a' : '#f6f8fc',
			backgroundColorTop: isDark ? '#0f172a' : '#f6f8fc',
			backgroundColorBottom: isDark ? '#0f172a' : '#f6f8fc'
		});
		uni.setTabBarStyle({
			color: isDark ? '#94a3b8' : '#9CA3AF',
			selectedColor: '#FF8C42',
			backgroundColor: isDark ? '#111827' : '#FFFFFF',
			borderStyle: isDark ? 'black' : 'white'
		});
	} catch (error) {}
	// #endif
	uni.$emit(TEACHER_THEME_EVENT, { isDark });
	return isDark;
}

export function saveTeacherDarkMode(enabled) {
	uni.setStorageSync(TEACHER_THEME_STORAGE_KEY, enabled ? '1' : '0');
	return applyTeacherTheme();
}

export function bindTeacherThemeListener(handler) {
	uni.$on(TEACHER_THEME_EVENT, handler);
	return () => uni.$off(TEACHER_THEME_EVENT, handler);
}
