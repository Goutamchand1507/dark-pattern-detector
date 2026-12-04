package com.darkpattern.core;

import org.openqa.selenium.Dimension;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;

import java.time.Duration;

/**
 * Starts the browser. Selenium 4 has "Selenium Manager" built in, which downloads the right
 * driver (chromedriver / geckodriver / msedgedriver) automatically, so you do NOT install any driver.
 */
public final class BrowserFactory {

    private BrowserFactory() { }

    public static WebDriver create(String browser, boolean headless) {
        WebDriver driver;
        switch (browser.toLowerCase()) {
            case "firefox" -> {
                FirefoxOptions o = new FirefoxOptions();
                if (headless) o.addArguments("-headless");
                driver = new FirefoxDriver(o);
            }
            case "edge" -> {
                EdgeOptions o = new EdgeOptions();
                o.addArguments("--window-size=1366,768", "--disable-notifications", "--remote-allow-origins=*");
                if (headless) o.addArguments("--headless=new");
                driver = new EdgeDriver(o);
            }
            default -> {
                ChromeOptions o = new ChromeOptions();
                o.addArguments("--window-size=1366,768", "--disable-notifications",
                        "--remote-allow-origins=*", "--lang=en-US");
                if (headless) o.addArguments("--headless=new");
                driver = new ChromeDriver(o);
            }
        }
        driver.manage().window().setSize(new Dimension(1366, 768));
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(40));
        return driver;
    }
}
