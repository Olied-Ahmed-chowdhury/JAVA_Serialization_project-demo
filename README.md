# Hotel Reservation System

A desktop hotel management application built with Java Swing. It demonstrates Java object serialization by saving room, guest, and reservation records to local files and loading them again when the application is used.

**Repository:** [JAVA_Serialization_project-demo](https://github.com/Olied-Ahmed-chowdhury/JAVA_Serialization_project-demo)

## Features

- Manage rooms, including room type, bed type, and price.
- Register and update guest details.
- Create, update, search, and remove reservations.
- Persist application records locally using Java serialization.
- Provide a graphical desktop interface with a dashboard and splash screen.

## Requirements

- JDK 8 or later
- A desktop environment capable of displaying Swing windows

The application uses only Java SE libraries; no external dependencies or build tool are required.

## Run

Open a terminal in the `HotelReservationSystem` directory, compile the source, then launch the main class:

```powershell
javac HotelManagement.java
java HotelManagement
```

On Windows, you can get there from the repository root with:

```powershell
Set-Location .\HotelReservationSystem
javac HotelManagement.java
java HotelManagement
```

## Data Files

The application reads and writes `rooms.dat`, `cust.dat`, and `res.dat` in its current working directory. Run it from `HotelReservationSystem` so these files stay alongside the application assets. Back up these files before replacing or deleting them.

Java serialization is intended here for the application's own data files. Do not load `.dat` files from untrusted sources.

## Project Layout

```text
HotelReservationSystem/
	HotelManagement.java   Application source and entry point
	*.class                Precompiled Java classes
	*.dat                  Serialized room, guest, and reservation data
	*.jpg, *.png           Interface images and icons
```

## Tests

No automated test suite is included in this repository yet.
