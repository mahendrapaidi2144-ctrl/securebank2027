# SecureBank – Banking Application

A simple Java (Spring Boot) banking app used as the source code for the
**AWS-native DevOps project** (CodeCommit → CodeBuild → CodeDeploy → CodePipeline → EKS).

## Features
- Open savings / current accounts (with an optional initial deposit)
- Deposit, withdraw and transfer money (transfers are all-or-nothing)
- Transaction history per account
- Browser UI **and** a REST API
- Health endpoints for ALB health checks and Kubernetes probes
- Banner shows **environment (DEV/PROD)**, **version** and **host name** – handy for
  showing which stage, build and server/pod handled the request

## Tech stack
| Item | Choice |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.5 (Web, Thymeleaf, Data JPA, Validation, Actuator) |
| Build | Maven → `target/banking-app.war` |
| Database | H2 in-memory (local) / Amazon RDS MySQL (`aws` profile) |
| Runs on | Tomcat **10.1+** (EC2) or `java -jar` (Docker / EKS) |

> Spring Boot 3 uses `jakarta.*`, so the EC2 server needs **Tomcat 10.1 or newer**.
> Tomcat 9 will not run this WAR.

## Project structure
```
src/main/java/com/securebank/
├── BankingApplication.java      # main() for java -jar, configure() for external Tomcat
├── model/                       # Account, Transaction (JPA entities)
├── repository/                  # Spring Data repositories
├── service/                     # BankService – all business rules
├── web/                         # UI controller, REST controller, error handling
└── config/DemoDataLoader.java   # seeds 2 demo accounts on an empty DB
src/main/resources/
├── application.properties       # local defaults (H2)
├── application-aws.properties   # RDS MySQL, values from env variables
├── templates/                   # Thymeleaf pages
└── static/css/style.css
src/test/java/...                # JUnit tests (run in CodeBuild)
```

## Run locally
```bash
mvn clean package          # builds and runs the tests
java -jar target/banking-app.war
# open http://localhost:8080
```

## Configuration (environment variables)
| Variable | Used for | Example |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `aws` switches to RDS MySQL | `aws` |
| `APP_ENV` | Badge in the UI | `dev` / `prod` |
| `BUILD_TAG` | Short commit id shown next to the version | `a1b2c3d` |
| `DB_HOST` | RDS endpoint | `securebank-db.xxxx.ap-southeast-2.rds.amazonaws.com` |
| `DB_PORT` | RDS port (default 3306) | `3306` |
| `DB_NAME` | Database name (default `bankdb`) | `bankdb` |
| `DB_USERNAME` / `DB_PASSWORD` | DB credentials – **from SSM Parameter Store / K8s Secret, never in Git** | |
| `SEED_DEMO_DATA` | Create demo accounts on an empty DB (default `true`) | `false` |

## REST API
| Method | Path | Body |
|---|---|---|
| GET | `/api/accounts` | – |
| POST | `/api/accounts` | `{"holderName","email","accountType":"SAVINGS","initialDeposit"}` |
| GET | `/api/accounts/{accountNumber}` | – |
| GET | `/api/accounts/{accountNumber}/transactions` | – |
| POST | `/api/accounts/{accountNumber}/deposit` | `{"amount":500}` |
| POST | `/api/accounts/{accountNumber}/withdraw` | `{"amount":200}` |
| POST | `/api/transfers` | `{"fromAccount","toAccount","amount"}` |

Errors come back as JSON with status 400 (bad input), 404 (unknown account) or 422 (insufficient funds).

```bash
curl -s localhost:8080/api/accounts
curl -s -X POST localhost:8080/api/accounts -H 'Content-Type: application/json' \
  -d '{"holderName":"Kiran","email":"kiran@example.com","accountType":"SAVINGS","initialDeposit":1000}'
```

## Health endpoints
| Path | Use |
|---|---|
| `/actuator/health` | ALB target group health check |
| `/actuator/health/liveness` | Kubernetes liveness probe |
| `/actuator/health/readiness` | Kubernetes readiness probe (includes the DB on the `aws` profile) |
| `/actuator/info` | Version, build time, environment |

## AWS-native DevOps project files
| Path | Used in |
|---|---|
| `infra/00-preflight.sh` | Before Phase 1 – checks what the account allows |
| `infra/01-network.yaml` | Phase 2 – VPC, subnets, NAT, security groups, endpoints |
| `infra/02-data.yaml` | Phase 3 – RDS MySQL, SSM parameters, ECR, artifact bucket |
| `infra/03-dev.yaml` | Phase 4 – ALB, Auto Scaling Group, CodeDeploy, SNS, alarms |
| `infra/04-eks-cluster.yaml` | Phase 5 – eksctl config for the Prod EKS cluster |
| `infra/05-cicd.yaml` | Phases 6–7 – CodeBuild + CodePipeline V2 |
| `infra/06-peering-demo.yaml` | Phase 8 – optional VPC peering demo |
| `buildspec.yml`, `Dockerfile` | CodeBuild |
| `appspec.yml`, `scripts/` | CodeDeploy on the Dev EC2 instances |
| `k8s/securebank.yaml` | EKS deploy action (Prod) |
| `infra/99-teardown.sh` | After every session – deletes everything in order |

Follow the runbook (v2) for the order of commands.

**Account assumptions (v2):** AWS Free plan, Region `ap-southeast-2` only. Instance types are
limited to free-plan types (Dev `t3.small`, EKS nodes `c7i-flex.large`, RDS `db.t3.micro`),
no Spot, no Multi-AZ, 1-day RDS backups. Everything is paid from credits: run
`bash infra/99-teardown.sh` after each session.
