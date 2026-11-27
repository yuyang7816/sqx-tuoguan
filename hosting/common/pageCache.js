/**
 * 页面数据短缓存：避免 onLoad+onShow / 切 Tab 反复打同一接口。
 * - force=true（如下拉刷新）跳过 TTL
 * - 同一 key 并发请求会合并，避免首屏双发
 * - runner 返回 false 表示失败，不写入新鲜时间（便于立刻重试）
 */
export function createPageCache(ttlMs = 30000) {
	let lastAt = 0;
	let lastKey = '';
	/** @type {Map<string, Promise<any>>} */
	const inflightMap = new Map();

	const isFresh = (key = 'default') => {
		if (!lastAt || lastKey !== String(key)) {
			return false;
		}
		return Date.now() - lastAt < ttlMs;
	};

	const mark = (key = 'default') => {
		lastAt = Date.now();
		lastKey = String(key);
	};

	const clear = () => {
		lastAt = 0;
		lastKey = '';
		inflightMap.clear();
	};

	/**
	 * @param {object} options
	 * @param {boolean} [options.force]
	 * @param {string} [options.key]
	 * @param {() => Promise<any>} options.runner 返回 false 表示失败不缓存
	 */
	const run = async ({ force = false, key = 'default', runner }) => {
		const cacheKey = String(key);
		if (!force && isFresh(cacheKey)) {
			return { skipped: true };
		}
		const existing = inflightMap.get(cacheKey);
		if (existing && !force) {
			await existing;
			return { skipped: true };
		}
		const task = (async () => {
			const result = await runner();
			if (result !== false) {
				mark(cacheKey);
			}
			return result;
		})();
		inflightMap.set(cacheKey, task);
		try {
			const result = await task;
			return { skipped: false, result };
		} finally {
			if (inflightMap.get(cacheKey) === task) {
				inflightMap.delete(cacheKey);
			}
		}
	};

	return { isFresh, mark, clear, run };
}
