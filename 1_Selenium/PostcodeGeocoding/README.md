#### Selenium Examples 2.0
Your second end-to-end example of a Selenium script. The goal of this example is to introduce Data-Driven Testing (DDT) and Synchronization. The script reads external data (CSV) and handles dynamic web content.

The script objective is to :
1. Go to https://www.doogal.co.uk/FindPostcode
2. Hit the Button labeled AGREE using the Xpath: //*[@id="accept-btn"]
3. Read a list of UK post codes from a CSV (postcodes are stored in the first column)
4. For each post code
    4.1 put it in the field identified by its Id: <input id="postcode" class="form-control">
    4.2 Then Hit the button (<button type="button" class="btn btn-primary" onclick="postcodes.geocode(SearchType.Postcodes)">Find postcodes</button>) to search for the  postcode
    4.3 Extract the lattitude & longitude found in table table in cells called gmLat and  gmLng
    4.4 Display the values extracted

### Required Libraries and dependencies:
To run this test, the following components are managed via the pom.xml:
- Selenium Java (4.27.0+): The core library providing the WebDriver API to control Chrome.
- JUnit 5 (Jupiter Engine): Used to orchestrate the test lifecycle (@BeforeEach, @Test, @AfterEach) and provide assertions.
- Java I/O (Standard Library): Uses BufferedReader and InputStreamReader to parse external CSV data without needing third-party CSV libraries.
- Chrome Driver: Automatically managed by Selenium 4 to bridge the gap between your code and the Chrome browser.

### Project Structure:
PostcodeGeocoding/
├── pom.xml                                  # Project configuration and dependency list
└── src/
    ├── screenshots                          # Directory containing the screenshots
    └── test/
        ├── java/
        │   └── PostcodeGeocodingTest.java   # The automation logic
        └── resources/
            └── postcodes.csv                # Data source (First column: Postcode)

### Implementation:
The implementation addresses three automation challenges:
- Data-Driven Logic: Instead of hardcoding one postcode, the script opens a Stream to postcodes.csv. It iterates through every row, allowing you to test hundreds of values with a single script.
- Handling Intercepted Clicks: The site features a Sticky Footer that blocks the "Find" button. The script uses JavascriptExecutor to scroll the button into view and, if necessary, triggers a JavaScript-level click to bypass physical UI obstructions.
- AJAX Synchronization: Because the results table updates without a page refresh, the script uses WebDriverWait (Explicit Wait). It pauses execution until the Latitude cell (id="gmLat") is no longer empty, ensuring we don't capture "stale" data from the previous search.

### Expected Result:
When the test runs, you will observe the following in your terminal:
Chrome will open, navigate to Doogal.co.uk, and you will see the page scrolling up and down as it processes each postcode.
Screenshots are taken for each retrieved Postcode and stored in the screenshots directory

Console Output:
...
LOG: Cookie consent dismissed.
LOG: Scrolled to element to avoid footer interception.
RESULT: Postcode [SW1A 1AA] -> Lat: 51.50101, Lng: -0.141563
LOG: Scrolled to element to avoid footer interception.
RESULT: Postcode [NW1 6XE] -> Lat: 51.52366, Lng: -0.158516
LOG: Scrolled to element to avoid footer interception.
RESULT: Postcode [EH1 2NG] -> Lat: 51.52366, Lng: -3.201479
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 13.17 s -- in PostcodeGeocodingTest
...

### Build and run:
Ensure your terminal is at the project root (where pom.xml is located).
To compile the project and download dependencies:
mvn compile

To execute the test:
mvn test

Generate the Javadoc:
mvn javadoc:test-javadoc

### Now it's your turn to practice:
When the Latitude and Longitude have been retrieved, write the values in the CSV file.