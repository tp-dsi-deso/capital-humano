 Capital Humano — Gestión de Evaluaciones de Perfiles

Trabajo Práctico Integrador de **Desarrollo de Software** — UTN Facultad Regional Santa Fe (2026).

**Integrantes:** Acevedo, Salomón, Savini, Privitello.

Sistema web para la administración del banco de preguntas por competencias y factores, generación de evaluaciones para candidatos con claves aleatorias, resolución de cuestionarios por bloques con control de tiempo e ingresos, y emisión y exportación de órdenes de mérito.

---

## Prerrequisitos

Antes de ejecutar el proyecto, asegurarse de tener instalado:

- **Docker** y **Docker Compose** (con Docker en ejecución)
- **Java JDK 26+**
- **Node.js 20+** y **npm**

---

## Cómo ejecutar el proyecto localmente

### 1. Descargar el repositorio desde release ("Entrega TP - Capital Humano")

Descargar la versión y descomprimir, tal que quedaría un archivo llamado 'capital-humano-1.0.0'. Pararse desde la terminal en el archivo. 

```bash
cd capital-humano-1.0.0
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

Al abrir `http://localhost:3000`, la pantalla inicial permite ingresar con dos perfiles: perfil consultor y perfil candidato.

---

## Base de datos: scripts SQL (sin Hibernate)

| Script | Qué hace |
| --- | --- |
| `api/src/main/resources/schema.sql` | Crea tablas, secuencias, restricciones e índices. Es idempotente (`IF NOT EXISTS`). |
| `api/src/main/resources/data.sql` | Carga el seed (empresas, puestos, preguntas, consultores, candidatos, evaluaciones, cuestionarios, resultados). Es idempotente (`ON CONFLICT DO NOTHING`). |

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

Códigos de error (formato RFC 9457 `ProblemDetail`): `400` datos inválidos (Bean Validation), `401` credenciales incorrectas o falta de sesión activa y `403` rol sin permisos sobre la ruta solicitada.

---

## Pruebas unitarias

Desde la carpeta `api`:

```bash
# Linux / macOS / Git Bash
./mvnw test

# Windows (PowerShell / CMD)
.\mvnw.cmd test
```

Una sola clase: `./mvnw test -Dtest=GestorLoginConsultorTest`. Las pruebas usan JUnit 5 y Mockito, y no requieren base de datos.

---

## Ejecución de pruebas unitarias y cobertura de código

El proyecto utiliza **JUnit 5 y Mockito** para la ejecución de pruebas unitarias y **JaCoCo** para medir la cobertura del código.

### 1. Ejecutar las pruebas unitarias y generar el reporte de cobertura

Desde la raíz del proyecto, ejecutar el siguiente comando:

```bash
mvn clean verify
```

Este comando limpia los resultados de ejecuciones anteriores, ejecuta todas las pruebas unitarias del proyecto, recopila las métricas de cobertura y genera el reporte correspondiente.

### 2. Consultar el porcentaje de cobertura

Una vez finalizada la ejecución, el reporte HTML estará disponible en `target/site/jacoco/index.html`.

Abrir el archivo `index.html` en un navegador para visualizar los resultados de cobertura.

### 3. Métricas de cobertura

En el reporte de JaCoCo se pueden consultar distintas métricas, entre ellas se encuentra el porcentaje de instrucciones de código ejecutadas `(Instruction Coverage)` durante las pruebas para los distintos paquetes. Clickeando en los paquetes, se accede al resumen de información para cada uno de los archivos .class generados que son propios al paquete seleccionado.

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

 
  - Luego, los mockups hechos para diseñar el frontend fueron hechos en Figma: https://www.figma.com/design/6U7hZHvkHY53vSULQ1Gn4r/Casos-de-uso?node-id=233-21565&t=CF5UEppum2taArF4-1 
