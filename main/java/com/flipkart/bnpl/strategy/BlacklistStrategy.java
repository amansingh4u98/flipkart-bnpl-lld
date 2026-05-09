package com.flipkart.bnpl.strategy;

import com.flipkart.bnpl.model.User;

/**
 * Strategy pattern: allows different blacklisting policies
 * without changing the core service logic.
 *
 * This is a key extensibility point — interviewers often ask
 * "what if the blacklist rule changes from 3 defaults to 5?"
 * Answer: just swap the strategy implementation.
 */
public interface BlacklistStrategy {
    boolean shouldBlacklist(User user);
}
