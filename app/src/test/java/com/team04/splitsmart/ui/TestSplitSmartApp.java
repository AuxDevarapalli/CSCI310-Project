package com.team04.splitsmart.ui;

import com.team04.splitsmart.SplitSmartApp;

/**
 * Application used by the Robolectric screen tests: it skips Firebase completely, and each test
 * installs an {@code AppContainer} of in-memory repositories with {@link #setContainer}.
 */
public class TestSplitSmartApp extends SplitSmartApp {
    @Override
    public void onCreate() {
        // Deliberately no super.onCreate(): nothing may talk to Firebase in a JVM test.
    }
}
