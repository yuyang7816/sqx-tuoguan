package com.sqx.app.base.verifyCode.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.sqx.app.base.template.service.SmsTemplateService;
import com.sqx.app.base.verifyCode.constans.VerifyCodeConstant;
import com.sqx.app.base.verifyCode.db.service.IVerifyCodeService;
import com.sqx.app.base.verifyCode.domain.entity.VerifyCode;
import com.sqx.app.base.verifyCode.service.VerifyCodeService;
import com.sqx.common.mail.service.IMailService;
import com.sqx.common.redis.utils.ConfigUtil;
import com.sqx.common.redis.utils.RedisUtil;
import com.sqx.common.sms.SmsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 验证码 服务实现类
 *
 * @author sqx
 * @since 2025-04-22 15:31:50
 */
@Service
public class VerifyCodeServiceImpl implements VerifyCodeService {

    @Autowired
    private IVerifyCodeService iVerifyCodeService;
    @Autowired
    private IMailService mailService;
    @Autowired
    private SmsService smsService;
    @Autowired
    private SmsTemplateService smsTemplateService;

    @Override
    public Boolean verify(String phone, String code) {
        // 同一手机号可能残留多条未使用验证码，取最新一条，避免 selectOne 抛 TooManyResultsException
        List<VerifyCode> matched = iVerifyCodeService.list(new LambdaQueryWrapper<VerifyCode>()
                .eq(VerifyCode::getPhone, phone)
                .eq(VerifyCode::getStatus, 1)
                .eq(VerifyCode::getCode, code)
                .and(w -> w.isNull(VerifyCode::getExpireTime).or().ge(VerifyCode::getExpireTime, LocalDateTime.now()))
                .orderByDesc(VerifyCode::getId)
                .last("LIMIT 1"));
        if (matched == null || matched.isEmpty()) {
            return false;
        }
        VerifyCode cacheCode = matched.get(0);
        iVerifyCodeService.update(new VerifyCode(), new LambdaUpdateWrapper<VerifyCode>()
                .eq(VerifyCode::getPhone, phone)
                .eq(VerifyCode::getCode, cacheCode.getCode())
                .eq(VerifyCode::getStatus, 1)
                .set(VerifyCode::getStatus, 2)
        );
        return true;
    }

    @Override
    public VerifyCode sendPhoneCode(String phone, String bizCode) {
        String code = createRandomCode();
        String content = getContent(code, bizCode);
        smsService.sendSms(phone, content);

        // 放入缓存
        if (RedisUtil.hasKey(VerifyCodeConstant.CACHE_KEY + phone)) {
            RedisUtil.deleteObject(VerifyCodeConstant.CACHE_KEY + phone);
        }

        RedisUtil.setCacheObject(VerifyCodeConstant.CACHE_KEY + phone, code, Duration.ofMinutes(10));

        // 使旧未使用验证码失效，避免重复发送后校验异常
        invalidateUnusedCodes(phone);

        // 保存验证码
        VerifyCode verifyCode = new VerifyCode();
        verifyCode.setPhone(phone);
        verifyCode.setCode(code);
        verifyCode.setStatus(1);
        verifyCode.setExpireTime(LocalDateTime.now().plusMinutes(10));
        iVerifyCodeService.save(verifyCode);
        return verifyCode;
    }

    @Override
    public VerifyCode sendMailCode(String email, String bizCode) {
        String subject = ConfigUtil.getConfigValue("sys_server_name");

        String code = createRandomCode();
        String content = getContent(code, bizCode);
        mailService.sendSimpleMail(email, subject, content);

        // 放入缓存
        if (RedisUtil.hasKey(VerifyCodeConstant.CACHE_KEY + email)) {
            RedisUtil.deleteObject(VerifyCodeConstant.CACHE_KEY + email);
        }

        RedisUtil.setCacheObject(VerifyCodeConstant.CACHE_KEY + email, code, Duration.ofMinutes(10));

        invalidateUnusedCodes(email);

        // 保存验证码
        VerifyCode verifyCode = new VerifyCode();
        verifyCode.setPhone(email);
        verifyCode.setCode(code);
        verifyCode.setStatus(1);
        verifyCode.setExpireTime(LocalDateTime.now().plusMinutes(10));
        iVerifyCodeService.save(verifyCode);

        return verifyCode;
    }

    private void invalidateUnusedCodes(String phoneOrEmail) {
        iVerifyCodeService.update(new VerifyCode(), new LambdaUpdateWrapper<VerifyCode>()
                .eq(VerifyCode::getPhone, phoneOrEmail)
                .eq(VerifyCode::getStatus, 1)
                .set(VerifyCode::getStatus, 2));
    }

    /**
     * 根据业务代码获取验证码内容
     *
     * @param bizCode
     * @return
     */
    private String getContent(String code, String bizCode) {
        String serverName = ConfigUtil.getConfigValue("sys_server_name");
        String content;

        String contentTemplate = smsTemplateService.getContentByBizCode(bizCode);
        content = String.format(contentTemplate, serverName, code);

        return content;
    }

    private String createRandomCode() {
        int anInt = ThreadLocalRandom.current().nextInt(100000, 1000000);
        return String.valueOf(anInt);
    }
}
