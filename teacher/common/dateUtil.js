export function toTimestamp(value) {
	if (value == null || value === '') {
		return Date.now();
	}
	if (typeof value === 'number' && Number.isFinite(value)) {
		return value;
	}
	if (value instanceof Date) {
		const time = value.getTime();
		return Number.isFinite(time) ? time : Date.now();
	}
	const text = String(value).trim().replace(/-/g, '/');
	const time = new Date(text).getTime();
	return Number.isFinite(time) ? time : Date.now();
}

export function parseTimestamp(value) {
	if (value == null || value === '') {
		return null;
	}
	if (typeof value === 'number' && Number.isFinite(value)) {
		return value;
	}
	if (value instanceof Date) {
		const time = value.getTime();
		return Number.isFinite(time) ? time : null;
	}
	const text = String(value).trim().replace(/-/g, '/');
	const time = new Date(text).getTime();
	return Number.isFinite(time) ? time : null;
}

export function formatDate(value) {
	const date = new Date(toTimestamp(value));
	if (!Number.isFinite(date.getTime())) {
		return '';
	}
	const year = date.getFullYear();
	const month = String(date.getMonth() + 1).padStart(2, '0');
	const day = String(date.getDate()).padStart(2, '0');
	return `${year}-${month}-${day}`;
}

export function formatDateTime(value) {
	const date = new Date(toTimestamp(value));
	if (!Number.isFinite(date.getTime())) {
		return '';
	}
	const year = date.getFullYear();
	const month = String(date.getMonth() + 1).padStart(2, '0');
	const day = String(date.getDate()).padStart(2, '0');
	const hour = String(date.getHours()).padStart(2, '0');
	const minute = String(date.getMinutes()).padStart(2, '0');
	return `${year}-${month}-${day} ${hour}:${minute}`;
}

export function formatDateTimeSeconds(value) {
	const date = new Date(toTimestamp(value));
	if (!Number.isFinite(date.getTime())) {
		return '';
	}
	const year = date.getFullYear();
	const month = String(date.getMonth() + 1).padStart(2, '0');
	const day = String(date.getDate()).padStart(2, '0');
	const hour = String(date.getHours()).padStart(2, '0');
	const minute = String(date.getMinutes()).padStart(2, '0');
	const second = String(date.getSeconds()).padStart(2, '0');
	return `${year}-${month}-${day} ${hour}:${minute}:${second}`;
}

/**
 * 服务周期统一为 yyyy-MM-dd ~ yyyy-MM-dd。
 */
export function formatServicePeriod(value, endValue) {
	if (endValue != null && endValue !== '') {
		const start = formatDate(value);
		const end = formatDate(endValue);
		if (start && end) {
			return `${start} ~ ${end}`;
		}
		return '';
	}
	if (value == null || value === '') {
		return '';
	}
	const text = String(value).trim();
	const parts = text.split(/\s*[~|]\s*/);
	if (parts.length === 2 && parts[0] && parts[1]) {
		const start = formatDate(parts[0]);
		const end = formatDate(parts[1]);
		if (start && end) {
			return `${start} ~ ${end}`;
		}
	}
	return formatDate(text) || text;
}

/** 套餐周期文案：学期 · 180 天 */
export function formatPackagePeriodLabel(periodLabel, durationDays) {
	const label = periodLabel != null ? String(periodLabel).trim() : '';
	const days = durationDays != null && durationDays !== '' ? Number(durationDays) : null;
	const hasDays = Number.isFinite(days) && days > 0;
	const labelIsDaysOnly = /^\d+天?$/.test(label);
	if (label && hasDays && !labelIsDaysOnly) {
		return `${label} · ${days} 天`;
	}
	if (label && !hasDays) {
		return label;
	}
	if (hasDays) {
		return `${days} 天`;
	}
	return '';
}

export function formatHomeworkDeadline(value) {
	const date = new Date(parseTimestamp(value) || NaN);
	if (!Number.isFinite(date.getTime())) {
		return '-';
	}
	const now = new Date();
	const todayStart = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime();
	const targetStart = new Date(date.getFullYear(), date.getMonth(), date.getDate()).getTime();
	const diffDays = Math.round((targetStart - todayStart) / 86400000);
	const hour = String(date.getHours()).padStart(2, '0');
	const minute = String(date.getMinutes()).padStart(2, '0');
	const timeText = `${hour}:${minute}`;
	if (diffDays === 0) {
		return `今日 ${timeText}`;
	}
	if (diffDays === 1) {
		return `明日 ${timeText}`;
	}
	const weekLabels = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'];
	if (diffDays > 1 && diffDays < 7) {
		return `${weekLabels[date.getDay()]} ${timeText}`;
	}
	return `${date.getMonth() + 1}月${date.getDate()}日 ${timeText}`;
}

export function formatLeaveTimeRange(startTime, endTime) {
	const start = parseTimestamp(startTime);
	const end = parseTimestamp(endTime);
	if (!start || !end) {
		return '';
	}
	const startDate = new Date(start);
	const endDate = new Date(end);
	if (!Number.isFinite(startDate.getTime()) || !Number.isFinite(endDate.getTime())) {
		return '';
	}
	const formatPart = (date) => {
		const month = date.getMonth() + 1;
		const day = date.getDate();
		const hour = String(date.getHours()).padStart(2, '0');
		const minute = String(date.getMinutes()).padStart(2, '0');
		return `${month}月${day}日 ${hour}:${minute}`;
	};
	if (startDate.toDateString() === endDate.toDateString()) {
		const hourStart = String(startDate.getHours()).padStart(2, '0');
		const minuteStart = String(startDate.getMinutes()).padStart(2, '0');
		const hourEnd = String(endDate.getHours()).padStart(2, '0');
		const minuteEnd = String(endDate.getMinutes()).padStart(2, '0');
		return `${startDate.getMonth() + 1}月${startDate.getDate()}日 ${hourStart}:${minuteStart} - ${hourEnd}:${minuteEnd}`;
	}
	return `${formatPart(startDate)} 至 ${formatPart(endDate)}`;
}

/** 按时段返回问候语：早上好 / 中午好 / 下午好 / 晚上好 / 夜深了 */
export function getPeriodGreeting(date = new Date()) {
	const hour = date instanceof Date ? date.getHours() : new Date().getHours();
	if (hour < 5 || hour >= 22) {
		return '夜深了';
	}
	if (hour < 11) {
		return '早上好';
	}
	if (hour < 14) {
		return '中午好';
	}
	if (hour < 18) {
		return '下午好';
	}
	return '晚上好';
}

export function resolvePickerTimestamp(event) {
	if (event == null) {
		return null;
	}
	if (typeof event === 'number' && Number.isFinite(event)) {
		return event;
	}
	const payload = event.detail != null ? (event.detail || event) : event;
	const raw = payload?.value ?? payload;
	if (typeof raw === 'number' && Number.isFinite(raw)) {
		return raw;
	}
	if (Array.isArray(raw)) {
		const [yearText, monthText, dayText] = raw;
		const year = parseInt(String(yearText).replace(/\D/g, ''), 10);
		const month = parseInt(String(monthText).replace(/\D/g, ''), 10);
		const day = parseInt(String(dayText).replace(/\D/g, ''), 10);
		if (Number.isFinite(year) && Number.isFinite(month) && Number.isFinite(day)) {
			return new Date(year, month - 1, day).getTime();
		}
		return null;
	}
	const timestamp = toTimestamp(raw);
	return Number.isFinite(new Date(timestamp).getTime()) ? timestamp : null;
}
