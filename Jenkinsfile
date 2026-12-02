pipeline {

    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
    }

    environment {
        SONAR_PROJECT_KEY = 'cardioTrack-patient-service'
    }

    stages {

        stage('Checkout') {
            steps {
                echo 'Checking out CardioTrack repository...'
                checkout scm
            }
        }

        stage('Build & Test') {
            steps {
                dir('patient-service') {
                    echo 'Building Patient Service...'
                    sh 'chmod +x mvnw && ./mvnw -B clean verify'
                }
            }
        }

        stage('SonarQube Analysis') {
            steps {
                dir('patient-service') {
                    script {
                        def scannerHome = tool(
                            name: 'SonarScanner',
                            type: 'hudson.plugins.sonar.SonarRunnerInstallation'
                        )

                        echo "SonarScanner Home: ${scannerHome}"

                        

                       withSonarQubeEnv('SonarQube-CardioTrack') {
                        sh """
                            "${scannerHome}/bin/sonar-scanner" \
                            -Dsonar.projectKey=${SONAR_PROJECT_KEY} \
                            -Dsonar.projectName="CardioTrack Patient Service" \
                            -Dsonar.sources=src/main/java \
                            -Dsonar.tests=src/test/java \
                            -Dsonar.java.binaries=target/classes \
                            -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml
                        """
                    }
                    }
                }
            }
        }

        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
              }
            }
    }

    post {
    always {
        junit(
            testResults: 'patient-service/target/surefire-reports/*.xml',
            allowEmptyResults: true
        )
    }

    success {
        echo 'CardioTrack pipeline completed successfully!'
    }

    failure {
        echo 'Pipeline failed. Check the Jenkins console output.'
    }
}
}