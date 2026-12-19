# Classroom Monitor

Displays classroom availability on TVs, mainly in schools.
Intended for Raspberry Pi and similar small computers connected to a display.

## Contents

- [Installation](#installation)
- [Configure and run](#configure-and-run)
- [Start after desktop login](#start-after-desktop-login)
- [Previously verified setup](#previously-verified-setup)
- [Development](#development)

## Installation

### Compatibility

The current Java 25 and JavaFX 27 build works on macOS; Raspberry Pi testing is still pending.
The instructions below target 64-bit computers. For the earlier Raspberry Pi 1 and 2 deployment,
see [Previously verified setup](#previously-verified-setup).

### Requirements

- A computer supported by the selected 64-bit operating system and Java runtime.
- A standard Java 25 runtime for that operating system and processor.
- A desktop with windows and menus running on the connected TV or monitor.
- An application package for the display computer, such as Linux ARM64 for a 64-bit Raspberry Pi.

Java code runs across platforms, but JavaFX also includes graphics libraries specific to the system and processor.
The current package includes only the libraries selected when it was built.

### Install the operating system

Use [Raspberry Pi Imager][imager] to select a 64-bit Raspberry Pi OS image with the desktop.
Choose a Pi model that supports that image. Raspberry Pi OS Lite does not include the desktop needed by this setup.

As of December 2026, the current Raspberry Pi OS is based on Debian 13, called Trixie.
Use it as a starting point for testing.
See the [official OS documentation][pi-os] and [download page][pi-downloads] for available images.
Connect the Pi to the TV and complete the desktop setup.

### Install Java and obtain the application

Install Java 25 for Linux ARM64.
Apply the operating system's updates, then check:

```bash
java --version
```

Java should report version 25.
JavaFX also needs the Linux graphics libraries described in the [OpenJFX documentation][openjfx].

Obtain a JAR built for Linux ARM64, or follow [Development](#development) to build one on the Pi.
Create a folder for the application:

```bash
mkdir -p "$HOME/classroom-monitor-display"
```

Place the JAR there and name it `classroom-monitor.jar`.
Place a copy of `app.properties.example` there and name it `app.properties`, unless a configuration already exists.

## Configure and run

Start with `api.test-mode=TRUE` in `app.properties`.
Set the service address, credentials, building, floors, header, and update interval for the school.
Keep real credentials in the local configuration file. Set `api.test-mode=FALSE` when testing real classroom data.

Open a terminal on the display computer's desktop and run:

```bash
cd "$HOME/classroom-monitor-display"
java --enable-native-access=ALL-UNNAMED -jar classroom-monitor.jar
```

The native-access option allows JavaFX to load its graphics libraries without Java 25's access warning.
Java 25 normally still starts the application without it; the option is recommended.

Use Escape to exit. Logs are written to `logs/` in this directory, which must be writable by the display user.

## Start after desktop login

Configure automatic desktop login if appropriate for the school's display setup.
Start the application once the desktop is visible on the TV, using the account that is logged in.

For a Raspberry Pi OS desktop using labwc, append the following to `~/.config/labwc/autostart`.
Create the directory and file if needed, and retain any existing entries.
Replace `/absolute/path/to/jdk-25` with the installed JDK's path:

```sh
(
   cd "$HOME/classroom-monitor-display" || exit
   exec /absolute/path/to/jdk-25/bin/java --enable-native-access=ALL-UNNAMED -jar classroom-monitor.jar
) &
```

This example follows the desktop startup method in [Raspberry Pi's display tutorial][pi-startup].
Other desktop environments may use a different startup method.
It starts the application at login but does not restart it after a crash.

Configure display blanking and the TV's sleep settings for the intended school hours.

## Previously verified setup

The earlier application was verified on Raspberry Pi generations 1 and 2.

<details>
<summary>Earlier Raspberry Pi 1 and 2 setup</summary>

The original installation notes recorded:

- Raspberry Pi OS Lite, 32-bit Buster image: `2021-05-07-raspios-buster-armhf-lite.img`.
- Java 11.0.12+7 for ARM32, with JavaFX included in the runtime.
- Xorg installed separately, with the JavaFX Monocle option used at startup.

Keep that application and setup for older devices until a replacement has been tested.

</details>

## Development

Build from source or run the application in an IDE.

<details>
<summary>Build and IDE instructions</summary>

### Requirements and build

Use a standard JDK 25 and Maven 3.9.16 or a newer stable Maven 3 release.
The build was verified with IntelliJ's bundled Maven 3.9.16.
Set `JAVA_HOME` to that JDK and confirm Maven uses it:

```bash
mvn --version
mvn clean install
```

The project uses Spring Boot 4.2.1 and JavaFX 27.0.1.1.
Maven downloads JavaFX and its native libraries for the build computer's operating system and processor.
Build on the target platform: a Mac-built JAR cannot be deployed directly to a Raspberry Pi.

After building on the target platform, copy the JAR to the display folder:

```bash
cp target/classroom-monitor-1.6.jar "$HOME/classroom-monitor-display/classroom-monitor.jar"
```

### Run during development

If `app.properties` does not exist in the project directory, copy `app.properties.example` to it.
The example uses test mode and example credentials. The local `app.properties` file is ignored by Git.

```bash
mvn spring-boot:run
```

The Maven run command supplies the native-access option automatically.

### IntelliJ configuration

Select the same JDK for the Project SDK, Maven importer, Maven runner, and run configuration.
For a direct run configuration, use:

- Main class: `lt.pavilonis.classroommonitor.ClassroomMonitorApplication`
- Recommended VM options: `--enable-native-access=ALL-UNNAMED`
- Working directory: the project directory containing `app.properties`

</details>

[imager]: https://www.raspberrypi.com/software/
[pi-os]: https://www.raspberrypi.com/documentation/computers/os.html
[pi-downloads]: https://www.raspberrypi.com/software/operating-systems/
[pi-startup]: https://www.raspberrypi.com/tutorials/how-to-use-a-raspberry-pi-in-kiosk-mode/
[openjfx]: https://openjfx.io/openjfx-docs/
