# Manicero

Aplicación móvil Android para **Tienda OYL**, un emprendimiento de venta de frutos secos, semillas y deshidratados. Proyecto de la asignatura DSY1105 Desarrollo de Aplicaciones Móviles, Evaluaciones Parcial 4 y 5.

La app se conecta a un backend propio de tres microservicios Spring Boot con base de datos PostgreSQL, y consume además una API pública de clima.

## Integrantes

- Luciano Diaz
- Luciano Roca

## Problema que resuelve

La tienda gestiona su stock de forma manual entre el local físico y sus canales en línea. Esto produce descuadres y ventas de productos agotados. La app centraliza el catálogo, los pedidos y el control de inventario, y el backend mantiene una sola fuente de verdad para todos los usuarios.

## Funcionalidades

**Cliente**

- Registro e inicio de sesión contra el microservicio de usuarios, con validación por campo, íconos y mensajes de error.
- Catálogo por categorías con búsqueda y filtros.
- Detalle de producto con selector de cantidad y control de stock.
- Carrito por cliente, guardado en Room.
- Confirmación de pedido: el servidor calcula el total y descuenta el stock.
- Historial de pedidos con filtro por estado y cancelación de pedidos pendientes.
- Escáner QR de productos con CameraX y ML Kit.
- Mapa de tiendas y puntos de retiro, con ubicación del usuario.
- Clima actual de la tienda, obtenido de una API pública.
- Notificaciones del sistema con permiso de Android.

**Administrador**

- Gestión de productos: crear, editar, activar, desactivar y eliminar.
- Gestión de inventario con entradas y salidas, y alerta de stock bajo.
- Cambio de estado de los pedidos recibidos.

## Arquitectura

```
App Android (Kotlin, Compose, MVVM)
  ├── Room (local): carrito, notificaciones, caché de productos y pedidos, sesión
  ├── Retrofit ──► ms-usuarios   (puerto 8081)
  ├── Retrofit ──► ms-productos  (puerto 8082)
  ├── Retrofit ──► ms-pedidos    (puerto 8083) ──► ms-productos
  └── Retrofit ──► API pública Open-Meteo (clima)

PostgreSQL en Docker (puerto 5433): manicero_usuarios, manicero_productos, manicero_pedidos
```

- **Almacenamiento local (Room):** lo propio de cada dispositivo (carrito, notificaciones, sesión) y una caché de productos y pedidos para que la app muestre datos aunque la conexión sea lenta.
- **Almacenamiento externo (PostgreSQL):** lo compartido entre usuarios (usuarios, productos, pedidos).
- **Seguridad de claves:** la app envía el resumen SHA-256 de la clave y el servidor lo vuelve a cifrar con BCrypt antes de guardarlo.
- **Comunicación entre microservicios:** `ms-pedidos` consulta nombre y precio a `ms-productos` y le descuenta el stock al crear un pedido. Si el descuento falla a medias, devuelve el stock ya descontado.

### Estructura del proyecto

```
app/                          App móvil
  src/main/java/.../model       Entidades y estados
  src/main/java/.../data        Room, DAOs y utilidades
  src/main/java/.../data/remote Servicios Retrofit y DTOs
  src/main/java/.../repository  Acceso a los datos
  src/main/java/.../viewmodel   Estado y validaciones
  src/main/java/.../view        Pantallas Compose
  src/main/java/.../navigation  Rutas y barra inferior
  src/test/                     Pruebas unitarias
  keystore/manicero-demo.jks    Llave de firma
backend/                      Microservicios Spring Boot
  ms-usuarios/ ms-productos/ ms-pedidos/
  docker-compose.yml  init.sql
apk/manicero-release.apk      APK firmado
docs/                         Capturas de la firma
```

## Endpoints

### Microservicios propios

**ms-usuarios** (`http://localhost:8081`)

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/usuarios` | Lista usuarios |
| GET | `/api/usuarios/{id}` | Obtiene un usuario |
| POST | `/api/usuarios` | Registra un usuario |
| POST | `/api/usuarios/login` | Inicia sesión con alias y clave |
| PUT | `/api/usuarios/{id}` | Actualiza un usuario |
| DELETE | `/api/usuarios/{id}` | Elimina un usuario |

**ms-productos** (`http://localhost:8082`)

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/productos?categoria=` | Lista productos, con filtro opcional |
| GET | `/api/productos/{id}` | Obtiene un producto |
| GET | `/api/productos/qr/{codigo}` | Busca por código QR |
| POST | `/api/productos` | Crea un producto |
| PUT | `/api/productos/{id}` | Actualiza un producto |
| PATCH | `/api/productos/{id}/stock?delta=` | Suma o resta stock |
| DELETE | `/api/productos/{id}` | Elimina un producto |

**ms-pedidos** (`http://localhost:8083`)

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/pedidos?usuarioId=` | Lista pedidos, con filtro opcional |
| GET | `/api/pedidos/{id}` | Obtiene un pedido |
| POST | `/api/pedidos` | Crea un pedido y descuenta stock |
| PATCH | `/api/pedidos/{id}/estado?estado=` | Cambia el estado |
| DELETE | `/api/pedidos/{id}` | Cancela un pedido pendiente y devuelve el stock |

### API externa

**Open-Meteo** (pública, sin llave)

```
GET https://api.open-meteo.com/v1/forecast?latitude={lat}&longitude={lon}&current=temperature_2m,weather_code
```

Se consume con Retrofit (`ClimaApiService`) y se muestra en la pantalla de inicio. Es independiente de los microservicios propios.

## Pasos para ejecutar

**Requisitos:** Android Studio, JDK 21 o superior, Maven 3.9 o superior y Docker Desktop.

1. **Clonar el repositorio** y abrir la carpeta en Android Studio.
2. **Levantar la base de datos:**

   ```
   cd backend
   docker compose up -d
   ```

   PostgreSQL queda en el puerto 5433 y crea las tres bases de datos.

3. **Levantar los microservicios**, cada uno en su propia terminal. Primero `ms-productos`:

   ```
   cd backend\ms-productos
   mvn spring-boot:run
   ```

   Luego:

   ```
   cd backend\ms-usuarios
   mvn spring-boot:run
   ```

   ```
   cd backend\ms-pedidos
   mvn spring-boot:run
   ```

   El usuario administrador se crea automáticamente al iniciar `ms-usuarios`.

4. **Ejecutar la app** en un emulador con el botón Run. El emulador llega al backend en `10.0.2.2`. Si usas un celular físico, cambia `HOST` en `RetrofitBackend.kt` por la IP de tu PC en la red Wi-Fi.
5. Conceder los permisos de cámara, ubicación y notificaciones cuando se soliciten.

### Cuentas y datos de prueba

- Administrador: alias `admin`, contraseña `admin123`.
- Clientes: se crean desde la pantalla de registro.
- Códigos QR de prueba: `OYL-001` a `OYL-006`. Los productos de ejemplo se cargan solos la primera vez que la app encuentra el servidor vacío.

### Pruebas unitarias

```
.\gradlew.bat testDebugUnitTest
.\gradlew.bat createDebugUnitTestCoverageReport
```

El reporte queda en `app/build/reports/coverage/test/debug/index.html`. Pruebas con JUnit, MockK y Kotest sobre ViewModels y repositorios. Cobertura actual: `repository` 90% y `viewmodel` 87%.

## APK firmado y llave

- **APK firmado:** `apk/manicero-release.apk`
- **Llave (.jks):** `app/keystore/manicero-demo.jks` (alias `manicero`, contraseña `manicero123`, llave de uso académico)
- **Configuración:** bloque `signingConfigs` en `app/build.gradle.kts`
- **Generar de nuevo:** `.\gradlew.bat assembleRelease`, que deja el archivo en `app/build/outputs/apk/release/app-release.apk`

Capturas de la verificación de la firma:

![APK firmado](docs/cap-apk-firmado.png)
![Llave jks](docs/cap-jks.png)

## Recursos nativos

- Cámara, para leer códigos QR.
- Ubicación, para mostrar la posición del usuario en el mapa.
- Notificaciones del sistema.

## Trabajo colaborativo

- **Commits por integrante:** [Github](https://github.com/Laxar-AKA-Laxar/Manicero2)
- **Planificación en Trello:** [TRELLO](https://trello.com/b/HCSTDHvH/app-manicero)

Si la app no conecta con los microservicios en el emulador, ejecutar:
adb reverse tcp:8081 tcp:8081
adb reverse tcp:8082 tcp:8082
adb reverse tcp:8083 tcp:8083
y cambiar HOST en RetrofitBackend.kt a "http://127.0.0.1".

Todos los datos de la app son ficticios.
