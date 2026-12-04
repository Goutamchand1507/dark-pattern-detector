package com.darkpattern.core;

import com.darkpattern.model.PageObservation;
import com.darkpattern.model.Snapshot;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Watches one page like a careful shopper:
 *   1. open it and take a snapshot,
 *   2. wait a few seconds and take another (do timers move? do numbers change?),
 *   3. reload twice and snapshot again (does the timer restart? does a pop-up come back?).
 */
public final class PageScanner {

    private final WebDriver driver;
    private final int waitSeconds;

    public PageScanner(WebDriver driver, int waitSeconds) {
        this.driver = driver;
        this.waitSeconds = waitSeconds;
    }

    /**
     * @param url    page to open, or null to use whatever page is currently open (manual mode)
     * @param reload whether to reload the page twice (skip this for checkout pages that cannot be reloaded)
     */
    public PageObservation observe(int step, String url, boolean reload) throws InterruptedException {
        if (url != null) {
            System.out.println("  Opening " + url);
            driver.get(url);
        }
        waitForLoad();

        List<Snapshot> snaps = new ArrayList<>();
        snaps.add(PageCapture.capture(driver, "after load"));

        System.out.println("  Watching the page for " + waitSeconds + " seconds...");
        Thread.sleep(waitSeconds * 1000L);
        snaps.add(PageCapture.capture(driver, "after " + waitSeconds + "s wait"));

        String screenshot = screenshot();
        String title = safe(driver.getTitle());
        String finalUrl = safe(driver.getCurrentUrl());

        if (reload) {
            for (int r = 1; r <= 2; r++) {
                System.out.println("  Reloading page (" + r + " of 2)...");
                Thread.sleep(r == 1 ? 500 : 1500);
                driver.navigate().refresh();
                waitForLoad();
                snaps.add(PageCapture.capture(driver, "after reload " + r));
            }
        }
        return new PageObservation(step, finalUrl, title, screenshot, snaps);
    }

    private void waitForLoad() throws InterruptedException {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(25)).until(d ->
                    "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")));
        } catch (Exception ignored) {
            // continue with whatever has loaded
        }
        Thread.sleep(500); // let page scripts (timers, pop-ups) start
    }

    private String screenshot() {
        try {
            return ((TakesScreenshot) driver).getScreenshotAs(OutputType.BASE64);
        } catch (Exception e) {
            return null;
        }
    }

    private static String safe(String s) { return s == null ? "" : s; }
}
