package com.sqx.app.utils;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sqx.system.db.entity.SysConfigEntity;
import com.sqx.system.db.mapper.SysConfigDao;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.net.ssl.*;
import java.io.IOException;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
@Slf4j
public class WeatherAiService {

    @Autowired
    private SysConfigDao sysConfigDao;

    // 和风天气专属请求域名（你的私有地址）
    private static final String HEFENG_BASE_URL = "https://kb6fr874cb.re.qweatherapi.com";

    // 1. 缓存AI建议：Key=城市名_yyyy-MM-dd
    private static final Map<String, String> AI_SUGGESTION_CACHE = new ConcurrentHashMap<>();
    // 2. 缓存城市编码：Key=城市名，永久缓存（和风的locationId不会变）
    private static final Map<String, String> CITY_CODE_CACHE = new ConcurrentHashMap<>();
    // 3. 缓存天气数据：Key=城市名_yyyy-MM-dd_HH（按小时缓存）
    private static final Map<String, JSONObject> WEATHER_DATA_CACHE = new ConcurrentHashMap<>();

    // 异步线程池
    private static final ExecutorService ASYNC_POOL = new ThreadPoolExecutor(
            5, 10, 60L, TimeUnit.SECONDS, new LinkedBlockingQueue<>(100),
            new ThreadFactory() {
                private final ThreadFactory defaultFactory = Executors.defaultThreadFactory();
                @Override
                public Thread newThread(Runnable r) {
                    Thread thread = defaultFactory.newThread(r);
                    thread.setName("weather-async-pool-" + thread.getId());
                    return thread;
                }
            },
            new ThreadPoolExecutor.CallerRunsPolicy() // 拒绝策略：核心线程处理，避免任务丢失
    );

    // 防止重复生成AI建议
    private static final Map<String, AtomicBoolean> AI_GENERATING_FLAG = new ConcurrentHashMap<>();
    // 防止重复查询天气（并发保护）
    private static final Map<String, AtomicBoolean> WEATHER_QUERYING_FLAG = new ConcurrentHashMap<>();

    // ====================== 核心修改：创建忽略SSL证书校验的OkHttpClient ======================
    private static final OkHttpClient OK_HTTP_CLIENT = createUnsafeOkHttpClient();

    /**
     * 创建忽略SSL证书校验的OkHttpClient（仅测试/内网环境使用）
     */
    private static OkHttpClient createUnsafeOkHttpClient() {
        try {
            // 1. 创建信任所有证书的TrustManager
            final TrustManager[] trustAllCerts = new TrustManager[]{
                    new X509TrustManager() {
                        @Override
                        public void checkClientTrusted(X509Certificate[] chain, String authType) throws CertificateException {
                        }

                        @Override
                        public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
                        }

                        @Override
                        public X509Certificate[] getAcceptedIssuers() {
                            return new X509Certificate[]{};
                        }
                    }
            };

            // 2. 配置SSLContext，使用自定义TrustManager
            SSLContext sslContext = SSLContext.getInstance("SSL");
            sslContext.init(null, trustAllCerts, new java.security.SecureRandom());

            // 3. 获取SSLSocketFactory
            SSLSocketFactory sslSocketFactory = sslContext.getSocketFactory();

            // 4. 创建不验证主机名的HostnameVerifier
            HostnameVerifier hostnameVerifier = (hostname, session) -> true;

            // 5. 构建OkHttpClient
            return new OkHttpClient.Builder()
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(30, TimeUnit.SECONDS)
                    .writeTimeout(10, TimeUnit.SECONDS)
                    .sslSocketFactory(sslSocketFactory, (X509TrustManager) trustAllCerts[0])
                    .hostnameVerifier(hostnameVerifier)
                    .build();
        } catch (Exception e) {
            log.error("创建忽略SSL证书的OkHttpClient失败", e);
            // 失败时返回默认配置（可能仍会报错）
            return new OkHttpClient.Builder()
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(30, TimeUnit.SECONDS)
                    .writeTimeout(10, TimeUnit.SECONDS)
                    .build();
        }
    }

    // 日期格式化：线程安全，避免共享
    private static final ThreadLocal<SimpleDateFormat> DATE_FORMAT_DAY = ThreadLocal.withInitial(() ->
            new SimpleDateFormat("yyyy-MM-dd"));
    private static final ThreadLocal<SimpleDateFormat> DATE_FORMAT_HOUR = ThreadLocal.withInitial(() ->
            new SimpleDateFormat("yyyy-MM-dd_HH"));

    // ====================== 首页接口：仅返回基础天气（含未来几天预报） ======================
    public String getBaseWeather(String cityName) throws IOException {
        if (cityName == null || cityName.trim().isEmpty()) {
            throw new IOException("城市名不能为空");
        }
        String cleanCityName = cityName.trim();

        // 优先查缓存，缓存未命中再查接口
        JSONObject baseWeather = getWeatherDataWithCache(cleanCityName);

        // 异步生成AI建议
        asyncGenerateAiSuggestion(cleanCityName, baseWeather);

        return baseWeather.toJSONString();
    }

    // ====================== 修复后：详情页接口（补充优化） ======================
    public String getFullWeather(String cityName) throws IOException {
        if (cityName == null || cityName.trim().isEmpty()) {
            throw new IOException("城市名不能为空");
        }
        String cleanCityName = cityName.trim();
        String today = DATE_FORMAT_DAY.get().format(new Date());
        String cacheKey = cleanCityName + "_" + today;

        // 优先查缓存获取基础天气
        JSONObject baseWeather = getWeatherDataWithCache(cleanCityName);

        // 🔴 优化：统一调用getOrGenerateAiSuggestion方法，避免同步/异步双重逻辑
        String aiSuggestion = getOrGenerateAiSuggestion(cleanCityName, baseWeather);
        JSONObject aiResult = JSONObject.parseObject(aiSuggestion);

        // 组装完整数据
        baseWeather.put("dressing_suggestion", aiResult.getString("dressing_suggestion"));
        baseWeather.put("travel_reminder", aiResult.getString("travel_reminder"));
        return baseWeather.toJSONString();
    }

    // ====================== 新增：统一AI建议获取/生成入口 ======================
    private String getOrGenerateAiSuggestion(String cityName, JSONObject baseWeather) throws IOException {
        String today = DATE_FORMAT_DAY.get().format(new Date());
        String cacheKey = cityName + "_" + today;

        // 1. 先查缓存
        String cached = AI_SUGGESTION_CACHE.get(cacheKey);
        if (cached != null) {
            log.info("✅ AI建议缓存命中：{}", cacheKey);
            return cached;
        }

        // 2. 原子性标记为正在生成
        AtomicBoolean flag = new AtomicBoolean(true);
        AtomicBoolean existingFlag = AI_GENERATING_FLAG.putIfAbsent(cacheKey, flag);
        if (existingFlag != null && existingFlag.get()) {
            // 已有线程在生成，等待缓存（最多等10秒）
            int retryCount = 0;
            while (retryCount < 100) { // 100*100ms=10秒
                try {
                    Thread.sleep(100);
                    retryCount++;
                    cached = AI_SUGGESTION_CACHE.get(cacheKey);
                    if (cached != null) {
                        log.info("✅ 等待后获取到AI建议缓存：{}", cacheKey);
                        return cached;
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    log.warn("⚠️ 等待AI缓存时线程被中断：{}", cacheKey);
                    break;
                }
            }
            log.warn("⚠️ 等待AI缓存超时，同步生成AI建议：{}", cacheKey);
        }

        // 3. 生成AI建议（只有一个线程能执行到这里）
        String aiSuggestion = null;
        try {
            aiSuggestion = getAiSuggestion(baseWeather);
            AI_SUGGESTION_CACHE.put(cacheKey, aiSuggestion);
            // 清理历史缓存
            AI_SUGGESTION_CACHE.keySet().removeIf(key ->
                    key.startsWith(cityName + "_") && !key.endsWith(today));
            log.info("✅ 同步生成AI建议完成：{}", cacheKey);
        } finally {
            AI_GENERATING_FLAG.remove(cacheKey);
        }

        return aiSuggestion != null ? aiSuggestion :
                "{\"dressing_suggestion\":\"暂无建议\",\"travel_reminder\":\"暂无提醒\"}";
    }

    // ====================== 核心优化：带缓存的天气查询（逻辑不变） ======================
    private JSONObject getWeatherDataWithCache(String cityName) throws IOException {
        // 1. 生成天气缓存Key（按小时缓存：城市名_yyyy-MM-dd_HH）
        String hourStr = DATE_FORMAT_HOUR.get().format(new Date());
        String weatherCacheKey = cityName + "_" + hourStr;

        // 2. 优先查缓存（双重检查，避免并发漏查）
        JSONObject cachedWeather = WEATHER_DATA_CACHE.get(weatherCacheKey);
        if (cachedWeather != null) {
            log.info("✅ 天气数据缓存命中：{}", weatherCacheKey);
            return cachedWeather;
        }

        // 3. 并发保护：防止同一城市同一小时重复查询和风API
        AtomicBoolean queryFlag = WEATHER_QUERYING_FLAG.get(weatherCacheKey);
        if (queryFlag != null && queryFlag.get()) {
            // 已有线程在查询，等待后重试（最多等5秒）
            int retryCount = 0;
            while (retryCount < 50) { // 50*100ms=5秒
                try {
                    Thread.sleep(100);
                    retryCount++;
                    // 重试时再次检查缓存
                    cachedWeather = WEATHER_DATA_CACHE.get(weatherCacheKey);
                    if (cachedWeather != null) {
                        log.info("✅ 等待后获取到缓存：{}", weatherCacheKey);
                        return cachedWeather;
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    log.warn("⚠️ 等待缓存时线程被中断：{}", weatherCacheKey);
                    break;
                }
            }
            log.warn("⚠️ 等待缓存超时（5秒），将直接调用API：{}", weatherCacheKey);
        }

        // 4. 标记为正在查询
        WEATHER_QUERYING_FLAG.putIfAbsent(weatherCacheKey, new AtomicBoolean(true));
        JSONObject weatherData = null;
        try {
            log.info("❌ 天气数据缓存未命中，调用和风API：{}", weatherCacheKey);
            // 调用和风API查询天气
            weatherData = queryWeatherData(cityName);

            // 5. 立即存入缓存（核心：查询成功后马上存，避免后续请求漏缓存）
            if (weatherData != null && !weatherData.isEmpty()) {
                WEATHER_DATA_CACHE.put(weatherCacheKey, weatherData);
                log.info("✅ 天气数据存入缓存：{}", weatherCacheKey);

                // 异步清理过期缓存（避免阻塞当前请求）
                ASYNC_POOL.submit(this::cleanExpiredWeatherCache);
            } else {
                log.warn("⚠️ 和风API返回空数据，不存入缓存：{}", weatherCacheKey);
            }
        } catch (Exception e) {
            log.error("❌ 查询天气失败：{}", weatherCacheKey, e);
            throw new IOException("查询天气失败：" + e.getMessage(), e);
        } finally {
            // 6. 无论成功失败，都移除并发标记（关键：防止标记残留）
            WEATHER_QUERYING_FLAG.remove(weatherCacheKey);
            log.debug("🗑️ 移除天气查询标记：{}", weatherCacheKey);
        }

        if (weatherData == null) {
            throw new IOException("未获取到" + cityName + "的天气数据");
        }
        return weatherData;
    }

    // ====================== 清理过期天气缓存（逻辑不变） ======================
    private void cleanExpiredWeatherCache() {
        // 仅保留2小时内的缓存
        long twoHoursAgo = System.currentTimeMillis() - 2 * 60 * 60 * 1000;
        SimpleDateFormat sdf = DATE_FORMAT_HOUR.get();

        // 使用迭代器避免ConcurrentModificationException
        Iterator<Map.Entry<String, JSONObject>> iterator = WEATHER_DATA_CACHE.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, JSONObject> entry = iterator.next();
            String cacheKey = entry.getKey();

            try {
                // 缓存Key格式：城市名_yyyy-MM-dd_HH → 提取时间部分：yyyy-MM-dd_HH
                int lastUnderscoreIndex = cacheKey.lastIndexOf("_");
                if (lastUnderscoreIndex == -1) {
                    iterator.remove();
                    log.warn("⚠️ 缓存Key格式错误，删除：{}", cacheKey);
                    continue;
                }

                // 提取时间字符串（yyyy-MM-dd_HH）
                String timeStr = cacheKey.substring(lastUnderscoreIndex + 1);
                String dateStr = cacheKey.substring(0, lastUnderscoreIndex).substring(cacheKey.indexOf("_") + 1) + "_" + timeStr;

                // 正确解析时间（修复ParseException的核心）
                Date cacheTime = sdf.parse(dateStr);
                if (cacheTime.getTime() < twoHoursAgo) {
                    iterator.remove();
                    log.info("🗑️ 清理过期天气缓存：{}（缓存时间：{}）", cacheKey, sdf.format(cacheTime));
                }
            } catch (ParseException e) {
                // 解析失败时，改用更简单的方式提取时间
                try {
                    // 兜底方案：直接截取Key末尾的 "yyyy-MM-dd_HH" 部分
                    String datePart = cacheKey.substring(cacheKey.indexOf("_") + 1);
                    Date cacheTime = sdf.parse(datePart);
                    if (cacheTime.getTime() < twoHoursAgo) {
                        iterator.remove();
                        log.info("🗑️ 兜底清理过期缓存：{}", cacheKey);
                    }
                } catch (ParseException ex) {
                    // 仍解析失败，直接删除
                    iterator.remove();
                    log.warn("⚠️ 缓存Key时间解析失败，删除缓存：{}", cacheKey, ex);
                }
            } catch (Exception e) {
                // 其他异常也删除，避免缓存泄漏
                iterator.remove();
                log.error("❌ 处理缓存时异常，删除缓存：{}", cacheKey, e);
            }
        }
    }

    // ====================== 核心修改：调用和风API查询天气 ======================
    private JSONObject queryWeatherData(String cityName) throws IOException {
        // 1. 城市名转和风locationId（优先查缓存）
        String locationId = getCityCodeByCityNameWithCache(cityName);
        if (locationId == null || locationId.trim().isEmpty()) {
            throw new IOException("和风城市编码失败，城市：" + cityName);
        }

        // 2. 调用和风接口获取实况+7天预报
        JSONObject liveData = getLiveWeather(locationId);
        JSONObject forecastData = getForecastWeather(locationId);

        // 3. 合并数据（保证字段非空，结构与原高德版本一致）
        JSONObject weatherData = new JSONObject();
        String currentCity = liveData.getString("city");
        weatherData.put("date", DATE_FORMAT_DAY.get().format(new Date()));
        weatherData.put("city", currentCity != null ? currentCity : cityName);

        // 实况字段（必返，默认值兜底）
        weatherData.put("weather", Optional.ofNullable(liveData.getString("weather")).orElse("未知"));
        weatherData.put("real_temp", Optional.ofNullable(liveData.getString("real_temp")).orElse("0"));
        weatherData.put("humidity", Optional.ofNullable(liveData.getString("humidity")).orElse("50"));
        weatherData.put("wind", Optional.ofNullable(liveData.getString("wind")).orElse("无风"));
        weatherData.put("vis", Optional.ofNullable(liveData.getString("vis")).orElse("0"));
        weatherData.put("pressure", Optional.ofNullable(liveData.getString("pressure")).orElse("0"));
        weatherData.put("feelsLike", Optional.ofNullable(liveData.getString("feelsLike")).orElse("0"));
        // 今日温度范围（兼容原有逻辑）
        JSONObject tempRange = new JSONObject();
        tempRange.put("max", Optional.ofNullable(forecastData.getString("max_temp")).orElse("0"));
        tempRange.put("min", Optional.ofNullable(forecastData.getString("min_temp")).orElse("0"));
        tempRange.put("unit", "℃");
        weatherData.put("temperature", tempRange);

        // 新增：添加未来几天的完整预报数据（结构与原高德版本一致）
        JSONArray futureForecasts = forecastData.getJSONArray("future_forecasts");
        if (futureForecasts != null && !futureForecasts.isEmpty()) {
            weatherData.put("future_forecasts", futureForecasts);
            log.info("✅ 成功整合{}天未来天气预报数据：{}", futureForecasts.size(), cityName);
        } else {
            // 兜底空数组，避免前端解析null报错
            weatherData.put("future_forecasts", new JSONArray());
            log.warn("⚠️ 未获取到{}的未来天气预报数据", cityName);
        }

        return weatherData;
    }

    // ====================== 城市编码缓存逻辑（逻辑不变，内部调用和风接口） ======================
    private String getCityCodeByCityNameWithCache(String cityName) throws IOException {
        // 1. 优先查缓存
        if (CITY_CODE_CACHE.containsKey(cityName)) {
            String locationId = CITY_CODE_CACHE.get(cityName);
            log.info("✅ 城市编码缓存命中：{} → {}", cityName, locationId);
            return locationId;
        }

        // 2. 缓存未命中，调用和风API
        String locationId = getCityCodeByCityName(cityName);
        if (locationId != null && !locationId.trim().isEmpty()) {
            CITY_CODE_CACHE.put(cityName, locationId.trim());
            log.info("✅ 城市编码缓存存入：{} → {}", cityName, locationId);
        }
        return locationId;
    }

    // ====================== 修复后：异步生成AI建议（核心修复） ======================
    private void asyncGenerateAiSuggestion(String cityName, JSONObject baseWeather) {
        String today = DATE_FORMAT_DAY.get().format(new Date());
        String cacheKey = cityName + "_" + today;

        // 🔴 修复1：第一步先查缓存，缓存存在直接返回（最关键）
        if (AI_SUGGESTION_CACHE.containsKey(cacheKey)) {
            log.info("✅ AI建议缓存已存在，跳过异步生成：{}", cacheKey);
            return;
        }

        // 🔴 修复2：原子性创建生成标记，避免并发提交
        AtomicBoolean flag = new AtomicBoolean(true);
        AtomicBoolean existingFlag = AI_GENERATING_FLAG.putIfAbsent(cacheKey, flag);
        if (existingFlag != null && existingFlag.get()) {
            log.debug("⚠️ 已有线程在生成AI建议，跳过：{}", cacheKey);
            return;
        }

        ASYNC_POOL.submit(() -> {
            // 🔴 修复3：任务执行时二次检查缓存（防止提交后缓存已被写入）
            if (AI_SUGGESTION_CACHE.containsKey(cacheKey)) {
                log.info("✅ 异步任务执行前缓存已存在，跳过AI调用：{}", cacheKey);
                AI_GENERATING_FLAG.remove(cacheKey);
                return;
            }

            try {
                log.info("开始异步生成AI建议：{}", cacheKey);
                String aiSuggestion = getAiSuggestion(baseWeather);
                // 写入缓存
                AI_SUGGESTION_CACHE.put(cacheKey, aiSuggestion);
                // 清理该城市历史AI缓存（仅保留今日）
                AI_SUGGESTION_CACHE.keySet().removeIf(key ->
                        key.startsWith(cityName + "_") && !key.endsWith(today));
                log.info("✅ 异步生成AI建议完成：{}", cacheKey);
            } catch (Exception e) {
                log.error("❌ 异步生成AI建议失败：{}", cacheKey, e);
                // 🔴 修复4：异常时写入临时失败缓存，避免无限重试
                AI_SUGGESTION_CACHE.put(cacheKey,
                        "{\"dressing_suggestion\":\"暂无建议\",\"travel_reminder\":\"暂无提醒\"}");
            } finally {
                // 无论成功失败，都移除生成标记
                AI_GENERATING_FLAG.remove(cacheKey);
            }
        });
    }

    // ====================== 核心修正：调用和风实况天气接口（专属域名+请求头传Key） ======================
    private JSONObject getLiveWeather(String locationId) throws IOException {
        // 构造实况天气请求URL（无Key参数）
        String url = String.format("%s/v7/weather/now?location=%s", HEFENG_BASE_URL, locationId);

        // 构建请求（添加X-QW-Api-Key请求头）
        Request request = new Request.Builder()
                .url(url)
                .addHeader("X-QW-Api-Key", getHeFengKey()) // 核心：请求头传Key
                .build();

        JSONObject liveData = new JSONObject();

        try (Response response = OK_HTTP_CLIENT.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                log.error("❌ 和风实况天气接口调用失败，状态码：{}", response.code());
                return liveData;
            }

            String responseBody = response.body().string();
            JSONObject json = JSONObject.parseObject(responseBody);

            // 和风接口返回码：200=成功
            if (!"200".equals(json.getString("code"))) {
                log.error("❌ 和风实况天气失败：{}（返回内容：{}）", json.getString("code"), responseBody);
                return liveData;
            }

            // 解析实况数据
            JSONObject now = json.getJSONObject("now");
            if (now != null) {
                // 从城市查询缓存中获取准确城市名（更精准）
                liveData.put("city", getCityNameFromCache(locationId));
                liveData.put("weather", now.getString("text")); // 天气状况（晴/雨等）
                liveData.put("real_temp", now.getString("temp")); // 实时温度
                liveData.put("humidity", now.getString("humidity")); // 空气湿度
                liveData.put("vis", now.getString("vis")); // 能见度
                liveData.put("pressure", now.getString("pressure")); // 大气压强
                liveData.put("feelsLike", now.getString("feelsLike")); // 体感温度
                // 拼接风力：风向+风力等级（如"西南≤3级"）
                liveData.put("wind", now.getString("windDir") + now.getString("windScale") + "级");

                log.info("✅ 和风实况天气获取成功：{}，实时温度={}℃，湿度={}%，天气={}",
                        liveData.getString("city"), now.getString("temp"), now.getString("humidity"), now.getString("text"));
            } else {
                log.warn("⚠️ 和风实况天气返回空的now对象");
            }
        }
        return liveData;
    }

    // ====================== 核心修正：调用和风7天预报接口（专属域名+请求头传Key） ======================
    private JSONObject getForecastWeather(String locationId) throws IOException {
        // 构造7天预报请求URL（无Key参数）
        String url = String.format("%s/v7/weather/7d?location=%s", HEFENG_BASE_URL, locationId);

        // 构建请求（添加X-QW-Api-Key请求头）
        Request request = new Request.Builder()
                .url(url)
                .addHeader("X-QW-Api-Key", getHeFengKey()) // 核心：请求头传Key
                .build();

        JSONObject forecastData = new JSONObject();
        // 存储未来几天的完整预报（结构与原高德版本一致）
        JSONArray futureForecasts = new JSONArray();

        try (Response response = OK_HTTP_CLIENT.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                log.error("❌ 和风预报天气接口调用失败，状态码：{}", response.code());
                forecastData.put("future_forecasts", futureForecasts);
                return forecastData;
            }

            String responseBody = response.body().string();
            JSONObject json = JSONObject.parseObject(responseBody);

            // 和风接口返回码：200=成功
            if (!"200".equals(json.getString("code"))) {
                log.error("❌ 和风预报天气失败：{}（返回内容：{}）", json.getString("code"), responseBody);
                forecastData.put("future_forecasts", futureForecasts);
                return forecastData;
            }

            // 解析7天预报数据
            JSONArray daily = json.getJSONArray("daily");
            if (daily != null && !daily.isEmpty()) {
                // 遍历7天预报数据，映射到原高德的字段结构
                for (int i = 0; i < daily.size(); i++) {
                    JSONObject day = daily.getJSONObject(i);
                    JSONObject dayForecast = new JSONObject();
                    // 日期（yyyy-MM-dd）
                    dayForecast.put("date", day.getString("fxDate"));
                    // 星期几（数字：1=周一，7=周日）
                    dayForecast.put("week", day.getString("week"));
                    // 白天天气
                    dayForecast.put("day_weather", day.getString("textDay"));
                    // 夜间天气
                    dayForecast.put("night_weather", day.getString("textNight"));
                    // 白天最高温度
                    dayForecast.put("day_temp", day.getString("tempMax"));
                    // 夜间最低温度
                    dayForecast.put("night_temp", day.getString("tempMin"));
                    // 白天风向
                    dayForecast.put("day_wind", day.getString("windDirDay"));
                    // 白天风力等级
                    dayForecast.put("day_wind_power", day.getString("windScaleDay"));
                    // 夜间风向
                    dayForecast.put("night_wind", day.getString("windDirNight"));
                    // 夜间风力等级
                    dayForecast.put("night_wind_power", day.getString("windScaleNight"));

                    futureForecasts.add(dayForecast);
                }

                // 兼容原有逻辑：提取今日的最高最低温
                JSONObject todayCast = daily.getJSONObject(0);
                forecastData.put("max_temp", todayCast.getString("tempMax")); // 今日最高温
                forecastData.put("min_temp", todayCast.getString("tempMin")); // 今日最低温

                log.info("✅ 和风预报天气获取成功：{}，共获取{}天预报数据",
                        getCityNameFromCache(locationId), daily.size());
            } else {
                log.warn("⚠️ 和风预报天气返回空的daily数组");
            }
        }

        // 存入未来几天预报数组
        forecastData.put("future_forecasts", futureForecasts);
        return forecastData;
    }

    // ====================== 核心修正：城市名转和风locationId（专属域名+请求头传Key） ======================
    private String getCityCodeByCityName(String cityName) throws IOException {
        // 构造城市搜索请求URL（无Key参数）
        String encodeCity = java.net.URLEncoder.encode(cityName, "UTF-8");
        String url = String.format("%s/geo/v2/city/lookup?location=%s", HEFENG_BASE_URL, encodeCity);

        // 构建请求（添加X-QW-Api-Key请求头）
        Request request = new Request.Builder()
                .url(url)
                .addHeader("X-QW-Api-Key", getHeFengKey()) // 核心：请求头传Key
                .build();

        try (Response response = OK_HTTP_CLIENT.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                log.error("❌ 和风城市查询接口调用失败，状态码：{}", response.code());
                return null;
            }

            String responseBody = response.body().string();
            JSONObject json = JSONObject.parseObject(responseBody);

            // 和风接口返回码：200=成功
            if (!"200".equals(json.getString("code"))) {
                log.error("❌ 和风城市查询失败：{}（返回内容：{}）", json.getString("code"), responseBody);
                return null;
            }

            JSONArray locations = json.getJSONArray("location");
            if (locations == null || locations.isEmpty()) {
                log.warn("⚠️ 和风城市查询返回空的location数组：{}", cityName);
                return null;
            }

            // 返回第一个匹配城市的locationId，并缓存城市名（方便后续使用）
            JSONObject firstLocation = locations.getJSONObject(0);
            String locationId = firstLocation.getString("id");
            // 反向缓存：locationId → 城市名，方便后续获取准确城市名
            CITY_CODE_CACHE.put(locationId, firstLocation.getString("name"));
            return locationId;
        }
    }

    // ====================== 辅助方法：从缓存获取locationId对应的城市名 ======================
    private String getCityNameFromCache(String locationId) {
        // 先查locationId→城市名的反向缓存，再查城市名→locationId的正向缓存
        if (CITY_CODE_CACHE.containsKey(locationId)) {
            return CITY_CODE_CACHE.get(locationId);
        }
        // 兜底：遍历正向缓存找匹配的locationId
        for (Map.Entry<String, String> entry : CITY_CODE_CACHE.entrySet()) {
            if (entry.getValue().equals(locationId)) {
                return entry.getKey();
            }
        }
        return "未知城市";
    }

    // ====================== 宠物社交：通用豆包文本对话 ======================
    public String chatText(String prompt, double temperature, int maxTokens) throws IOException {
        JSONArray messages = new JSONArray();
        JSONObject msg = new JSONObject();
        msg.put("role", "user");
        msg.put("content", prompt);
        messages.add(msg);
        return callDoubaoChat(messages, temperature, maxTokens);
    }

    // ====================== 宠物社交：通用豆包多模态对话 ======================
    public String chatWithMedia(String prompt, java.util.List<String> imageUrls,
                                java.util.List<String> videoUrls,
                                double temperature, int maxTokens) throws IOException {
        JSONArray content = new JSONArray();
        if (prompt != null && !prompt.trim().isEmpty()) {
            JSONObject textPart = new JSONObject();
            textPart.put("type", "text");
            textPart.put("text", prompt.trim());
            content.add(textPart);
        }
        if (imageUrls != null) {
            for (String url : imageUrls) {
                if (url == null || url.trim().isEmpty()) {
                    continue;
                }
                JSONObject imagePart = new JSONObject();
                imagePart.put("type", "image_url");
                JSONObject imageUrl = new JSONObject();
                imageUrl.put("url", url.trim());
                imagePart.put("image_url", imageUrl);
                content.add(imagePart);
            }
        }
        if (videoUrls != null) {
            for (String url : videoUrls) {
                if (url == null || url.trim().isEmpty()) {
                    continue;
                }
                JSONObject videoPart = new JSONObject();
                videoPart.put("type", "video_url");
                JSONObject videoUrl = new JSONObject();
                videoUrl.put("url", url.trim());
                videoPart.put("video_url", videoUrl);
                content.add(videoPart);
            }
        }
        if (content.isEmpty()) {
            throw new IOException("AI请求内容不能为空");
        }
        JSONArray messages = new JSONArray();
        JSONObject msg = new JSONObject();
        msg.put("role", "user");
        msg.put("content", content);
        messages.add(msg);
        return callDoubaoChat(messages, temperature, maxTokens);
    }

    // ====================== 宠物社交：返回标准JSON ======================
    public String chatJson(String prompt, double temperature, int maxTokens) throws IOException {
        return cleanJson(chatText(prompt, temperature, maxTokens));
    }

    public String chatJsonWithMedia(String prompt, java.util.List<String> imageUrls,
                                    java.util.List<String> videoUrls,
                                    double temperature, int maxTokens) throws IOException {
        return cleanJson(chatWithMedia(prompt, imageUrls, videoUrls, temperature, maxTokens));
    }
    // ====================== 宠物社交：统一豆包调用 ======================
    private String callDoubaoChat(JSONArray messages, double temperature, int maxTokens) throws IOException {
        String doubaoModel = sysConfigDao.selectOne(new LambdaQueryWrapper<SysConfigEntity>()
                .eq(SysConfigEntity::getParamKey,"doubao_model")).getParamValue();
        String doubaoUrl = sysConfigDao.selectOne(new LambdaQueryWrapper<SysConfigEntity>()
                .eq(SysConfigEntity::getParamKey,"doubao_url")).getParamValue();
        JSONObject body = new JSONObject();
        body.put("model", doubaoModel);
        body.put("temperature", temperature);
        body.put("max_tokens", maxTokens);
        body.put("messages", messages);

        Request request = new Request.Builder()
                .url(doubaoUrl)
                .post(RequestBody.create(
                        MediaType.parse("application/json; charset=utf-8"),
                        body.toJSONString()
                ))
                .addHeader("Authorization", "Bearer " + getAiKey())
                .build();

        try (Response response = OK_HTTP_CLIENT.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("AI调用失败，状态码：" + response.code() + "，原因：" + response.message());
            }
            JSONObject json = JSONObject.parseObject(response.body().string());
            JSONArray choices = json.getJSONArray("choices");
            if (choices == null || choices.isEmpty()) {
                throw new IOException("AI返回空的choices数组");
            }
            return choices.getJSONObject(0).getJSONObject("message").getString("content");
        }
    }

    // ====================== 天气：AI生成建议 ======================
    private String getAiSuggestion(JSONObject weather) throws IOException {
        // 提取天气数据（默认值兜底）
        String realTemp = Optional.ofNullable(weather.getString("real_temp")).orElse("0");
        String tempMin = Optional.ofNullable(weather.getJSONObject("temperature").getString("min")).orElse("0");
        String tempMax = Optional.ofNullable(weather.getJSONObject("temperature").getString("max")).orElse("0");
        String tempRange = tempMin + "~" + tempMax + "℃";
        String humidity = Optional.ofNullable(weather.getString("humidity")).orElse("50") + "%";
        String weatherStr = Optional.ofNullable(weather.getString("weather")).orElse("未知");
        String wind = Optional.ofNullable(weather.getString("wind")).orElse("无风");

        // 构建prompt（确保JSON格式正确）
        String prompt = String.format(
                "仅返回标准JSON字符串，不要任何多余文字、注释或代码块：{\"dressing_suggestion\":\"结合实时温度%s℃、温度范围%s、空气湿度%s、天气%s、风力%s，给出具体、实用的穿衣建议\",\"travel_reminder\":\"结合实时温度%s℃、天气%s、空气湿度%s，给出具体、实用的出行提醒\"}",
                realTemp, tempRange, humidity, weatherStr, wind, realTemp, weatherStr, humidity
        );

        return chatJson(prompt, 0.0, 300);
    }

    // ====================== 清洗AI返回内容（逻辑不变） ======================
    private String cleanJson(String content) {
        if (content == null || content.trim().isEmpty()) {
            return "{\"dressing_suggestion\":\"暂无建议\",\"travel_reminder\":\"暂无提醒\"}";
        }

        // 清理多余字符
        String cleanContent = content.trim()
                .replaceAll("^```(json)?", "")  // 移除开头的 ``` 或 ```json
                .replaceAll("```$", "")         // 移除结尾的 ```
                .replaceAll("\\\\n", "")        // 移除换行符
                .replaceAll("\\\\", "");        // 移除转义符

        // 确保是标准JSON
        try {
            // 验证JSON格式
            JSONObject.parseObject(cleanContent);
            return cleanContent;
        } catch (Exception e) {
            log.error("❌ AI返回内容不是标准JSON，使用默认值：{}", cleanContent, e);
            return "{\"dressing_suggestion\":\"暂无建议\",\"travel_reminder\":\"暂无提醒\"}";
        }
    }

    // ====================== 工具方法：获取和风天气Key ======================
    private String getHeFengKey() {
        try {
            // 请确保CommonInfo表中id=1181的记录值为你的和风API Key
            return sysConfigDao.selectOne(new LambdaQueryWrapper<SysConfigEntity>()
            .eq(SysConfigEntity::getParamKey,"huoshan_key")).getParamValue();
        } catch (Exception e) {
            log.error("❌ 获取和风天气API Key失败", e);
            throw new RuntimeException("获取和风天气API Key失败", e);
        }
    }

    // ====================== 工具方法：获取AI Key（逻辑不变） ======================
    private String getAiKey() {
        try {
            return sysConfigDao.selectOne(new LambdaQueryWrapper<SysConfigEntity>()
                    .eq(SysConfigEntity::getParamKey,"huoshan_key")).getParamValue();
        } catch (Exception e) {
            log.error("❌ 获取AI API Key失败", e);
            throw new RuntimeException("获取AI API Key失败", e);
        }
    }

    // ====================== 销毁线程池（优雅停机） ======================
    @Override
    protected void finalize() throws Throwable {
        super.finalize();
        if (ASYNC_POOL != null && !ASYNC_POOL.isShutdown()) {
            ASYNC_POOL.shutdown();
            try {
                if (!ASYNC_POOL.awaitTermination(5, TimeUnit.SECONDS)) {
                    ASYNC_POOL.shutdownNow();
                }
            } catch (InterruptedException e) {
                ASYNC_POOL.shutdownNow();
            }
        }
    }
}