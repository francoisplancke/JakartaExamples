import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import java.time.Duration;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Selenium Example 1: A few Basics
 * Steps: 
 * 1. Element Discovery
 * 2. Handling Overlays (Cookie Banners)
 * 3. Form Submission
 */

/*
Selenium Functions Used in BasicSearchTest
    new ChromeDriver() : Instantiates a new Chrome browser session controlled by Selenium.
    driver.manage().window().maximize() : Maximizes the browser window.
    driver.manage().timeouts().implicitlyWait(Duration) : Configures an implicit wait timeout.
    driver.get(String url) : Navigates the browser to a given URL.
    driver.findElements(By locator) : Finds all elements matching a locator.
    By.tagName(String tagName) : Defines a locator strategy based on HTML tag name.
    WebElement.getText() : Retrieves the visible text of an element.
    WebElement.click() : Simulates a user click on an element.
    driver.findElement(By locator) : Finds a single element matching a locator.
    By.name(String name) : Defines a locator strategy based on the name attribute.
    WebElement.sendKeys(CharSequence...) : Types text into an input field, simulates keyboard input, allowing the test to enter search terms.
    WebElement.submit() : Submits a form.
    driver.getTitle() : Retrieves the current page title.
    driver.quit() : Closes the browser and ends the WebDriver session.
*/

public class BasicSearchTest {
    private WebDriver driver;
    private int stepDelay = 0; 

    // The script wait so students can observe
    private void pause() {
        if (stepDelay > 0) {
            try {
                Thread.sleep(stepDelay * 1000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }//if
    }//pause    

    public void setUp() {
        System.out.println("Initializing Browser");
        driver = new ChromeDriver();
        driver.manage().window().maximize();
        // Implicit wait helps find elements, but doesn't solve overlay issues!
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
    }

    public void simpleSearchAndVerifyTitleTest() {
        System.out.println("Navigating to Google");
        driver.get("https://www.google.com");
        pause();

        // STEP 1: Handle the Cookie Banner
        // On Google, the "Accept all" button has a specific text.
        // We use a list to see if the buttons is the searched one before clicking.
        System.out.println("Handling Cookie Banner");
        List<WebElement> buttons = driver.findElements(By.tagName("button"));
        
        for (WebElement button : buttons) {
            // Search the DOM for the button that handles the consent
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
        pause();

        //  STEP 2: Interact with Search Box
        // Now that the overlay is gone, 'name=q' is interactable.
        System.out.println("Typing Search Query");
        WebElement searchBox = driver.findElement(By.name("q"));
        searchBox.sendKeys("GJAe course Selenium");
        pause();
        
        // STEP 3: Submit
        System.out.println("Validate form");
        searchBox.submit(); 
        System.out.println("Search submitted");
        pause();

        // STEP 4: Process Result
        assertTrue(driver.getTitle().contains("GJAe"), "Title should now contain the search term");
    }

    public void tearDown() {
        if (driver != null) driver.quit();
    }
    
    public void main(String[] args) {
        // Check for delay argument from command line
        if (args.length > 0) {
            try {
                stepDelay = Integer.parseInt(args[0]);
                System.out.println("DEMO MODE: Using " + stepDelay + "s delay between steps.");
            } catch (NumberFormatException e) {
                System.out.println("Invalid delay format. Using 0s.");
            }
        }//if

        // Run the test
        setUp();
        simpleSearchAndVerifyTitleTest();
        tearDown();
    }//main

}