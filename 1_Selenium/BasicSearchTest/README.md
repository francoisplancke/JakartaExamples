#### Selenium Examples 1.0
Selenium Automation with Maven : your first simple end-to-end example

The goal of this test is to demonstrate Functional Testing using the Page Object Model concept. It automates a search on Google, handles the real-world challenge of a "Cookie Consent" overlay, and verifies that the search results page title contains the expected keyword.
Note: The cookie consent is specific to EU.

### Prerequisites
- Java 11+ (recommended for Selenium 4)
- Maven
- Google Chrome installed
- No manual ChromeDriver setup required when using Selenium 4.6+ (handled automatically by Selenium Manager)

### Runtime / Test Dependencies
- Selenium WebDriver: 
	Provides browser automation capabilities
	Includes ChromeDriver and Selenium Manager (Selenium 4.6+)
- JUnit Jupiter (JUnit 5)
	Test framework
	Provides annotations such as @Test, @BeforeEach, @AfterEach
	Provides assertion utilities

### Project Structure 
Maven follows a strict convention:
	root/
	├── pom.xml
	└── src/
	    └── test/
        	└── java/
	            └── BasicSearchTest.java  ## your first simple end-to-end example

### Implementation details
	The implementation uses the JUnit Lifecycle:
	Setup (@BeforeEach): 
		Starts the Chrome browser and sets a 10-second "Implicit Wait" (allowing elements time to load).
	Execution (@Test): 
		Navigates to the URL.
		Searches for a "Cookie" button and clicks it to clear the UI.
		IMPORTANT: The text "Accept all" is localised and more translations MUST be added depending on your brower settings
		Finds the search box by its name attribute.
		Submits the form.
	Verification: 
		Uses assertTrue to check if the browser's title changed correctly.
	Teardown (@AfterEach): 
		Ensures the browser process is killed, even if the test fails.

### Installation and run
	Open your terminal in the directory containing pom.xml:
	# To compile and run the tests:
	mvn test

	Genereate the Javadoc:
	mvn javadoc:test-javadoc

### Expected Result:
	A Chrome window opens.
	The "Accept Cookies" banner is automatically dismissed.
	"GJAe course Selenium" is typed and searched.
	The console displays including 
		Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
		BUILD SUCCESS.

### Now it's your turn to practice:
	Searching a text "Accept all" is not optimal due to different localisations.
	Have a look at the Selenium documention https://www.selenium.dev/documentation/webdriver/elements/finders/.
	Search for the "By.id" and "By.xpath" documentation, define a strategy and implement a better version of this script.