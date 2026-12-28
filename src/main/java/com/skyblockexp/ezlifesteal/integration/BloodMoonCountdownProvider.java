package com.skyblockexp.ezlifesteal.integration;

import com.skyblockexp.ezlifesteal.config.BloodMoonCountdownSettings;

/**
 * Abstraction over an external countdown plugin for Blood Moon timers.
 */
public interface BloodMoonCountdownProvider {

    /**
     * Replaces any timer with this name and starts a new one.
     *
     * @return whether the timer is now running
     */
    boolean start(String name, long seconds, String message, BloodMoonCountdownSettings.Display display);

    void cancel(String name);
}
