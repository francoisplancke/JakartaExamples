import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import java.time.Duration;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <h2>Selenium Basic Search Demo</h2>
 * This class demonstrates the fundamental building blocks of a Selenium WebDriver test using JUnit 5.
 * It covers the following automation concepts:
 * <ul>
 * <li><b>Driver Initialization:</b> Setting up the ChromeDriver and browser environment.</li>
 * <li><b>Overlay Handling:</b> Navigating through localized cookie consent banners.</li>
 * <li><b>Element Interaction:</b> Finding elements by tag names and attributes, and simulating keyboard input.</li>
 * <li><b>Verification:</b> Using JUnit assertions to validate the state of the application.</li>
 * </ul>
 * 
 * Selenium Functions Used in this BasicSearchTest :
 * <ul>
 * <li>new ChromeDriver() : Instantiates a new Chrome browser session controlled by Selenium.</li>
 * <li>driver.manage().window().maximize() : Maximizes the browser window.</li>
 * <li>driver.manage().timeouts().implicitlyWait(Duration) : Configures an implicit wait timeout.</li>
 * <li>driver.get(String url) : Navigates the browser to a given URL.</li>
 * <li>driver.findElements(By locator) : Finds all elements matching a locator.</li>
 * <li>By.tagName(String tagName) : Defines a locator strategy based on HTML tag name.</li>
 * <li>WebElement.getText() : Retrieves the visible text of an element.</li>
 * <li>WebElement.click() : Simulates a user click on an element.</li>
 * <li>driver.findElement(By locator) : Finds a single element matching a locator.</li>
 * <li>By.name(String name) : Defines a locator strategy based on the name attribute.</li>
 * <li>WebElement.sendKeys(CharSequence...) : Types text into an input field, simulates keyboard input, allowing the test to enter search terms.</li>
 * <li>WebElement.submit() : Submits a form.</li>
 * <li>driver.getTitle() : Retrieves the current page title.</li>
 * <li>driver.quit() : Closes the browser and ends the WebDriver session.</li>
 * </ul>
 * 
 * @author Alexian Plancke - FIT Brno
 * @version 1.0
 * 
*/

public class BasicSearchTest {

    /** The WebDriver instance used to control the browser session. */
    private WebDriver driver;

    /**
     * Initializes the WebDriver before each test execution.
     * <p>
     * This method performs three key setup tasks:
     * 1. Instantiates the {@link ChromeDriver}.
     * 2. Maximizes the browser window for consistent element visibility.
     * 3. Sets an <b>Implicit Wait</b> of 10 seconds to allow elements time to load in the DOM.
     * </p>
     */
    @BeforeEach
    public void setUp() {
        driver = new ChromeDriver();
        driver.manage().window().maximize();
        // Implicit wait helps find elements, but doesn't solve overlay issues!
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
    }

    /**
     * Performs a search on Google and verifies the page title.
     * <b>Test Workflow:</b>
     * <ol>
     * <li>Navigate to Google.com.</li>
     * <li>Identify and click the "Accept All" button in the cookie overlay using localized text matching.</li>
     * <li>Locate the search input field by its name attribute ("q").</li>
     * <li>Enter a search query and submit the form.</li>
     * <li>Assert that the resulting page title contains the expected keyword.</li>
     * </ol>
     */
    @Test
    public void simpleSearchAndVerifyTitleTest() {
        driver.get("https://www.google.com");

        // STEP 1: Handle the Cookie Banner
        // On Google, the "Accept all" button usually has a specific text.
        // We use a list to see if the button is the expected one before clicking.
        List<WebElement> buttons = driver.findElements(By.tagName("button"));
        
        for (WebElement button : buttons) {
            // We look for the button that handles the consent
            // IMPORTANT : The text here is localised and more translations MUST be added depending on your brower settings
            if ( 
                    button.getText().contains("Tout accepter")
                    || button.getText().contains("Accept all")
                    || button.getText().contains("Accetta tutto")
                    || button.getText().contains("Aceptar todo")
                    || button.getText().contains("Alle akzeptieren")
                    || button.getText().contains("Přijmout vše")
                ) {
                button.click();
                System.out.println("Cookie banner cleared.");
                break;
            }//if
        }//for

        // STEP 2: Interact with Search Box
        // Now that the overlay is gone, 'name=q' is interactable.
        WebElement searchBox = driver.findElement(By.name("q"));
        searchBox.sendKeys("GJAe course Selenium");
        
        // STEP 3: Submit
        searchBox.submit(); 
        System.out.println("Search submitted.");

        // STEP 4: Process Result
        assertTrue(driver.getTitle().contains("GJAe"), "Title should contain the search term");
    }

    /**
     * Cleans up the test environment after each test.
     * <p>
     * It ensures the browser process is terminated and the WebDriver session 
     * is closed properly to free up system resources.
     * </p>
     */
    @AfterEach
    public void tearDown() {
        if (driver != null) driver.quit();
    }
}