# Parqueadero El Cacique

Aplicación de escritorio en **Java + JavaFX** desarrollada con arquitectura en capas y principios de Programación Orientada a Objetos para el control de cupos, tarifas, convenio eléctrico, persistencia en archivos de texto y cierre de caja diario.

## Requisitos
- **Java 17** o superior
- **Maven 3.8+** (o Maven integrado en IntelliJ IDEA)

## Cómo ejecutar
Desde la terminal en la raíz del proyecto o desde una configuración de ejecución **Maven** en IntelliJ IDEA:

```bash
mvn clean javafx:run
```

Para ejecutar las pruebas de verificación:

```bash
mvn test
```

## Estructura del proyecto (`com.elcacique.parking`)
- `entities`: `Vehicle` (clase abstracta), `Chargeable` (interfaz del convenio eléctrico), `Car`, `Suv`, `Motorcycle`, `ElectricCar`, `ElectricMotorcycle`, `ParkingTicket`, `BillingDetail`, `DailyClosure`, `LoadResult` y enums.
- `exceptions`: `ParkingException` y excepciones propias del negocio.
- `repositories`: persistencia en `datos/tickets.csv`, `datos/errores.log` y `datos/cierre_AAAA-MM-DD.txt`.
- `services`: `PlateValidator`, `TariffCalculator`, `IParkingService` y `ParkingServiceImpl`.
- `ui`: `MainView` (interfaz gráfica JavaFX en español) y `Main`.
