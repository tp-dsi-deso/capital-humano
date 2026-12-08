 Capital Humano — Gestión de Evaluaciones de Perfiles

Trabajo Práctico Integrador de **Diseño de Sistemas de Información (3DSI)** — UTN Facultad Regional Santa Fe (2026).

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

En una terminal, ingresar a la carpeta `api`:

- **Windows (PowerShell / CMD):**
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

## Autenticación (CU 01)

Consultores y candidatos ingresan con datos distintos y reciben respuestas distintas:

| Perfil | Endpoint | Datos de ingreso | Respuesta |
| --- | --- | --- | --- |
| Consultor (`CONSULTOR`, `ADMIN`) | `POST /auth/consultor/login` | `usuario`, `password` | Datos del consultor y su perfil |
| Candidato (`CANDIDATO`) | `POST /auth/candidato/login` | `tipoDocumento`, `nroDocumento`, `clave` (8 caracteres, la recibida al ser evaluado) | Datos del candidato y el `cuestionarioId` que debe realizar |

Ejemplos (datos del seed):

```bash
# Consultor
curl -X POST http://localhost:8080/auth/consultor/login \
  -H "Content-Type: application/json" \
  -d '{"usuario":"JPEREZ","password":"Pass5678"}'

# Candidato
curl -X POST http://localhost:8080/auth/candidato/login \
  -H "Content-Type: application/json" \
  -d '{"tipoDocumento":"DNI","nroDocumento":"39441208","clave":"NP34QR56"}'
```

Respuesta exitosa (`200`):

```json
{ "idUsuario": 2, "nombreCompleto": "Pérez, Juan", "permisos": "CONSULTOR", "exito": true, "mensaje": "Bienvenido/a, Juan.", "cuestionarioId": null }
```

Códigos de error: `400` datos inválidos (Bean Validation sobre el DTO de entrada) y `401` credenciales incorrectas (también si el cuestionario del candidato ya no está ACTIVO ni EN_PROCESO). El mensaje del `401` es genérico a propósito: no indica si falló el usuario, el documento o la clave.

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

## Documentación y diagramas (`/docs`)

- **TP 1 — Mockups de interfaz:** [TP1_MOCKUPS_Acevedo_Salomón_Savini_Privitello.pdf](docs/TP1_MOCKUPS_Acevedo_Salom%C3%B3n_Savini_Privitello.pdf)
- **TP 2 y 3 — Diagrama de clases:** [TP2y3_DIAGRAMA-DE-CLASES_Acevedo_Salomón_Savini_Privitello.pdf](docs/TP2y3_DIAGRAMA-DE-CLASES_Acevedo_Salom%C3%B3n_Savini_Privitello.pdf)
- **TP 4 — Diagrama Entidad-Relación:** [TP4_DIAGRAMA-ER_Acevedo_Salomón_Savini_Privitello.jpg](docs/TP4_DIAGRAMA-ER_Acevedo_Salom%C3%B3n_Savini_Privitello.jpg)
- **TP 5 — Diagramas de secuencia:**
  - CU 20 (Gestionar preguntas): [TP5_CU20-DIAGRAMA-SECUENCIA_Acevedo_Salomón_Savini_Privitello.png](docs/TP5_CU20-DIAGRAMA-SECUENCIA_Acevedo_Salom%C3%B3n_Savini_Privitello.png)
  - CU 21 (Dar de alta pregunta): [TP5_CU21-DIAGRAMA-SECUENCIA_Acevedo_Salomón_Savini_Privitello.png](docs/TP5_CU21-DIAGRAMA-SECUENCIA_Acevedo_Salom%C3%B3n_Savini_Privitello.png)
  - CU 25 (Evaluar candidatos): [TP5_CU25-DIAGRAMA-SECUENCIA_Acevedo_Salomón_Savini_Privitello.png](docs/TP5_CU25-DIAGRAMA-SECUENCIA_Acevedo_Salom%C3%B3n_Savini_Privitello.png)
- **TP 6 — Diagramas de secuencia y despliegue:**
  - CU 26 (Completar cuestionario): [TP6_CU26-DIAGRAMA-SECUENCIA_Acevedo_Salomón_Savini_Privitello.png](docs/TP6_CU26-DIAGRAMA-SECUENCIA_Acevedo_Salom%C3%B3n_Savini_Privitello.png)
  - CU 28 (Emitir orden de mérito): [TP6_CU28-DIAGRAMA-SECUENCIA_Acevedo_Salomón_Savini_Privitello.png](docs/TP6_CU28-DIAGRAMA-SECUENCIA_Acevedo_Salom%C3%B3n_Savini_Privitello.png)
  - Diagrama de despliegue: [TP6_DIAGRAMA-DESPLIEGUE_Acevedo_Salomón_Savini_Privitello.pdf](docs/TP6_DIAGRAMA-DESPLIEGUE_Acevedo_Salom%C3%B3n_Savini_Privitello.pdf)
 
  - Luego, los mockups hechos para diseñar el frontend fueron hechos en Figma: https://www.figma.com/design/6U7hZHvkHY53vSULQ1Gn4r/Casos-de-uso?node-id=233-21565&t=CF5UEppum2taArF4-1 
