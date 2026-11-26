# Evaluación Continua: Proceso de Aprendizaje 4 (PA4)
## Desarrollo de Aplicaciones Empresariales Avanzado (NRC 4622)

**Estudiante:** LOPEZ VEGA BRYAN JOSIEL  
**Docente:** Prof. Arnold Christian Cruzado (canolem@isil.pe)  
**Periodo:** 2026-20 (2026-II)  
**Rama de Entrega:** `feature/pa4-lopez`  

---

## 1. Finalidad y Resumen de la Evolución
Este proyecto evoluciona el ecosistema del **Sistema de Pedidos** integrando los contenidos de las sesiones 10, 11 y 12:
1. **Módulo de Revisión y Trazabilidad Transaccional:** Implementación con Spring JDBC de una transacción local atómica (`@Transactional`) para actualizar el estado del pedido (`revisado = true`) e insertar el registro de auditoría en `pedido_revision`.
2. **Integración Spring MVC + Spring JDBC:** Vista `/WEB-INF/views/supervision-pedidos.jsp` y `@Controller` `SupervisionPedidosController` con separación rigurosa de responsabilidades, soporte CSRF, roles Spring Security y patrón Post/Redirect/Get (PRG).
3. **Ampliación de `pedidos-reportes-service` (Puerto 8083):** Publicación de dos nuevos endpoints REST (`/api/v1/pedidos/revisiones` y `/api/v1/pedidos/estadisticas/revisiones`) construidos con Spring JDBC y SQL parametrizado.
4. **Cliente HTTP Resiliente:** `PedidoReporteRestClient` en `sistema-pedidos-springboot` con desacoplamiento mediante DTOs de transporte y manejo controlado de indisponibilidad remota.

---

## 2. Arquitectura de la Solución

```text
                             [ NAVEGADOR / CLIENTE WEB ]
                                          |
                                    HTTP (8081)
                                          v
                              [ Spring Security ]
                         (Roles OPERADOR / CONSULTA, CSRF)
                                          |
                                          v
                              [ DispatcherServlet ]
                                          |
                                          v
                           [ SupervisionPedidosController ]
                                   /             \
            (Escritura Transaccional)             (Consulta / Resumen HTTP)
                                 /                 \
                                v                   v
                     [ PedidoRevisionService ]     [ PedidoReporteClient ]
                                |                           |
                                v                      HTTP (8083)
                 [ PedidoRevisionJdbcRepository ]           v
                                |              [ pedidos-reportes-service ]
                                v                           |
                        (Transacción Local)                 v
                                v               [ PedidoReporteJdbcRepository ]
                             [ MySQL ]                      |
                          (BD pedidosdb)                    v
                                                        [ MySQL ]
                                                     (BD pedidosdb)
```

> **Dependencia externa de registro:** `inventario-service` (puerto 8082, SQL Server / Jakarta EE) se utiliza como dependencia externa del flujo de creación de pedidos de sesiones previas.

---

## 3. Requisitos del Sistema
- **Java:** JDK 21 o superior (probado con Java 23).
- **Maven:** Apache Maven 3.9+.
- **Base de Datos Principal:** MySQL 8.x en puerto 3306.
- **Base de Datos Externa (Opcional para registro previo):** Microsoft SQL Server en puerto 1433.

---

## 4. Variables de Entorno y Configuración

| Variable | Descripción | Valor por Defecto |
|---|---|---|
| `DB_URL` | URL JDBC de MySQL para pedidosdb | `jdbc:mysql://localhost:3306/pedidosdb?serverTimezone=America/Lima` |
| `DB_USERNAME` | Usuario MySQL para aplicación | `spedidos_app` (o `spedidos_reportes` en 8083) |
| `DB_PASSWORD` | Contraseña MySQL | `userapp_2026!` (o `ReportesDemo2026!` en 8083) |
| `PEDIDOS_OPERADOR_PASSWORD` | Contraseña del rol OPERADOR | `OperadorDemo2026!` |
| `PEDIDOS_CONSULTA_PASSWORD` | Contraseña del rol CONSULTA | `ConsultaDemo2026!` |

---

## 5. Cambios en el Esquema de Base de Datos (`pedidosdb`)

Ejecutar el script `Script_BD_usuario_MySql.sql`:

```sql
-- 1. Agregar atributo revisado a pedido (si no existe)
ALTER TABLE pedido ADD COLUMN revisado BOOLEAN NOT NULL DEFAULT FALSE;

-- 2. Crear tabla pedido_revision con integridad referencial y unicidad
CREATE TABLE IF NOT EXISTS pedido_revision (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pedido_id BIGINT NOT NULL,
    observacion VARCHAR(500) NOT NULL,
    fecha_revision TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pedido_revision_pedido FOREIGN KEY (pedido_id) REFERENCES pedido(id) ON DELETE RESTRICT,
    CONSTRAINT uk_pedido_revision_pedido UNIQUE (pedido_id)
);
```

---

## 6. Orden de Arranque Recomendado

1. **MySQL 8.x:** Iniciar servicio en puerto 3306.
2. **inventario-service (Puerto 8082):** Servicio Jakarta EE de inventario.
3. **pedidos-reportes-service (Puerto 8083):**
   ```bash
   cd "ADVANCED-BUSINESS-APPLICATION-DEVELOPMENT/Sesión 12/pedidos-reportes-service"
   mvn spring-boot:run
   ```
4. **sistema-pedidos-springboot (Puerto 8081):**
   ```bash
   cd "ADVANCED-BUSINESS-APPLICATION-DEVELOPMENT/Sesión 5/sistema-pedidos-springboot"
   mvn spring-boot:run
   ```

---

## 7. Nuevas Rutas y Endpoints

### 7.1 Módulo Web MVC (`sistema-pedidos-springboot` - Puerto 8081)
- `GET /sistema-pedidos/supervision/pedidos?estado={ALL|PENDIENTE|REVISADO}`: Vista JSP con KPIs, filtros y listado. Roles: `OPERADOR`, `CONSULTA`.
- `POST /sistema-pedidos/supervision/pedidos/{id}/revisar`: Registrar revisión con validación, PRG y flash attributes. Rol: `OPERADOR`. Requiere CSRF.

### 7.2 Microservicio REST (`pedidos-reportes-service` - Puerto 8083)
- `GET /pedidos-reportes-service/api/v1/pedidos/revisiones?estado={PENDIENTE|REVISADO}`: Lista pedidos y auditoría en JSON.
- `GET /pedidos-reportes-service/api/v1/pedidos/estadisticas/revisiones`: DTO JSON consolidado con totales y porcentaje revisado.

---

## 8. Ejemplos de Respuesta JSON

### 8.1 `GET /api/v1/pedidos/revisiones`
```json
[
  {
    "id": 1,
    "cliente": "Ana Torres",
    "productoCodigo": "LAP-001",
    "productoNombre": "Laptop Lenovo ThinkPad",
    "precioUnitario": 2500.00,
    "cantidad": 2,
    "total": 5000.00,
    "fecha": "2026-10-31T22:31:45",
    "revisado": true,
    "observacion": "Control de calidad de entrega conforme por operador",
    "fechaRevision": "2026-11-26T01:55:14"
  }
]
```

### 8.2 `GET /api/v1/pedidos/estadisticas/revisiones`
```json
{
  "totalPedidos": 5,
  "totalRevisados": 1,
  "totalPendientes": 4,
  "porcentajeRevisado": 20.0
}
```

---

## 9. Usuarios y Roles de Laboratorio

| Usuario | Contraseña | Rol Asignado | Permisos en Supervisión |
|---|---|---|---|
| `operador` | `OperadorDemo2026!` | `ROLE_OPERADOR` | Acceso a GET supervisión y ejecución de POST revisión. |
| `consulta` | `ConsultaDemo2026!` | `ROLE_CONSULTA` | Acceso de solo lectura a GET supervisión y reportes. |

---

## 10. Comandos Maven y Pruebas Automatizadas

### Compilación y ejecución de pruebas en ambos proyectos:
```bash
# 1. Probar microservicio de reportes
cd "ADVANCED-BUSINESS-APPLICATION-DEVELOPMENT/Sesión 12/pedidos-reportes-service"
mvn clean test

# 2. Probar sistema principal
cd "ADVANCED-BUSINESS-APPLICATION-DEVELOPMENT/Sesión 5/sistema-pedidos-springboot"
mvn clean test
```

### Pruebas Nuevas Destacadas (JUnit 5 + Mockito + MockMvc):
1. `PedidoRevisionTransactionalTest.debeConfirmarCommitTransaccionalAlRevisarPedidoValido`: Verifica commit atómico en dos tablas.
2. `PedidoRevisionTransactionalTest.debeEjecutarRollbackCompletoCuandoFallaLaSegundaEscritura`: Demuestra rollback total ante fallo del segundo INSERT.
3. `PedidoRevisionTransactionalTest.debeRechazarRevisionDuplicada`: Rechazo de negocio sin corromper datos.
4. `SupervisionPedidosControllerTest.debeManejarIndisponibilidadDelServicioRemotoControladamente`: Traduce caída remota a aviso en JSP sin error 500.
5. `PedidoReporteRestClientTest.debeTraducirError5xxAExcepcionNoDisponible`: Comportamiento desacoplado del cliente HTTP.
6. `PedidoReporteRevisionesIntegrationTest.debeListarRevisionesExitosamente`: Contrato REST de revisiones en puerto 8083.

### Verificación Automatizada de los 5 Casos:
```bash
python verify_pa4_cases.py
```

---

## 11. Limitaciones Técnicas y Consideraciones
- La frontera transaccional es estrictamente local a MySQL. Las llamadas HTTP a microservicios externos no forman parte de la transacción SQL local para evitar bloqueos distribuidos (2PC).
- La protección CSRF permanece habilitada en todos los formularios POST, garantizando seguridad empresarial.
