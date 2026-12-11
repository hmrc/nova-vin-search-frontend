# Nova VIN Search Frontend

## Service Overview

This is a frontend microservice for agents to search for vehicles by its vehicle identification number (VIN).

This service connects to the `rds-datacache-proxy` and `activemq-proxy` microservices.

---

## Running the service
Using Service Manager, **sm2** uses the **NOVA_IMPORTS_ALL** profile to start all services with the latest tagged releases.

```bash
sm2 --start NOVA_IMPORTS_ALL
```
Run ```sm2 -s``` to check what services are running.

## Launching the service locally

Run the **sm2** command below to start all the services required for the VIN search frontend service.

```bash
sm2 --start NOVA_IMPORTS_ALL
```
Run the **sm2** command below to stop the VIN search frontend service.

```bash
sm2 --stop NOVA_VIN_SEARCH_FRONTEND
```
Run the command below to start the VIN search frontend service locally.
> Note: this service runs on port 10304 by default

```bash
sbt run
```

## Testing locally

1. Go to `http://localhost:9949/auth-login-stub/gg-sign-in`
2. Set the **Redirect URL** to `http://localhost:10304/nova-vin-search/search-vehicle`
3. Set the **Affinity Group** to `Agent`
4. Add the required enrolment details.
5. Click **Submit**, you will be authenticated and redirected to the service

### Test VINs

These vehicles come from `nova-imports-stub` and needs to be running to test locally. See the stub README for the full list.

| Search | Result |
|---|---|
| `1234567` | 12 vehicles over two pages |
| `6666666` | No vehicle found, the vehicle is not secured |
| Any other VIN, e.g. `NOFOUND` | No vehicle found |

***

### Running the test suite

```bash
sbt clean coverage test it/test coverageReport
```
This will also generate a coverage report.


## Persistence

This service does not use MongoDB. The searched VIN is kept in the session.

---

### License

This code is open source software licensed under the [Apache 2.0 License]("http://www.apache.org/licenses/LICENSE-2.0.html").
