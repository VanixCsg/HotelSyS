# Migración Java Swing — Sistema Hotelero

Esta carpeta contiene la nueva aplicación de escritorio. El proyecto ASP.NET original permanece intacto. La aplicación usa la base existente `sistema_hotelero` y no crea ni altera tablas.

## Requisitos

- JDK 17 o superior
- Maven 3.9 o superior
- MySQL iniciado desde XAMPP y la base `sistema_hotelero` importada

## Configurar conexión

Al iniciar, la aplicación lee `Java/config.properties`. Si no existe, toma estas variables de entorno (útil para no guardar credenciales en el código):

- `HOTEL_DB_URL` (por defecto `jdbc:mysql://127.0.0.1:3306/sistema_hotelero?useUnicode=true&characterEncoding=UTF-8&serverTimezone=America/Panama`)
- `HOTEL_DB_USER` (por defecto `root`)
- `HOTEL_DB_PASSWORD` (por defecto vacío, como la configuración actual del ASP.NET)

También puedes copiar `config.properties.example` a `config.properties` y completar los valores locales. Las variables de entorno tienen prioridad sobre el archivo. No compartas ese archivo si contiene una contraseña. Para uso real, configura un usuario MySQL dedicado con permisos mínimos sobre `sistema_hotelero`; evita conectar la aplicación como `root`.

## Ejecutar

Desde esta carpeta:

```powershell
mvn clean package
java -jar target/sistema-hotelero-swing-1.0.0.jar
```

## Alcance actual

Incluye conexión JDBC, autenticación compatible con BCrypt, registro de último acceso y las pantallas Java Swing para Dashboard, Clientes, Habitaciones, Reservas, Disponibilidad, Servicios, Check-in, Check-out, Pagos, Reportes, Usuarios, Reglas del hotel y Mi cuenta. Las contraseñas nuevas deben tener al menos 12 caracteres, incluir letras y números y no exceder los 72 bytes UTF-8 que procesa BCrypt; las claves existentes siguen permitiendo iniciar sesión. Tras cinco intentos fallidos, el inicio de sesión aplica una espera de 30 segundos para ese nombre de usuario mientras la aplicación permanece abierta.

Los flujos migrados usan las tablas, vistas y disparadores existentes: creación, confirmación y cancelación de reservas; búsqueda por fechas y calendario de ocupación; catálogo y consumos de servicios; check-in/check-out con recargos por horario; liquidación de saldo con métodos de pago configurados; reportes por periodo y administración de usuarios/roles. La aplicación Java no crea ni modifica el esquema.

Los módulos de operación dependen de que la base `sistema_hotelero` ya esté importada y de que las tablas/vistas requeridas estén presentes. Las cuentas bancarias para transferencia son opcionales; si no se configuraron en `cuentas_banco`, ese método no se puede registrar.

## Pruebas automatizadas

El proyecto incluye pruebas JUnit 5 para reservas y mantenimiento en `src/test`. Las pruebas de integración requieren que MySQL esté iniciado y que las variables `HOTEL_DB_URL`, `HOTEL_DB_USER` y `HOTEL_DB_PASSWORD` apunten a una base compatible con el esquema del proyecto. Los datos QA de reservas se preparan desde `src/test/resources/sql/reservas_test_data.sql`; las pruebas de mantenimiento usan registros con prefijo `QA-TM-` y limpian únicamente esos registros.

Ejecuta la suite desde esta carpeta con `mvn test`. Para registrar un ciclo, usa `mvn test -Dciclo=1` o `mvn test -Dciclo=2`. Las pruebas de integración modifican datos de la base configurada; se recomienda ejecutarlas en una base de QA.

