# EventHub Automation (Selenium + TestNG + REST Assured)

Maven project for web and API tests of https://eventhub.rahulshettyacademy.com

| Item | Version used |
|---|---|
| Java | 25 (Oracle JDK 25.0.3) |
| Maven | 3.9.4 or newer |
| Selenium | 4.35.0 (Selenium Manager downloads the browser driver) |
| TestNG | 7.11.0 |
| REST Assured | 5.5.6 |
| Apache POI | 5.4.1 |
| Log4j2 | 2.25.1 |

These library versions were chosen without being able to download them in the authoring environment.
If Maven reports a version it cannot find, change the number in `pom.xml` (properties block at the top).

## Setup (Windows)

1. Extract this folder to `D:\Automation\Intellij\EventHub`.
2. Make sure `mvn -version` shows the Maven you want. Your `MAVEN_HOME` points to 3.9.16 but the `mvn`
   found on PATH was 3.9.4 in `Program Files (x86)`. Put `%MAVEN_HOME%\bin` first on PATH to use 3.9.16.
3. IntelliJ: File > Open > select `pom.xml` > Open as Project. Set Project SDK to JDK 25.
4. Run: `mvn clean test`

## Running

```
mvn clean test                                        # web + API (testsuites/testng-all.xml)
mvn clean test -DsuiteXmlFile=testsuites/testng-web.xml
mvn clean test -DsuiteXmlFile=testsuites/testng-api.xml
mvn clean test -Dbrowser=edge -Dheadless=true
```

Any key in `src/test/resources/config.properties` can be overridden with `-Dkey=value` or the environment
variable `EVENTHUB_<KEY>` (for example `EVENTHUB_PASSWORD`).

## What you get after a run

| Output | Location |
|---|---|
| Excel results (Pass / Fail / Skip / Not Executed, comments for Fail and Skip) | `test-output/results/EventHub_TestResults_<timestamp>.xlsx` and `..._Latest.xlsx` |
| Failure screenshots | `test-output/screenshots/` (path also written in the Excel comment) |
| Logs | `logs/automation.log` (new file each run, old ones in `logs/archive`) |
| TestNG / Surefire reports | `target/surefire-reports/` |

The master workbook `testdata/EventHub_TestCases.xlsx` is never changed. Each run copies it, sets every case
to "Not Executed", then updates the cases that ran. Cases without automation stay "Not Executed".

## Git hosting and Jenkins

GitHub is the primary repository and GitLab is the mirror. Commit and push changes to GitHub; the
`.github/workflows/mirror-to-gitlab.yml` workflow mirrors pushed refs to GitLab. Add a GitLab personal
access token with repository write permission as the GitHub Actions secret `GITLAB_MIRROR_TOKEN`.

Configure Jenkins job `EventHub-Automation` as **Pipeline script from SCM**, using the GitHub repository,
branch `*/main`, and script path `Jenkinsfile`. The Jenkinsfile polls SCM every five minutes, so pushed
commits trigger a build without an inbound webhook. The agent must be Windows with JDK 25, Maven 3.9.4+,
and Chrome, Edge, or Firefox. Add a Jenkins **Username with password** credential with ID `eventhub-login`
for the EventHub test account. Builds archive the Excel workbook, screenshots, logs, and Surefire reports.

For local runs, put test account values in the ignored `src/test/resources/config.local.properties` file.
CI uses the Jenkins credential; do not put account credentials in the shared `config.properties`.

## How tests link to Excel

```java
@Test
@TestCaseId("TC_LOGIN_002")                       // row in Functional_TC
public void validLogin() { ... }

@Test
@TestCaseId(value = "TC_API_AUTH_001", sheet = "API_TC")   // row in API_TC
```

Data-driven tests (`LoginTests.invalidLogin`) read `testdata/EventHub_TestData.xlsx` and use the TC ID in the
first column of each row.

## Structure

```
testdata/                 EventHub_TestCases.xlsx (140 cases), EventHub_TestData.xlsx
testsuites/               testng-web.xml, testng-api.xml, testng-all.xml
Jenkinsfile               pipeline for a Windows agent
src/test/java/com/eventhub/
  base/                   BaseTest (browser start/stop)
  config/                 ConfigReader
  driver/                 DriverFactory (Chrome, Edge, Firefox)
  listeners/              TestListener (logging, screenshots, Excel status)
  pages/                  Page objects
  api/                    ApiClient, ApiLoggingFilter
  tests/web/              UI tests
  tests/api/              API tests
  utils/                  ExcelUtil, ScreenshotUtil, @TestCaseId
```

## Important: what is and is not verified

- The site is a JavaScript app. Only its login URL and page title could be read when this was built.
- **Login page locators and tests** target the standard email / password / submit pattern.
- **Everything else** (events list, search, booking, logout, API endpoints and payloads) is based on typical
  event-booking apps. Expect some failures or skips on the first run. The comment column in the results
  workbook says why.
- To fix quickly: open Chrome DevTools on the page and update the `By` locators at the top of the page
  classes in `src/test/java/com/eventhub/pages`. For API tests, copy the real paths from DevTools > Network
  into the `api.*` keys of `config.properties`.
- `TC_API_BKG_001` creates a real booking each time it runs.
- Not automated yet: registration, booking creation/cancel, profile, event management and most API
  cases. They are written in the workbook with Automated = No.

## Troubleshooting

- **Build fails on Groovy / Java 25 errors from REST Assured:** raise the Groovy version used by
  REST Assured by adding `org.apache.groovy:groovy`, `groovy-json` and `groovy-xml` (newer 4.0.x) to
  `dependencyManagement` in `pom.xml`.
- **Maven cannot download dependencies:** check proxy settings in `%USERPROFILE%\.m2\settings.xml`.
- **Browser does not start:** Selenium Manager needs internet access the first time to fetch the driver.
- **"Could not refresh EventHub_TestResults_Latest.xlsx":** the file is open in Excel; close it.
- **Password in `config.properties`:** fine locally, but for Jenkins or Git use the environment variables and
  remove it from the file.
