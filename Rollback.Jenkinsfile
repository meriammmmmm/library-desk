// Puts an older version back in production, without building anything.
// Change this to your own Docker Hub user name (also in Jenkinsfile).
def IMAGE = 'YOUR_DOCKERHUB_USER/library-desk'

pipeline {
    agent none

    parameters {
        string(name: 'OLD_VERSION', defaultValue: '',
               description: 'A tag that exists on Docker Hub, for example 1.0.7')
    }

    options {
        skipDefaultCheckout()
        disableConcurrentBuilds()
        timeout(time: 1, unit: 'HOURS')
        timestamps()
    }

    stages {
        stage('Check version') {
            agent { label 'docker' }
            steps {
                script {
                    // Also keeps anything that is not a version out of the shell commands.
                    if (!(params.OLD_VERSION ==~ /1\.0\.[0-9]+/)) {
                        error 'OLD_VERSION must look like 1.0.7'
                    }
                }
                sh "docker pull ${IMAGE}:${params.OLD_VERSION}"
            }
            post { always { cleanWs() } }
        }

        stage('Production') {
            input {
                message 'Replace production with this older version?'
                ok 'Roll back'
            }
            agent { label 'docker' }
            steps {
                checkout scm
                sh "scripts/deploy.sh production 8082 ${IMAGE}:${params.OLD_VERSION}"
                sh "scripts/smoke-test.sh 8082 ${params.OLD_VERSION}"
            }
            post { always { cleanWs() } }
        }
    }

    post {
        success {
            mail to: 'team@library.local',
                 subject: "[Jenkins] library-desk rolled back to ${params.OLD_VERSION}",
                 body: "Build: ${env.BUILD_URL}"
        }
        failure {
            mail to: 'team@library.local',
                 subject: "[Jenkins] library-desk rollback to ${params.OLD_VERSION}: FAILURE",
                 body: "Build: ${env.BUILD_URL}"
        }
    }
}
