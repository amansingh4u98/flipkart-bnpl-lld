package com.flipkart.bnpl.strategy;

import com.flipkart.bnpl.model.User;

/**
 * Concrete strategy: blacklist after 3 or more defaults.
 * Swap this class to change the policy without touching BNPLService.
 */
public class ThreeDefaultBlacklistStrategy implements BlacklistStrategy {

    private static final int DEFAULT_THRESHOLD = 3;

    @Override
    public boolean shouldBlacklist(User user) {
        return user.getDefaultCount() >= DEFAULT_THRESHOLD;
    }
}
