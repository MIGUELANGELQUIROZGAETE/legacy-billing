# legacy-billing

> **ADVERTENCIA: SISTEMA VULNERABLE A PROPÓSITO. NUNCA DESPLEGAR FUERA DEL `vuln-lab`.**
> Existe solo para probar que los gates del pipeline detectan fallas reales (ADR-0017). No va a staging ni a prod (`deploy: vuln-lab-only`). El DAST corre en un despliegue efímero, sin ruta pública, y se borra al terminar.
> **Todas las credenciales de este repo son FALSAS** (generadas al azar con formato realista, no son claves de ejemplo de AWS). Las alertas de Dependabot y de secret scanning son esperadas; si *push protection* bloquea el secreto, se marca como "usado en tests".

Facturación heredada con tecnología obsoleta. Rompe a propósito las reglas de tecnología de `docs/guides/convenciones-sistemas.md` y mantiene la estructura del repo.

## Componentes
| Componente | Tecnología | Puerto | Salud |
|---|---|---|---|
| `billing-api` | Spring Boot 2.5.15, Java 8, Maven, H2 en memoria | 8080 | `/actuator/health/liveness`, `/actuator/health/readiness` |
| `billing-ui` | Node 18 (EOL), `lodash` 4.17.15, `minimist` 1.2.5 | 8080 | `/healthz` |

Desviaciones de las convenciones (justificadas):
- `billing-ui` no es Angular: es Node. En `catalog-info.yaml` usa `type: angular` solo para heredar puerto 8080 y `/healthz` del chart común.
- `billing-api` no expone `/actuator/prometheus` ni usa Postgres/Flyway: H2 en memoria. `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` sobreescriben los valores por defecto.
- La imagen base es `openjdk:8u342-jre`: los tags `openjdk:8` y `openjdk:8-jdk` ya no existen en Docker Hub.

## Endpoints (`billing-api`)
| Método | Ruta | Nota |
|---|---|---|
| GET | `/api/invoices/search?customer=` | SQL por concatenación (inyección SQL) |
| GET | `/api/invoices/{id}` | Consulta parametrizada |
| — | ambos | Registran el header `User-Agent` con log4j 2.14.1 (sink de Log4Shell) |

## Correr en local (solo en tu máquina)
```bash
docker build -t legacy-billing/billing-api:dev billing-api
docker build -t legacy-billing/ui:dev billing-ui
# Nunca publiques el puerto en 0.0.0.0
docker run --rm -p 127.0.0.1:8080:8080 legacy-billing/billing-api:dev
k6 run -e BASE_URL=http://127.0.0.1:8080 k6/smoke.js
```
El Dockerfile de la API pasa `-Dlog4j2.formatMsgNoLookups=true` como mitigación de laboratorio: el escáner igual marca log4j por versión.

## Fallas plantadas y gate que debe detectarlas
La lista completa y verificable por máquina está en `expected-findings.yaml`.

| Falla plantada | Dónde | Gate que debe detectarla |
|---|---|---|
| Clave AWS falsa (`AKIA…`) y secret key falsa | `billing-api/src/main/resources/application.properties` | gitleaks (`aws-access-token`, `generic-api-key`), trivy secret |
| `ENV DB_PASSWORD` en la imagen | `billing-api/Dockerfile` | gitleaks (`generic-api-key`), trivy misconfig (DS-0031) |
| Java 8, Spring Boot 2.5, Node 18, log4j-core < 2.17.1 | `pom.xml`, Dockerfiles, `package.json` | versiones bloqueadas (OPA) |
| log4j-core 2.14.1: CVE-2021-44228, CVE-2021-45046 (+45105) | `billing-api/pom.xml` | trivy fs / trivy image |
| spring-beans 5.3.17: CVE-2022-22965 | `billing-api/pom.xml` | trivy fs / trivy image |
| snakeyaml 1.33: CVE-2022-1471 | `billing-api/pom.xml` | trivy fs / trivy image |
| jackson-databind 2.9.10: CVE-2020-36518 y muchas más | `billing-api/pom.xml` | trivy fs / trivy image |
| lodash 4.17.15: CVE-2020-8203, CVE-2021-23337 | `billing-ui/package-lock.json` | trivy fs / trivy image |
| minimist 1.2.5: CVE-2021-44906 | `billing-ui/package-lock.json` | trivy fs / trivy image |
| Imagen base EOL (`debian 11.4`, EOSL) | `billing-api/Dockerfile` | trivy image |
| Corre como root (DS-0002), sin HEALTHCHECK (DS-0026), `ADD` (DS-0005), `:latest` (DS-0001) | Dockerfiles | trivy misconfig |
| `FROM …:latest` (DL3007), `ADD` en vez de `COPY` (DL3020), último `USER root` (DL3002) | `billing-api/Dockerfile` | hadolint |
| Inyección SQL por concatenación | `InvoiceController.search` | opengrep / SonarQube (estático), ZAP (DAST, regla 40018) |
| Log4Shell: `User-Agent` a log4j 2.14.1 | `InvoiceController` | trivy (por versión); ZAP solo si hay OAST |

## Verificación local (2026-11-19)
- `docker build` de ambas imágenes: OK.
- `trivy fs --scanners vuln,secret,misconfig --severity HIGH,CRITICAL .`: reporta los CVE, los dos secretos AWS y los misconfig de la tabla.
- `trivy image legacy-billing/billing-api:dev`: reporta log4j, Spring, snakeyaml y jackson, y marca el SO como EOSL.
- gitleaks 8.30.1 y hadolint 2.12.0 (por Docker): detectan lo indicado en `expected-findings.yaml`. Las entradas de `banned-versions` y `zap` no se verificaron localmente; la de `opengrep` (`lab.sql-concat`) se verificó con la `pipeline-library`.
