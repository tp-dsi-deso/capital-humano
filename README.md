# Capital Humano — Gestión de Evaluaciones de Perfiles

Trabajo Práctico Integrador de **Desarrollo de Software** — UTN Facultad Regional Santa Fe (2026).

**Integrantes:** Acevedo, Salomón, Savini, Privitello.

Sistema web (`/api` en Spring Boot y `/frontend` en Next.js) para la autenticación por roles, alta de puestos, competencias y factores, administración del banco de preguntas (incluyendo generación asistida por IA), generación de evaluaciones con claves aleatorias, resolución de cuestionarios por bloques con control de tiempo e ingresos, y emisión y exportación de órdenes de mérito.

---

## Prerrequisitos

Antes de ejecutar el proyecto, asegurarse de tener instalado:

- **Docker** y **Docker Compose** (con Docker en ejecución)
- **Java JDK 26+**
- **Node.js 20+** y **npm**

---

## Cómo ejecutar el proyecto localmente

### 1. Obtener el repositorio

Clonar el repositorio o descargar y descomprimir el último release desde GitHub, y ubicarse en la carpeta raíz del proyecto:

```bash
git clone https://github.com/tp-dsi-deso/capital-humano.git
cd capital-humano
```

### 2. Levantar la base de datos (PostgreSQL 17)

Abrir la aplicación Docker Desktop y dejarla ejecutándose. Desde la raíz del repositorio (es decir, cumplido el paso anterior), hacer:

```bash
docker compose up -d
```

Esto inicia el contenedor `capital-humano-db` en `localhost:5432` (base `ch_db`, usuario `ch_user`, contraseña `ch_password`).

La **primera vez** (volumen vacío), PostgreSQL ejecuta automáticamente `api/src/main/resources/schema.sql` (tablas) y luego `api/src/main/resources/data.sql` (datos de prueba). Hibernate **no** crea ni modifica el esquema (`ddl-auto=none`).

### 3. Levantar el backend (Spring Boot — puerto `8080`)

#### Configuración opcional de inteligencia artificial (CU33)

Para utilizar la funcionalidad de generación de preguntas mediante
inteligencia artificial, es necesario disponer de una API Key de
Google Gemini y contar con una conexión a Internet.

**Obtención de la API Key:**

1. Ingresar a [Google AI Studio](https://aistudio.google.com/apikey).
2. Iniciar sesión con una cuenta de Google.
3. Seleccionar la opción `Create API key`.
4. Seleccionar o crear un proyecto de Google Cloud.
5. Crear y copiar la API Key obtenida.

Es posible utilizar la modalidad gratuita de Gemini, respetando los
[límites de utilización](https://aistudio.google.com/rate-limit)
establecidos por Google.

**Configuración de la API Key:**

Antes de iniciar el backend, configurar la variable de entorno
`GEMINI_API_KEY` desde la terminal:

- **Windows (PowerShell):**
  ```powershell
  $env:GEMINI_API_KEY = "TU_API_KEY"
  ```
- **Linux / macOS:**
  ```bash
  export GEMINI_API_KEY="TU_API_KEY"
  ```

Reemplazar `TU_API_KEY` por la clave obtenida anteriormente.

Por defecto, se utiliza el modelo `gemini-3.1-flash-lite`.
Opcionalmente, se puede seleccionar otro modelo compatible mediante
la variable de entorno `GEMINI_MODEL`.

**Consideraciones:**

- La API Key debe configurarse en la misma terminal desde la cual
  se iniciará el backend.
- Al cerrar la terminal, será necesario volver a configurar
  la variable de entorno.
- La API Key es confidencial y no debe incorporarse al código
  fuente ni subirse al repositorio.
- Si no se configura una API Key, el sistema podrá ejecutarse,
  pero no estará disponible la generación de preguntas mediante
  inteligencia artificial.

#### Iniciar el backend

En una terminal (la misma en la que se configuró la API Key,
si corresponde), ingresar a la carpeta `api`:

- **Windows (PowerShell):**
  ```powershell
  cd api
  .\mvnw.cmd spring-boot:run
  ```
- **Linux / macOS:**
  ```bash
  cd api
  ./mvnw spring-boot:run
  ```

### 4. Levantar el frontend (Next.js — puerto `3000`)

En una **segunda terminal**, ingresar a la carpeta `frontend`:

```bash
cd frontend
npm install
npm run dev
```

Luego abrir en el navegador: **[http://localhost:3000](http://localhost:3000)**

---

## Cómo probar los casos de uso en la aplicación

Al abrir `http://localhost:3000`, la pantalla inicial permite ingresar como **Consultor** o **Candidato** (CU 01).

### Credenciales de prueba (precargadas por `data.sql`)

| Perfil | Credenciales | Escenario |
| --- | --- | --- |
| Consultor | `MGONZALEZ` / `Pass1234`, `JPEREZ` / `Pass5678`, `LRODRIGUEZ` / `Pass9012` | Acceso a todos los módulos de gestión |
| Candidato | `DNI 39441208` / clave `NP34QR56` | Cuestionario `#4` (`ACTIVO`, iniciar desde cero) |
| Candidato | `DNI 41203891` / clave `ST78UV92` | Cuestionario `#5` (`EN_PROCESO`, 1/3 accesos, reanudar) |
| Candidato | `DNI 38123456` / clave `AB12CD34` | Cuestionario `#1` (`COMPLETO`, ya finalizado) |
| Candidato | `DNI 37812340` / clave `WX23YZ45` | Cuestionario `#6` (3/3 accesos, cierre por exceso) |
| Candidato | `DNI 36509112` / clave `BC67DF89` | Cuestionario `#7` (vencido en proceso) |
| Candidato | `DNI 38904512` / clave `GH34JK56` | Cuestionario `#8` (activo vencido, sin contestar) |

### Pantallas principales del frontend

- `/` — Login de consultor y candidato (CU 01) y `/salir` para cierre de sesión.
- `/consultor` — Menú principal del consultor.
- `/puestos` y `/puestos/alta` — Gestor de puestos (búsqueda en desarrollo) y alta de puesto con competencias requeridas (CU 09).
- `/competencias` y `/competencias/alta` — Gestor de competencias (búsqueda en desarrollo) y alta de competencia con factores ordenados (CU 13 / CU 17).
- `/preguntas`, `/preguntas/alta` y `/preguntas/[id]/editar` — Gestión del banco de preguntas (CU 20–23) y botón **Generar con IA** en el alta (CU 33).
- `/evaluar-candidatos` — Generación de evaluaciones y exportación de claves PDF/Excel (CU 25).
- `/orden-merito` — Cálculo, detalle por candidato y exportación PDF/Excel del orden de mérito (CU 28).
- `/cuestionario/[id]` — Resolución por bloques del cuestionario del candidato (CU 26).

---

## Base de datos: scripts SQL (sin Hibernate)

| Script | Qué hace |
| --- | --- |
| `api/src/main/resources/schema.sql` | Crea tablas, secuencias, restricciones e índices. Es idempotente (`IF NOT EXISTS`). |
| `api/src/main/resources/data.sql` | Carga el seed (empresas, competencias, factores, puestos, preguntas, consultores, candidatos, evaluaciones, cuestionarios y resultados). Es idempotente (`ON CONFLICT DO NOTHING`). |

Orden de ejecución: **primero `schema.sql`, después `data.sql`**.

### Opción A — Recarga completa con Docker (borra todo y vuelve al estado inicial)

Es la forma recomendada si se modificaron los cuestionarios precargados (por ejemplo `ID 4`, `5`, `6`, `7` u `8`):

```bash
docker compose down -v
docker compose up -d
```

### Opción B — Ejecutar los scripts a mano sobre el contenedor en marcha

El contenedor `capital-humano-db` debe estar corriendo (`docker compose up -d`).

**Solo ejecutar el seed `data.sql`** (las tablas ya existen):

- **Git Bash / Linux / macOS:**
  ```bash
  docker exec -i capital-humano-db psql -U ch_user -d ch_db -v ON_ERROR_STOP=1 < api/src/main/resources/data.sql
  ```
- **Windows (PowerShell / CMD):**
  ```powershell
  cmd /c "docker exec -i capital-humano-db psql -U ch_user -d ch_db -v ON_ERROR_STOP=1 < api\src\main\resources\data.sql"
  ```

**Reconstruir todo sin borrar el volumen** (esquema + seed desde cero):

```bash
docker exec -i capital-humano-db psql -U ch_user -d ch_db -c "DROP SCHEMA public CASCADE; CREATE SCHEMA public;"
docker exec -i capital-humano-db psql -U ch_user -d ch_db -v ON_ERROR_STOP=1 < api/src/main/resources/schema.sql
docker exec -i capital-humano-db psql -U ch_user -d ch_db -v ON_ERROR_STOP=1 < api/src/main/resources/data.sql
```

> En PowerShell/CMD reemplazar cada `docker exec ... < archivo` por `cmd /c "docker exec ... < ruta\archivo.sql"` como en el ejemplo anterior (PowerShell no soporta el operador `<`).

> Si el volumen `pgdata` ya existía de una versión anterior (esquema creado por Hibernate), Docker no vuelve a ejecutar los scripts de inicio: usar la Opción A o la reconstrucción de la Opción B.

---

## Autenticación (CU 01) y Spring Security

La API utiliza **Spring Security** con sesiones HTTP (`JSESSIONID`), control de acceso por roles (`CONSULTOR`, `CANDIDATO`) y contraseñas de consultores cifradas con **BCrypt** en `data.sql`.

> **Importante tras actualizar a BCrypt:** si ya existía un volumen Docker previo de PostgreSQL con contraseñas en texto plano y `VARCHAR(20)`, recrearlo con `docker compose down -v && docker compose up -d` antes de iniciar sesión.

| Operación | Endpoint | Datos / Acceso | Respuesta |
| --- | --- | --- | --- |
| Login consultor (`CONSULTOR`) | `POST /auth/consultor/login` | `usuario`, `password` (público) | Datos del consultor (`usuarioIdLdap`, `permisos`) + cookie `JSESSIONID` |
| Login candidato (`CANDIDATO`) | `POST /auth/candidato/login` | `tipoDocumento`, `nroDocumento`, `clave` (8 caracteres, público) | Datos del candidato y `cuestionarioId` (en cualquier estado; CU 26 gestiona cierres/vencimientos) + cookie `JSESSIONID` |
| Consultar sesión activa | `GET /auth/me` | Requiere sesión (`JSESSIONID`) | Datos de sesión del usuario autenticado (`200`) o `401` |
| Cerrar sesión | `POST /auth/logout` | Público | Invalida la sesión HTTP (`204 No Content`) |

Reglas de autorización por ruta:
- `/cuestionarios/**` requiere rol `CANDIDATO`.
- `/preguntas/**`, `/evaluaciones/**`, `/orden-merito/**`, `/candidatos/**`, `/puestos/**` y `/competencias/**` requieren rol `CONSULTOR`.

Ejemplos con `curl` guardando y reutilizando la cookie de sesión (`-c` / `-b`, datos del seed):

```bash
# Consultor (seed: MGONZALEZ/Pass1234, JPEREZ/Pass5678, LRODRIGUEZ/Pass9012)
curl -c cookies.txt -X POST http://localhost:8080/auth/consultor/login \
  -H "Content-Type: application/json" \
  -d '{"usuario":"JPEREZ","password":"Pass5678"}'

# Consultar sesión activa con la cookie recibida
curl -b cookies.txt http://localhost:8080/auth/me

# Candidato
curl -c cookies_cand.txt -X POST http://localhost:8080/auth/candidato/login \
  -H "Content-Type: application/json" \
  -d '{"tipoDocumento":"DNI","nroDocumento":"39441208","clave":"NP34QR56"}'
```

Respuesta exitosa (`200`):

```json
{ "idUsuario": 2, "nombreCompleto": "Pérez, Juan", "permisos": "CONSULTOR", "exito": true, "mensaje": "Bienvenido/a, Juan.", "cuestionarioId": null, "usuarioIdLdap": "JPEREZ" }
```

Códigos de error (formato RFC 9457 `ProblemDetail`): `400` datos inválidos (Bean Validation), `401` credenciales incorrectas o falta de sesión activa, `403` rol sin permisos o cuestionario cerrado, `404` recurso inexistente, `409` conflicto/regla de negocio (por ejemplo, duplicados) y `502` error del servicio externo de IA.

---

## Endpoints de la API por caso de uso

Todas las rutas (salvo login y logout) requieren la cookie de sesión `JSESSIONID` obtenida en CU 01. Las operaciones de escritura y auditoría del consultor también envían el header `X-Usuario-Ldap` (por ejemplo, `JPEREZ`). Base local: `http://localhost:8080`.

*(Nota: CU 06 — Importar candidatos cuenta con su lógica en `GestorImportacionCandidatos`, pero actualmente no expone un controlador REST ni pantalla en el frontend.)*

| CU | Rol | Método y endpoint | Parámetros / Notas |
| --- | --- | --- | --- |
| CU 09 | `CONSULTOR` | `GET /puestos/empresas` | Lista empresas activas (`200`) |
| CU 09 | `CONSULTOR` | `POST /puestos` | Alta de puesto y competencias (`201`) |
| CU 13 / 17 | `CONSULTOR` | `POST /competencias` | Alta de competencia y factores ordenados (`201`) |
| CU 20 | `CONSULTOR` | `GET /preguntas` | Filtros opcionales: `competencia`, `factor`, `nombre`, `estados` (`200`) |
| CU 20 / 21 | `CONSULTOR` | `GET /preguntas/competencias` | Lista competencias activas (`200`) |
| CU 20 / 21 | `CONSULTOR` | `GET /preguntas/competencias/{competenciaId}/factores` | Lista factores activos de una competencia (`200`) |
| CU 20 / 22 | `CONSULTOR` | `GET /preguntas/{id}` | Detalle de pregunta y opciones (`200`) |
| CU 21 | `CONSULTOR` | `POST /preguntas` | Alta de pregunta con opciones ponderadas (`201`) |
| CU 22 | `CONSULTOR` | `PUT /preguntas/{id}` | Modificación de pregunta libre (`200`) |
| CU 23 | `CONSULTOR` | `DELETE /preguntas/{id}` | Baja lógica de pregunta libre (`204`) |
| CU 33 | `CONSULTOR` | `POST /preguntas/generar-ia` | Genera propuesta con Gemini sin persistir (`200`) |
| CU 25 | `CONSULTOR` | `GET /evaluaciones/candidatos` | Filtros opcionales: `apellido`, `nombre`, `nroCandidato`, `estados` (`200`) |
| CU 25 | `CONSULTOR` | `GET /evaluaciones/puestos` | Lista puestos para evaluar (`200`) |
| CU 25 | `CONSULTOR` | `GET /evaluaciones/puestos/{puestoId}` | Detalle y competencias de un puesto (`200`) |
| CU 25 | `CONSULTOR` | `POST /evaluaciones` | Genera evaluación y cuestionarios (`201`) |
| CU 25 | `CONSULTOR` | `GET /evaluaciones/{evaluacionId}/exportar` | Query `formato=PDF\|EXCEL` (default `EXCEL`) |
| CU 25 | `CONSULTOR` | `GET /evaluaciones/ultima` | Última evaluación del consultor (`200` o `204`) |
| CU 26 | `CANDIDATO` | `GET /cuestionarios/{id}/estado-sesion` | Estado del cuestionario sin consumir acceso (`200`) |
| CU 26 | `CANDIDATO` | `POST /cuestionarios/{id}/iniciar` | Inicia cuestionario activo y devuelve primer bloque (`200`) |
| CU 26 | `CANDIDATO` | `POST /cuestionarios/{id}/reanudar` | Reanuda cuestionario en proceso (`200`) |
| CU 26 | `CANDIDATO` | `GET /cuestionarios/{id}/bloque-actual` | Bloque pendiente actual sin consumir acceso (`200`) |
| CU 26 | `CANDIDATO` | `POST /cuestionarios/{id}/bloques/{nroBloque}/respuestas` | Guarda respuestas del bloque (`200`) |
| CU 26 | `CANDIDATO` | `POST /cuestionarios/{id}/expirar` | Registra cierre por tiempo agotado (`200`) |
| CU 28 | `CONSULTOR` | `GET /orden-merito/puestos` | Filtros opcionales: `codigo`, `nombre`, `empresa` (`200`) |
| CU 28 | `CONSULTOR` | `GET /orden-merito/puestos/{id}/evaluaciones` | Evaluaciones disponibles del puesto (`200`) |
| CU 28 | `CONSULTOR` | `GET /orden-merito/calcular` | Requeridos: `puestoId`, `evaluaciones` (ej. `1,3`) (`200`) |
| CU 28 | `CONSULTOR` | `GET /orden-merito/candidatos/{id}/detalle` | Requerido: `evaluaciones` (`200`) |
| CU 28 | `CONSULTOR` | `GET /orden-merito/exportar` | `puestoId`, `evaluaciones`, `formato=PDF\|EXCEL` (default `PDF`) |

### Ejemplos de prueba con `curl`

Reutilizando `cookies.txt` (consultor) y `cookies_cand.txt` (candidato) generados en el paso de CU 01:

```bash
# CU 09 — Listar empresas y crear un puesto
curl -b cookies.txt http://localhost:8080/puestos/empresas
curl -b cookies.txt -X POST http://localhost:8080/puestos \
  -H "Content-Type: application/json" -H "X-Usuario-Ldap: JPEREZ" \
  -d '{"nombre":"Analista QA","descripcion":"Pruebas funcionales y automatizadas.","empresaId":1,"competencias":[{"competenciaId":1,"puntajeMinimo":7}]}'

# CU 13 / 17 — Crear una competencia con factores
curl -b cookies.txt -X POST http://localhost:8080/competencias \
  -H "Content-Type: application/json" -H "X-Usuario-Ldap: JPEREZ" \
  -d '{"nombre":"Comunicacion efectiva","descripcion":"Claridad oral y escrita.","factores":[{"nombre":"Escucha activa","descripcion":"Atiende y valida los planteos del equipo."}]}'

# CU 20 y CU 33 — Buscar preguntas y generar propuesta con IA (requiere GEMINI_API_KEY)
curl -b cookies.txt "http://localhost:8080/preguntas?competencia=Liderazgo&estados=LIBRE"
curl -b cookies.txt -X POST http://localhost:8080/preguntas/generar-ia \
  -H "Content-Type: application/json" -H "X-Usuario-Ldap: JPEREZ" \
  -d '{"competenciaId":1,"factorId":1}'

# CU 25 — Generar evaluación para candidatos disponibles del seed
curl -b cookies.txt -X POST http://localhost:8080/evaluaciones \
  -H "Content-Type: application/json" -H "X-Usuario-Ldap: JPEREZ" \
  -d '{"puestoId":1,"candidatosNros":[16,17]}'

# CU 26 — Consultar estado e iniciar el cuestionario #4 (como candidato)
curl -b cookies_cand.txt http://localhost:8080/cuestionarios/4/estado-sesion
curl -b cookies_cand.txt -X POST http://localhost:8080/cuestionarios/4/iniciar

# CU 28 — Calcular orden de mérito y exportar PDF
curl -b cookies.txt -H "X-Usuario-Ldap: JPEREZ" "http://localhost:8080/orden-merito/calcular?puestoId=1&evaluaciones=1,3"
curl -b cookies.txt -H "X-Usuario-Ldap: JPEREZ" -o orden.pdf "http://localhost:8080/orden-merito/exportar?puestoId=1&evaluaciones=1,3&formato=PDF"
```

---

## Pruebas unitarias y cobertura de código

El backend utiliza **JUnit 5** y **Mockito** para las pruebas y **JaCoCo** para generar el reporte de cobertura. Ejecutar los comandos siempre **desde la carpeta `api/`** (donde se encuentra `pom.xml`):

```bash
# Linux / macOS / Git Bash — solo tests
./mvnw test

# Windows (PowerShell / CMD) — solo tests
.\mvnw.cmd test

# Una sola clase de test
.\mvnw.cmd test -Dtest=GestorLoginConsultorTest

# Ejecutar tests y generar reporte de cobertura JaCoCo
.\mvnw.cmd clean verify   # en Linux/macOS: ./mvnw clean verify
```

> Las pruebas unitarias y `@WebMvcTest` no requieren base de datos; únicamente `CapitalHumanoApplicationTests` levanta el contexto completo contra PostgreSQL.

Una vez finalizado `verify`, abrir el reporte HTML en **`api/target/site/jacoco/index.html`**. Allí se visualizan porcentajes de cobertura por paquete (instrucciones, ramas, líneas, métodos y clases) y, al hacer clic en cada clase, el detalle línea por línea.

---

## Documentación y diagramas (`/docs`)

- **Mockups de interfaz (elaborados para una etapa temprana de diseño):** [MOCKUPS_Acevedo_Salomón_Savini_Privitello.pdf](docs/MOCKUPS_Acevedo_Salom%C3%B3n_Savini_Privitello.pdf)
- **Diagrama de clases:** [DIAGRAMA-DE-CLASES_Acevedo_Salomón_Savini_Privitello.pdf](docs/DIAGRAMA-DE-CLASES_Acevedo_Salom%C3%B3n_Savini_Privitello.pdf)
- **Diagrama Entidad-Relación:** [DIAGRAMA-ER_Acevedo_Salomón_Savini_Privitello.jpg](docs/DIAGRAMA-ER_Acevedo_Salom%C3%B3n_Savini_Privitello.jpg)
- **Diagrama de tablas (generado por la herramienta DBeaver a partir de la Base de Datos):** [DIAGRAMA-TABLAS_Acevedo_Salomón_Savini_Privitello.png](docs/DIAGRAMA-TABLAS_Acevedo_Salom%C3%B3n_Savini_Privitello.png)
- **Diagramas de secuencia (requeridos por la cátedra de DSI):**
  - CU 20 (Gestionar preguntas): [CU20-DIAGRAMA-SECUENCIA_Acevedo_Salomón_Savini_Privitello.png](docs/CU20-DIAGRAMA-SECUENCIA_Acevedo_Salom%C3%B3n_Savini_Privitello.png)
  - CU 21 (Dar de alta pregunta): [CU21-DIAGRAMA-SECUENCIA_Acevedo_Salomón_Savini_Privitello.png](docs/CU21-DIAGRAMA-SECUENCIA_Acevedo_Salom%C3%B3n_Savini_Privitello.png)
  - CU 25 (Evaluar candidatos): [CU25-DIAGRAMA-SECUENCIA_Acevedo_Salomón_Savini_Privitello.png](docs/CU25-DIAGRAMA-SECUENCIA_Acevedo_Salom%C3%B3n_Savini_Privitello.png)
  - CU 26 (Completar cuestionario): [CU26-DIAGRAMA-SECUENCIA_Acevedo_Salomón_Savini_Privitello.png](docs/CU26-DIAGRAMA-SECUENCIA_Acevedo_Salom%C3%B3n_Savini_Privitello.png)
  - CU 28 (Emitir orden de mérito): [CU28-DIAGRAMA-SECUENCIA_Acevedo_Salomón_Savini_Privitello.png](docs/CU28-DIAGRAMA-SECUENCIA_Acevedo_Salom%C3%B3n_Savini_Privitello.png)
- **Diagrama de despliegue:** [DIAGRAMA-DESPLIEGUE_Acevedo_Salomón_Savini_Privitello.pdf](docs/DIAGRAMA-DESPLIEGUE_Acevedo_Salom%C3%B3n_Savini_Privitello.pdf)
- **Mockups del frontend (Figma):** [Casos de uso en Figma](https://www.figma.com/design/6U7hZHvkHY53vSULQ1Gn4r/Casos-de-uso?node-id=233-21565&t=CF5UEppum2taArF4-1)
