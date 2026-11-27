package com.sqx.app.wallet.wallet.db.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sqx.app.wallet.wallet.domain.entity.UserWallet;

import java.math.BigDecimal;

/**
 * <p>
 * 用户钱包主表 服务类
 * </p>
 *
 * @author 西安托管网络科技有限公司
 * @since 2025-08-13 15:09:58
 */
public interface IUserWalletService extends IService<UserWallet> {

    void incr(Long userId, BigDecimal amount);

    /**
     * 扣减余额，余额不足时返回 false。
     */
    boolean decr(Long userId, BigDecimal amount);
}
