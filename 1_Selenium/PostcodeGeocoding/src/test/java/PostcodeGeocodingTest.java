import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.stream.Collectors;

/**
 * <h2>Example 2: Data-Driven Geocoding (Maven/JUnit 5)</h2>
 * <p>
 * This class demonstrates a sophisticated Selenium automation script that integrates 
 * Java File I/O with advanced WebDriver techniques. It follows a <b>Data-Driven Testing (DDT)</b> 
 * pattern by reading input data from an external CSV file.
 * </p>
 * <b>Key Integration Concepts:</b>
 * <ul>
 * <li><b>File I/O:</b> Using {@link ClassLoader} to read resources from the Maven classpath.</li>
 * <li><b>Explicit Waits:</b> Utilizing {@link WebDriverWait} and {@link ExpectedConditions} 
 * to handle AJAX-based content updates.</li>
 * <li><b>JavaScript Interaction:</b> Using {@link JavascriptExecutor} to manage element 
 * visibility and scrolling.</li>
 * <li><b>JUnit 5 Lifecycle:</b> Managing driver setup and teardown via {@code @BeforeEach} 
 * and {@code @AfterEach}.</li>
 * </ul>
 * 
 * Selenium Functions Used in PostcodeGeocodingTest :
 * <ul>
 * <li>new ChromeDriver():	Launches a new instance of the Google Chrome browser.</li>
 * <li>driver.get("URL"):	Commands the browser to navigate to a specific web address.</li>
 * <li>driver.manage().window().maximize():	Enlarges the browser window to fill the screen.
 * <li>driver.quit():	Closes all browser windows and safely terminates the WebDriver session and prevents "zombie" processes.</li>
 * <li>driver.getTitle():	Retrieves the text of the current page tab title.</li>
 * <li>By.id("id"): Find an element by its ID, IDs being supposely unique in correctly-designed HTML.</li>
 * <li>By.name("name"): Find an element by its Name,.</li>
 * <li>By.xpath("path"): Find an element via the XML structure of a page. </li>
 * <li>By.cssSelector("selector"): Uses CSS styling rules to find elements (often faster than XPath).</li>
 * <li>By.tagName("tag"): Finds elements by their HTML tag (e.g., button, a, input).</li>
 * <li>findElement(By): Finds the first element matching the locator. </li>
 * <li>findElements(By): Finds all matching elements and returns a List. </li>
 * <li>element.sendKeys("text"): Types text into an input field or text area.</li>
 * <li>element.click(): Simulates a mouse click on a button, link, or checkbox.</li>
 * <li>element.clear(): Removes any existing text from an input field.</li>
 * <li>element.submit(): A shortcut that submits the form containing the element (same as pressing the "Enter" key).</li>
 * <li>element.getText(): Extracts the visible text from an element.</li>
 * <li>implicitlyWait(Duration): A "global" setting that tells the driver to wait a certain amount of time for any element to appear before failing.</li>
 * <li>WebDriverWait: An Explicit Wait that allows the script to pause for a specific condition.</li>
 * <li>ExpectedConditions: A library of pre-set conditions used with WebDriverWait (like elementToBeClickable or visibilityOfElementLocated).</li>
 * </ul>
 * 
 * @author Alexian Plancke - FIT Brno
 * @version 1.0
 */

@DisplayName("UK Postcode Geocoding Automation")
public class PostcodeGeocodingTest {

    /** The WebDriver instance used to control the Chrome browser session. */
    private WebDriver driver;
    /** An explicit wait instance used to pause execution until specific conditions are met. */
    private WebDriverWait wait;

    /**
     * Initializes the environment before every test.
     * This ensures each test starts with a "Clean Slate" browser by:
     * <ol>
     * <li>Instantiating a new {@link ChromeDriver}.</li>
     * <li>Maximizing the browser window to ensure element visibility.</li>
     * <li>Configuring a {@link WebDriverWait} with a 10-second timeout.</li>
     * </ol>
     */
    @BeforeEach
    public void setUp() {
        driver = new ChromeDriver();
        driver.manage().window().maximize();
        // Explicit wait: configured once, used specifically for dynamic elements
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    /**
     * Helper method used to capture the current browser screen and save it as an image file.
     * <p>
     * The screenshot is taken from the current {@link WebDriver} instance and saved to disk.
     * If a file with the same name already exists, it will be overwritten.
     * </p>
     *
     * @param driver
     *        The active Selenium {@link WebDriver} instance used to capture the screenshot.
     *        Must implement {@link org.openqa.selenium.TakesScreenshot}.
     *
     * @param fileName
     *        The name of the screenshot file (expected to be passed without extension).
     *        The file will be saved as a PNG image.
     */
    public static void takeScreenshot(WebDriver driver, String fileName) {
        File src = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
        Path dest = Path.of("screenshots", fileName + ".png");

        try {
            Files.createDirectories(dest.getParent());
            Files.copy(src.toPath(), dest, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Failed to save screenshot: " + dest, e);
        }
    }

    /**
     * Executes the geocoding test by processing postcodes from a CSV file.
     * <b>Process Workflow:</b>
     * <ol>
     * <li>Navigates to the Doogal UK geocoding utility.</li>
     * <li>Dismisses localized cookie consent overlays if they appear.</li>
     * <li>Streams a CSV file from {@code src/test/resources/postcodes.csv}.</li>
     * <li>For each postcode:
     * <ul>
     * <li>Clears the input field and enters the postcode.</li>
     * <li>Scrolls the page via JavaScript to ensure the "Find" button is clickable.</li>
     * <li>Waits for the AJAX response to populate the Latitude/Longitude fields.</li>
     * <li>Extracts and asserts the geocoding results.</li>
     * </ul>
     * </li>
     * </ol>
     * * @throws Exception if there are issues reading the file or unexpected WebDriver interruptions.
     */
    @Test
    @DisplayName("Extract Lat/Long for all postcodes in CSV")
    public void testPostcodeGeocoding() throws Exception {
        driver.get("https://www.doogal.co.uk/FindPostcode");

        // Handle Cookie Consent using Xpath
        try {
            WebElement agreeBtn = wait.until(
                ExpectedConditions.elementToBeClickable(By.xpath("//*[@id='accept-btn']"))
            );
            agreeBtn.click();
            System.out.println("LOG: Cookie consent dismissed.");
        } catch (TimeoutException e) {
            System.out.println("LOG: No cookie banner appeared.");
        }

        // Read CSV from the Maven 'resources' folder
        // NB: Using ClassLoader allows the test to run anywhere (Local, Jenkins, etc.)
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("postcodes.csv");
             BufferedReader br = new BufferedReader(new InputStreamReader(is))) {

            String line;
            while ((line = br.readLine()) != null) {
                String postcode = line.split(",")[0].trim();
                
                // Input Postcode value in the postcode field
                WebElement inputField = driver.findElement(By.id("postcode"));
                inputField.clear(); // NB: It's CRITICAL to clear => prevent appending to previous value
                inputField.sendKeys(postcode);

                // To access to the result, it MUST be visible (realistic experience).
                // Here, for a standard laptop display, it is under a cookie banner => you have to scroll.
                WebElement findBtn = driver.findElement(By.xpath("//button[contains(@onclick, 'geocode')]"));
                // SCROLL INTO VIEW : JavaScript is used  to scroll the button to the top of the viewport.
                // 'true' means align to the top of the scrollable area.
                ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", findBtn);
                
                // OFFSET SCROLL: Sometimes scrolling to top still leaves it under a header. 
                // As a safety measure, scroll down slightly (e.g., -150 pixels).
                ((JavascriptExecutor) driver).executeScript("window.scrollBy(0, -150);");
                System.out.println("LOG: Scrolled to element to avoid footer interception.");

                // Trigger Geocoding (Finding button by text/onclick signature)
                findBtn = driver.findElement(By.xpath("//button[contains(@onclick, 'geocode')]"));
                findBtn.click();

                // Synchronization: Wait for the AJAX response to populate the table
                // We wait for the Latitude cell to contain a value other than empty/placeholder
                wait.until(d -> !d.findElement(By.id("gmLat")).getText().isEmpty());

                // Extraction of the targted values
                String latitude = driver.findElement(By.id("gmLat")).getText();
                String longitude = driver.findElement(By.id("gmLng")).getText();

                System.out.println("RESULT: Postcode [" + postcode + "] -> Lat: " + latitude + ", Lng: " + longitude);
                                
                // Take screenshot AFTER values are available
                takeScreenshot(driver, "postcode_" + postcode);
                
                // Ensures data was actually found
                Assertions.assertFalse(latitude.isEmpty(), "Latitude should not be empty for " + postcode);
            }//while
        }
    }

    /**
     * Guarantees browser closure even if an assertion fails.
     * <p>
     * This method guarantees that the {@link WebDriver#quit()} command is called 
     * even if the test fails. This prevents "zombie" browser processes from 
     * consuming system memory.
     * </p>
     */
    @AfterEach
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }//if
    }
}