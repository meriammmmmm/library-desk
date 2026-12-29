// Change this to your own Docker Hub user name (also in Rollback.Jenkinsfile).
def IMAGE = 'YOUR_DOCKERHUB_USER/library-desk'

// True while no test, coverage gate or step has failed.
def isGreen() {
    return currentBuild.currentResult == 'SUCCESS'
}

def notifyByMail(String result) {
    mail to: params.NOTIFY_EMAIL,
         subject: "[Jenkins] library-desk ${env.VERSION}: ${result}",
         body: """Version: ${env.VERSION}
Result: ${result}
Target: ${params.DEPLOY_ENV}
Build: ${env.BUILD_URL}
"""
}

pipeline {
    agent none

    parameters {
        choice(name: 'DEPLOY_ENV', choices: ['staging', 'production'],
               description: 'production deploys to staging first, then asks for approval')
        string(name: 'NOTIFY_EMAIL', defaultValue: 'team@library.local',
               description: 'Who receives the result of the build')
    }

    environment {
        VERSION = "1.0.${BUILD_NUMBER}"
    }

    triggers {
        // Looks for new commits every 2 minutes.
        pollSCM('H/2 * * * *')
    }

    options {
        // Git is read once, in Build. The other stages unstash the same files,
        // so a commit pushed during the run cannot mix two versions.
        skipDefaultCheckout()
        // Two runs must not deploy to the same port at the same time.
        disableConcurrentBuilds()
        timeout(time: 1, unit: 'HOURS')
        buildDiscarder(logRotator(numToKeepStr: '20'))
        timestamps()
    }

    stages {
        stage('Build') {
            agent { label 'linux' }
            steps {
                checkout scm
                sh './mvnw -B package -DskipTests'
                stash name: 'project', includes: '**'
                stash name: 'app', includes: 'target/library-desk.jar, Dockerfile, .dockerignore'
                stash name: 'scripts', includes: 'scripts/*'
            }
            post { always { cleanWs() } }
        }

        stage('Tests') {
            parallel {
                stage('Unit tests') {
                    agent { label 'linux' }
                    steps {
                        unstash 'project'
                        // A failing test must not stop Maven: junit turns the build yellow.
                        sh './mvnw -B test -Dgroups=unit -Dmaven.test.failure.ignore=true -Djacoco.destFile=target/coverage/unit.exec'
                    }
                    post {
                        always {
                            junit 'target/surefire-reports/*.xml'
                            stash name: 'unit-results', includes: 'target/surefire-reports/*.xml, target/coverage/*.exec', allowEmpty: true
                            cleanWs()
                        }
                    }
                }
                stage('HTTP tests') {
                    agent { label 'linux' }
                    steps {
                        unstash 'project'
                        sh './mvnw -B test -Dgroups=http -Dmaven.test.failure.ignore=true -Djacoco.destFile=target/coverage/http.exec'
                    }
                    post {
                        always {
                            junit 'target/surefire-reports/*.xml'
                            stash name: 'http-results', includes: 'target/surefire-reports/*.xml, target/coverage/*.exec', allowEmpty: true
                            cleanWs()
                        }
                    }
                }
            }
        }

        stage('Package') {
            agent { label 'linux' }
            steps {
                unstash 'project'
                unstash 'unit-results'
                unstash 'http-results'
                sh './mvnw -B jacoco:merge@merge-coverage jacoco:report@merged-report'
                // Under 70% of lines covered, the build turns yellow.
                recordCoverage(
                    tools: [[parser: 'JACOCO', pattern: 'target/site/jacoco/jacoco.xml']],
                    qualityGates: [[threshold: 70.0, metric: 'LINE', baseline: 'PROJECT', criticality: 'UNSTABLE']])
                archiveArtifacts artifacts: 'target/library-desk.jar, target/surefire-reports/*.xml, target/site/jacoco/**',
                                 fingerprint: true
            }
            post { always { cleanWs() } }
        }

        stage('Docker image') {
            when { beforeAgent true; expression { isGreen() } }
            agent { label 'docker' }
            steps {
                unstash 'app'
                sh "docker build --build-arg APP_VERSION=${VERSION} -t ${IMAGE}:${VERSION} ."
            }
            post { always { cleanWs() } }
        }

        stage('Security scan') {
            when { beforeAgent true; expression { isGreen() } }
            agent { label 'docker' }
            steps {
                // The trivy-cache volume keeps the vulnerability database between builds.
                // Only the system packages are scanned, because the app has no Java library.
                // If you add one to pom.xml, remove "--pkg-types os" (it downloads a big Java database).
                sh """docker run --rm \
                    -v /var/run/docker.sock:/var/run/docker.sock \
                    -v trivy-cache:/root/.cache/trivy \
                    aquasec/trivy:0.65.0 image --scanners vuln --pkg-types os \
                    --severity CRITICAL --exit-code 1 --no-progress ${IMAGE}:${VERSION}"""
            }
            post { always { cleanWs() } }
        }

        stage('Push') {
            when { beforeAgent true; expression { isGreen() } }
            agent { label 'docker' }
            steps {
                withCredentials([usernamePassword(credentialsId: 'dockerhub',
                        usernameVariable: 'HUB_USER', passwordVariable: 'HUB_TOKEN')]) {
                    // Single quotes: the shell reads the token, Groovy never does.
                    sh 'echo "$HUB_TOKEN" | docker login -u "$HUB_USER" --password-stdin'
                }
                retry(3) {
                    sh "docker push ${IMAGE}:${VERSION}"
                }
            }
            post {
                always {
                    sh 'docker logout'
                    cleanWs()
                }
            }
        }

        stage('Staging') {
            when { beforeAgent true; expression { isGreen() } }
            agent { label 'docker' }
            steps {
                unstash 'scripts'
                sh "scripts/deploy.sh staging 8081 ${IMAGE}:${VERSION}"
                sh "scripts/smoke-test.sh 8081 ${VERSION}"
            }
            post { always { cleanWs() } }
        }

        stage('Production') {
            when {
                beforeInput true
                beforeAgent true
                expression { isGreen() && params.DEPLOY_ENV == 'production' }
            }
            // Waits here without using an agent.
            input {
                message 'Deploy this version to production?'
                ok 'Deploy'
            }
            agent { label 'docker' }
            steps {
                unstash 'scripts'
                sh "scripts/deploy.sh production 8082 ${IMAGE}:${VERSION}"
                sh "scripts/smoke-test.sh 8082 ${VERSION}"
            }
            post { always { cleanWs() } }
        }
    }

    post {
        success { script { notifyByMail('SUCCESS') } }
        unstable { script { notifyByMail('UNSTABLE, nothing deployed') } }
        failure { script { notifyByMail('FAILURE') } }
        aborted { script { notifyByMail('ABORTED') } }
    }
}
