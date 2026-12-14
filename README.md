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

## Reiniciar la base de datos 

Si durante las pruebas se modificaron los cuestionarios precargados (por ejemplo `ID 4`, `5`, `6`, `7` u `8`) y se desea volver al estado inicial limpio:

```bash
docker compose down -v
docker compose up -d
```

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
