# Bus Travel Booking Management System

A college mini-project: a full-stack bus ticket booking app built with **Spring Boot 3, Spring Data JPA, MySQL** and a **Bootstrap 5 + Vanilla JavaScript** frontend. Bookings use a visual seat map and each bus has its own managed fare.

## 1. Introduction
Admins can configure a fare per bus, book a seat from a live seat map, view, edit and cancel tickets, and search bookings by route, travel date or passenger. Passengers choose male or female; paired seats beside one another are restricted to the same gender. A database constraint plus service-layer checks guarantee that the same seat is never sold twice for the same bus on the same date.

## 2. Objectives
- Implement a clean 4-layer Spring Boot REST API.
- Persist data in MySQL through JPA (no mock data).
- Enforce business rules (seat range, dates, duplicate seats).
- Provide a responsive dashboard that talks to the API using `fetch()`.

## 3. Technologies
JDK 17 · Spring Boot 3.3.5 · Maven · Spring Data JPA/Hibernate · MySQL 8 · HTML5/CSS3 · Bootstrap 5 · Vanilla JS · JUnit 5 + Mockito · Postman

## 4. Architecture (4 layers)
```
Browser (index.html + app.js)
   │ fetch() JSON
Layer 1  BusBookingController      REST endpoints, request/response, status codes
Layer 2  Services                  validation, bus fares, duplicate-seat check
Layer 3  Repositories              Spring Data JPA (JpaRepository)
Layer 4  MySQL  bus_booking_db.BusBookings + BusFares
```
Support classes: `BusBooking` (entity), `BusBookingDTO`, `BusBookingMapper`, `GlobalExceptionHandler` + custom exceptions.

## 5. Database design
Table `BusFares`: BusNumber (PK), FarePerSeat DECIMAL(10,2). Each bus has one current fare; the fare is applied by the server to every new or updated booking for that bus.
Table `BusBookings`: BookingID (PK, AUTO_INCREMENT), PassengerName VARCHAR(100), PassengerGender VARCHAR(10) NULL, BusNumber VARCHAR(20), Source VARCHAR(50), Destination VARCHAR(50), TravelDate DATE, SeatNumber INT, TicketFare DECIMAL(10,2). PassengerGender is nullable to preserve existing bookings created before gender selection was added. TicketFare is a snapshot, so changing a bus fare does not alter existing tickets.
- `UNIQUE (BusNumber, TravelDate, SeatNumber)` prevents double booking, even for two simultaneous requests.
- Indexes on (Source, Destination), TravelDate and PassengerName speed up reports.

## 6. Entity & repository
`BusBooking` maps to `BusBookings` with `@Entity`, `@Table`, `@Id`, `@GeneratedValue(IDENTITY)`, `@Column`. `BusRepository extends JpaRepository<BusBooking,Integer>` with:
`findBySourceIgnoreCaseAndDestinationIgnoreCase`, `findByTravelDate`, `findByPassengerNameIgnoreCase`, plus
`existsBy…SeatNumber` (new booking) and `existsBy…SeatNumberAndBookingIdNot` (update — excludes the booking being edited).

## 7. Service validations
Passenger/bus/source/destination not blank · inputs trimmed (bus number upper-cased) · source ≠ destination (case-insensitive) · seat 1–50 · travel date today or future · fare is loaded from the selected bus, not trusted from the booking request · duplicate seat rejected (409) · booking must exist for get/update/delete (404). A DB unique-violation caused by concurrent requests is also converted to a clean 409 message.

## 8. API (base `/api/v1/bus-bookings`)
| Operation | Method & Path | Success |
|---|---|---|
| Add | POST `/` | 201 + DTO |
| List | GET `/` | 200 |
| Get | GET `/{id}` | 200 / 404 |
| Update | PUT `/{id}` | 200 |
| Cancel | DELETE `/{id}` | 204 |
| Route report | GET `/reports/route?source=Mangalore&dest=Bangalore` | 200 |
| Date report | GET `/reports/date?travelDate=2026-12-15` | 200 |
| Passenger report | GET `/reports/passenger?passengerName=Chetan` | 200 |
| Seat availability | GET `/seats?busNumber=KA19-F1234&travelDate=2026-12-15` | 200 + booked seat numbers |
| Gender-aware seat availability | GET `/seats/availability?busNumber=KA19-F1234&travelDate=2026-12-15&passengerGender=MALE` | 200 + occupied and gender-restricted seats |
| Buses and fares | GET `/api/v1/buses` | 200 |
| Available buses for a date | GET `/api/v1/buses/available?travelDate=2026-12-15` | 200 + buses with seats remaining |
| Add/update a bus fare | PUT `/api/v1/buses` | 200 + bus and fare |

Set a bus fare with `{"busNumber":"KA19-F1234","farePerSeat":850.00}`. The booking screen displays the configured fare and applies it automatically. Seats already booked for the selected bus and date are disabled; the final booking is still checked by the database to prevent concurrent double-booking.

The booking workflow collects passenger name and gender, route, travel date, bus, seat and fare in that order. The available-buses endpoint excludes full buses and returns each bus's remaining seat count and fare, accounting for gender-restricted adjacent seats when `passengerGender` is provided. When editing a ticket, pass `excludeBookingId` so its current seat does not make the bus appear full.

On startup, buses already present in `BusBookings` are added to `BusFares` using the fare on their earliest booking. Review or update those fares with **Add bus / set fare** in the UI.

Sample body:
```json
{"passengerName":"Chetan Shetty","passengerGender":"MALE","busNumber":"KA19-F1234","source":"Mangalore",
 "destination":"Bangalore","travelDate":"2026-12-15","seatNumber":12,"ticketFare":850.00}
```
Errors return JSON: `{"timestamp":…,"status":409,"error":"Conflict","message":"Seat 12 on bus … is already booked …"}`
(400 validation, 404 not found, 409 duplicate seat, 500 unexpected).

## 9. Configure MySQL
1. Install MySQL Server + Workbench; make sure the server is running.
2. (Optional) run `database.sql` in Workbench. The app also auto-creates the DB/table on first start.
3. Configure the database credentials with environment variables; do not commit passwords:
   - PowerShell: `$env:DB_USERNAME="root"; $env:DB_PASSWORD="your-MySQL-password"`
   - Leave `DB_PASSWORD` unset only if your local MySQL account has no password.

## 10. Import into Eclipse
`File → Import → Maven → Existing Maven Projects` → select the extracted `Bus-Travel-Booking-Management` folder → Finish. Wait for dependencies to download. Project JDK must be 17 (`Project → Properties → Java Compiler`).

## 11. Run
Set `DB_USERNAME` and `DB_PASSWORD` in the terminal first, then right-click `BusTravelBookingApplication.java` → *Run As → Java Application* (or run `mvn spring-boot:run`). Console should show "Started BusTravelBookingApplication" on port 8080.
Run tests: right-click `BusBookingServiceImplTest` → *Run As → JUnit Test* (or `mvn test`; no database needed).

## 12. Test with Postman
Import `Bus_Travel_Booking_API.postman_collection.json`. Run requests 1→8 in order (IDs assume the first booking has ID 1). The folder *Negative test examples* shows 400/404/409 cases. Run request 1 twice to see the duplicate-seat 409.

## 13. Open the frontend
Start the app, then browse to **http://localhost:8080/** (served from `src/main/resources/static`). Bootstrap loads from a CDN, so internet access is needed for styling.

## 14. Deploy to Railway
1. Create a Railway project and add a private **MySQL** service.
2. Add a service from the GitHub repository `chetangurappamali-creator/bus-travel-booking-application`. Railway detects the root `Dockerfile` and builds the Java 17 app.
3. In the app service's Variables, add:
   - `DB_URL=jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`
   - `DB_USERNAME=${{MySQL.MYSQLUSER}}`
   - `DB_PASSWORD=${{MySQL.MYSQLPASSWORD}}`
   Replace `MySQL` in the variable references if the database service has a different name. Keep the database private.
4. Deploy the app, then use the app service's **Settings → Networking → Generate Domain** to create its public URL.
5. Open the public domain and verify the booking page and API load. Database credentials are injected as service variables; do not commit them.

The app reads Railway's injected `PORT` automatically. The Railway MySQL service persists booking and fare data independently of app redeployments.

## 15. Common errors
| Problem | Fix |
|---|---|
| `Access denied for user 'root'` | Check `DB_USERNAME` and `DB_PASSWORD` environment variables |
| `Communications link failure` | MySQL not running / wrong port |
| `Port 8080 already in use` | Stop other app or change `server.port` |
| Eclipse red errors / `release version 17 not supported` | Use JDK 17 and *Maven → Update Project* |
| Table `busbookings` doesn't exist (Linux) | Keep the `physical-strategy` line in application.properties |
| 400 on date | Use `yyyy-MM-dd` |

## 16. Folder structure
```
Bus-Travel-Booking-Management/
├── pom.xml
├── database.sql
├── README.md
├── Bus_Travel_Booking_API.postman_collection.json
└── src/
    ├── main/java/com/college/busbooking/
    │   ├── BusTravelBookingApplication.java
    │   ├── controller/BusBookingController.java
    │   ├── service/BusBookingService.java, BusBookingServiceImpl.java
    │   ├── repository/BusRepository.java
    │   ├── entity/BusBooking.java
    │   ├── dto/BusBookingDTO.java
    │   ├── mapper/BusBookingMapper.java
    │   └── exception/ (GlobalExceptionHandler + 3 custom exceptions)
    ├── main/resources/
    │   ├── application.properties
    │   └── static/ index.html, css/style.css, js/app.js
    └── test/java/com/college/busbooking/service/BusBookingServiceImplTest.java
```
