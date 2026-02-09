import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.BufferedReader;
import java.io.FileReader;
import java.time.Duration;

import javax.swing.text.html.HTML;

/**
 * GJAe Example 3: Data-Driven Geocoding
 * DEMANDING LEVEL: Uses CSV data and Explicit Waits for AJAX updates.
 */
public class PostcodeGeocodingTest {

    public static void main(String[] args) {
        // 1. Setup
        WebDriver driver = new ChromeDriver();
        // Explicit Wait: We define a 'wait' object to use when things are slow
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        
        driver.manage().window().maximize();

        // 2. CSV File Location (Assume postcodes.csv is in the project root)
        String csvFile = "postcodes.csv";
        String line;
        String cvsSplitBy = ",";

        try {
            // 3. Initial Navigation
            driver.get("https://www.doogal.co.uk/FindPostcode");

            // 4. Handle Cookie Overlay (XPATH example)
            try {
                WebElement agreeBtn = wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//*[@id=\"accept-btn\"]")));
                agreeBtn.click();
                System.out.println("Overlay dismissed.");
            } catch (TimeoutException e) {
                System.out.println("Cookie banner did not appear.");
            }

            // 5. Read CSV and Loop
            try (BufferedReader br = new BufferedReader(new FileReader(csvFile))) {
                System.out.println("Postcode | Latitude | Longitude");
                System.out.println("---------------------------------");

                while ((line = br.readLine()) != null) {
                    // Split the CSV line by comma and take the first column
                    String[] data = line.split(cvsSplitBy);
                    String postcode = data[0].trim();

                    // --- AUTOMATION STEPS FOR EACH POSTCODE ---

                    // A. Locate the input field and clear it (Important for loops!)
                    WebElement inputField = driver.findElement(By.id("postcode"));
                    inputField.clear(); 
                    inputField.sendKeys(postcode);

                    // B. Click the "Find postcodes" button
                    // Note: This triggers a JavaScript function (AJAX), NOT a page reload.
                    WebElement findBtn = driver.findElement(By.xpath("//button[contains(text(), 'Find postcodes')]"));
                    findBtn.click();

                    // C. Synchronization (The most important part)
                    // We wait until the 'gmLat' cell is not empty or updated.
                    // Instead of Thread.sleep, we wait for a specific condition.
                    wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("gmLat")));

                    // D. Extract the results
                    String lat = driver.findElement(By.id("gmLat")).getText();
                    String lng = driver.findElement(By.id("gmLng")).getText();

                    System.out.printf("%s | %s | %s%n", postcode, lat, lng);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            // 6. Cleanup
            System.out.println("---------------------------------");
            System.out.println("Test Complete. Closing browser.");
            driver.quit();
        }
    }
}