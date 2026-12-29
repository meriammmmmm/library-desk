# Library desk

The librarians of a school use this small web app at the front desk. It tells them when an item is due, how much a late return costs, and whether a member can borrow again. It must be deployed reliably: a wrong rule charges students the wrong fine, and if the app is down, the desk stops working.

- **Author:** YOUR NAME (individual project)
- **Docker Hub:** https://hub.docker.com/r/meriam1234/library-desk/tags
- **Reused code:** none. The app uses only the Java 21 standard library, and JUnit 5 for the tests.

## Addresses

| Address | Answer |
| --- | --- |
| `/` | The page for the librarians |
| `/health` | `OK` |
| `/version` | The deployed version, for example `1.0.7` |
| `/due-date?type=book&from=2027-01-04` | `2027-01-25` |
| `/fine?type=book&days=10` | `2.00` |
| `/can-borrow?loans=2&unpaid=0` | `yes` or `no` (`unpaid` is in cents) |

| Item | Loan | Fine per day |
| --- | --- | --- |
| book | 21 days | 0.20 |
| magazine | 7 days | 0.10 |
| dvd | 7 days | 0.50 |

A fine never goes above 10.00. A member is blocked at 5 loans, or at 5.00 of unpaid fines. A wrong input gets a 400 answer that explains the problem.

## Run the app

With Java 21 or newer:

```bash
./mvnw package
java -jar target/library-desk.jar
```

Then open http://localhost:8080. With Docker, after `./mvnw package`:

```bash
docker build --build-arg APP_VERSION=1.0.0 -t library-desk:1.0.0 .
docker run --rm -p 8083:8080 library-desk:1.0.0
```

## Run the pipeline

1. The images go to `meriam1234/library-desk`. To use another Docker Hub account, change `IMAGE` in `Jenkinsfile` and `Rollback.Jenkinsfile`.
2. Start Jenkins, Mailpit and the two agents with `./jenkins/start.sh`.
3. Open http://localhost:8080. The user is `admin`, and the password is in `jenkins/.env`.
4. In **Manage Jenkins › Credentials**, add a *Username with password* with the ID `dockerhub`: your Docker Hub user name and a Read & Write token.
5. Create a **Pipeline** job named `library-desk`: *Pipeline script from SCM*, Git, the URL of this repository, branch `*/main`, script path `Jenkinsfile`.
6. Create a second one named `library-desk-rollback`, with the script path `Rollback.Jenkinsfile`.
7. Run each job once. Jenkins reads the parameters and the trigger from Git during this first run (the first rollback run fails, because it has no version yet).

Start the monitoring with `docker compose -f monitoring/docker-compose.yml up -d`. If port 3000 is taken, put `GRAFANA_PORT=3001` before the command.

| Tool | Address |
| --- | --- |
| Staging | http://localhost:8081 |
| Production | http://localhost:8082 |
| Jenkins | http://localhost:8080 |
| Mailpit | http://localhost:8025 |
| Prometheus | http://localhost:9090 |
| Grafana (admin / admin) | http://localhost:3000 |

## Files

| File | Role |
| --- | --- |
| `src/` | The app, its unit tests and its HTTP tests |
| `Jenkinsfile` | The pipeline, from build to production |
| `Rollback.Jenkinsfile` | Puts an older version back in production |
| `Dockerfile` | The image of the app |
| `scripts/` | Deployment and smoke test, shared by both pipelines |
| `agents/Dockerfile` | The agent that can run `docker` |
| `jenkins/` | Jenkins with its plugins and settings, Mailpit and the agents |
| `monitoring/` | Prometheus, Grafana and the dashboard |
| `report.md` | The text of the report, to export as `report.pdf` |
| `screenshots/` | The screenshots of the pipeline |
