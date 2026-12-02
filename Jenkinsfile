// Jenkins Pipeline for the GitHub primary repository. Jenkins checks out the
// pushed revision and polls GitHub every five minutes for new commits.
// The agent must be Windows with JDK 25, Maven 3.9.4+, and a supported browser.
//
// Credentials: create a "Username with password" credential with ID 'eventhub-login'
// (username = EventHub email, password = EventHub password). They reach the tests as the
// environment variables EVENTHUB_EMAIL and EVENTHUB_PASSWORD, which override config.properties.

pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
        timeout(time: 60, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '20'))
    }

    triggers {
        pollSCM('H/5 * * * *')
    }

    parameters {
        choice(name: 'SUITE', choices: ['testng-all.xml', 'testng-web.xml', 'testng-api.xml'],
               description: 'TestNG suite file in /testsuites')
        choice(name: 'BROWSER', choices: ['chrome', 'edge', 'firefox'], description: 'Browser for web tests')
        booleanParam(name: 'HEADLESS', defaultValue: true, description: 'Run the browser without a window')
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Verify project and tools') {
            steps {
                bat 'if not exist pom.xml (echo pom.xml not found in checkout & exit /b 1)'
                bat 'java -version'
                bat 'mvn -version'
            }
        }

        stage('Run tests') {
            steps {
                withCredentials([usernamePassword(credentialsId: 'eventhub-login',
                                                  usernameVariable: 'EVENTHUB_EMAIL',
                                                  passwordVariable: 'EVENTHUB_PASSWORD')]) {
                    // failures are ignored here so the build is marked UNSTABLE (not FAILED) by the junit step
                    bat "mvn -B -ntp clean test -DsuiteXmlFile=testsuites/${params.SUITE} -Dbrowser=${params.BROWSER} -Dheadless=${params.HEADLESS} -Dmaven.test.failure.ignore=true"
                }
            }
        }
    }

    post {
        always {
            junit allowEmptyResults: true, testResults: 'target/surefire-reports/**/*.xml'
            archiveArtifacts allowEmptyArchive: true,
                             artifacts: 'test-output/results/*.xlsx, test-output/screenshots/*.png, logs/*.log, target/surefire-reports/**'
        }
    }
}
