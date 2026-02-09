#### Selenium Examples 1.0
Your first simple end-to-end example of a Selenium script. This Example introduces Selenium even if Maven wasn't seen before.

The goal of this test is to demonstrate Functional Testing using the Page Object Model concept. It automates a search on Google, handles the real-world challenge of a "Cookie Consent" overlay, and verifies that the search results page title contains the expected keyword. An optional delay can be provided via the command line to give students a chance to observe what is usually executed by Selenium at speed of light.
Note: The cookie consent is specific to EU.

### Required Libraries and dependencies:
- Selenium-Server.jar: Contains the compiled .class files for the Selenium API.
- Support Jars: Selenium depends on these for networking and logging.

### Project Structure:
A flat structure where you manually manage the "libs" folder:
root/
├── libs/                  (Folder containing the required .jar files)
└── BasicSearchTest.java   (Source code with a main() method)

### Implementation:
	Setup: 
		Starts the Chrome browser and sets a 10-second "Implicit Wait" (allowing elements time to load).
	Test & Verification: 
		Navigates to the URL.
		Searches for a "Cookie" button and clicks it to clear the UI.
		IMPORTANT: The text "Accept all" is localised and more translations MUST be added depending on your brower settings
		Finds the search box by its name attribute.
		Submits the form.
		Uses assertTrue to check if the browser's title changed correctly.
	Cleanup: 
		Ensures the browser process is killed, even if the test fails, i.e ensures that driver.quit() is called even if an error occurs, preventing "Zombie" browser processes from eating your RAM.
	Main:
		Chain linearily the Setup, Test & Verification, and Cleanup.

### Expected Result:
	A Chrome window opens and performs the search.
	The console prints "Page Title is: ..."
	The browser closes immediately after the task.

### Build and run:
	You must manually point Java to the libs folder using the -cp (Classpath) flag:
	# Compile:
	javac -cp "libs/*;." BasicSearchTest.java

	# Execute (NB: must use the Class Name, not the file name):
	java -cp "libs/*;." BasicSearchTest [delayInSeconds]

### Now it's your turn to practice:
	Searching a text "Accept all" is not optimal due to different localisations.
	Have a look at the Selenium documention https://www.selenium.dev/documentation/webdriver/elements/finders/.
	Search for the "By.id" and "By.xpath" documentation, define a strategy and implement a better version of this script.
