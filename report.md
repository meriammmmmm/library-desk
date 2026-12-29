# Library desk: from a commit to production

**Author:** YOUR NAME · **Repository:** https://github.com/meriammmmmm/library-desk · **Docker Hub:** https://hub.docker.com/r/meriam1234/library-desk/tags

## 1. The app

Library desk is a small web app for the front desk of a school library. It calculates due dates and late fines, and it tells the librarian whether a member can borrow. The rules are in `LoanRules`, which has no HTTP code, so the unit tests can check them alone. `LibraryServer` puts them behind HTTP addresses.

There are 10 unit tests and 7 HTTP tests. The HTTP tests start the real server on a free port and check the exact answers, including the answers to wrong inputs.

## 2. The pipeline

*[Screenshot: a green run in Blue Ocean, with the two test stages in parallel]*

| Stage | Agent | What it does | Why |
| --- | --- | --- | --- |
| Build | linux | Reads Git once, compiles, creates the jar, stashes the files | Every later stage works on the same commit and the same jar |
| Unit tests, HTTP tests | linux | Run in parallel; `junit` publishes the results | Two quick answers; a failed test turns the build yellow |
| Package | linux | Merges the coverage; archives the jar and reports with a fingerprint | We can find which build produced a jar |
| Docker image | docker | Builds the image with the tag `1.0.<build number>` | A tag never changes, so it always means the same code |
| Security scan | docker | Trivy looks for CRITICAL flaws | A dangerous image is never published |
| Push | docker | Pushes the image, with a token from the Jenkins credentials | The token is never in Git or in the log |
| Staging | docker | Replaces the container on port 8081, then runs the smoke test | The version is tried before production |
| Production | docker | Waits for approval, then runs the same image on port 8082 | A person decides, and what was tested is what is deployed |

The stages from Docker image to Production run only while the build is green. After a failed test, no image exists, so nothing can be deployed. The smoke test checks `/health`, a fine, and `/version`: the last one proves that the new container is running, and not the old one.

Every run ends with an email that has the version in its subject. Each stage cleans its workspace.

## 3. Agents

The controller has 0 executors: it reads the Jenkinsfile and gives out the work. If a build could run there, it could read the Jenkins secrets or slow Jenkins down for everyone. `linux-agent` compiles and tests. `docker-agent` can use Docker, and only the stages that need Docker ask for the label `docker`. The jar goes from one to the other with `stash` and `unstash`.

*[Screenshot: the nodes, with 0 executors on the controller and 2 agents online]*

## 4. Monitoring

Prometheus reads the metrics of Jenkins every 15 seconds. The Grafana dashboard has four panels: builds by result, change failure rate, duration of the last build, and queue with busy executors.

The **change failure rate** panel is linked to the DORA metric of the same name. It is an approximation: it counts failed builds, while DORA counts the deployments that cause a problem in production.

*[Screenshot: the Grafana dashboard after at least 5 builds, one of them red]*

## 5. Bonus features

| Bonus | The problem it solves |
| --- | --- |
| Security scan | The base image can have known flaws even when our code is correct |
| Rollback job | When production is broken, putting back an old tag is faster than fixing the code and building again |
| Health check | Docker can tell a container that runs from an app that answers |
| Automatic trigger | Nobody has to remember to start a build: Jenkins looks for new commits every 2 minutes |
| Timeouts and retries | A blocked build stops after one hour, and a short network failure does not fail the push |
| Code coverage | New code without tests is visible: under 70% of lines, the build turns yellow and stops |

## 6. Three problems and their solutions

*These three problems really happened while the pipeline was being built. Check that you can explain each one, or replace it with a problem you meet yourself.*

**The security scan downloaded too much.** Trivy downloads one database for the system packages, and a second, very large one for Java libraries. The first scan ran for more than three minutes and nearly filled the disk. The app has no Java library, so the scan now uses `--pkg-types os`, and the cache volume keeps the database. The next scans took about 15 seconds. If a library is added to `pom.xml`, this option must be removed.

**The dashboard counted executors twice.** Prometheus receives one value per label, and `docker-agent` has two labels plus its own name. A simple `sum()` counted the same executor several times. The query now keeps only the names of the two agents.

**Coverage was split between two stages.** Unit and HTTP tests run in parallel in separate workspaces, so each one covers only a part of the code. Each stage now writes its own coverage file and stashes it, and the Package stage merges both before it checks the 70% limit. The merged coverage is 90% of lines.

