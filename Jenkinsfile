
pipeline {
    agent any

    stages {
        stage('Backend Tests') {
            steps {
                dir('backend') {
                    sh '''
                        docker run --rm \
                            -v "$PWD":/app \
                            -v /var/run/docker.sock:/var/run/docker.sock \
                            -e TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal \
                            -w /app \
                            maven:3.9-eclipse-temurin-25 \
                            mvn test
                    '''
                }
            }
        }

        stage('Frontend Tests') {
            steps {
                dir('frontend') {
                    sh '''
                        docker run --rm \
                            -v "$PWD":/app \
                            -w /app \
                            python:3.11-slim \
                            sh -c "pip install -r requirements.txt && python -m pytest"
                    '''
                }
            }
        }

        stage('Build Docker Images') {
            steps {
                sh 'docker compose build'
            }
        }
    }
        post {
            success {
                echo 'Northstar pipeline completed successfully!'
            }
            failure {
                echo 'Northstar pipeline failed. Check the stage logs.'
            }
    }
}
