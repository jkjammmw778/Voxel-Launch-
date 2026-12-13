# Custom Java Launcher

A lightweight, custom Java application launcher built with Java and generated with the assistance of Google AI Studio.

## Features

* **Fast & Lightweight:** Minimal overhead for launching Java applications or games.
* **Custom Arguments:** Easily configure JVM flags, memory allocation (`-Xmx`, `-Xms`), and launch parameters.
* **User-Friendly Interface:** Clean, straightforward UI for managing profiles and launch settings.
* **Cross-Platform:** Runs on Windows, macOS, and Linux wherever a compatible Java Runtime Environment (JRE) is installed.

## Prerequisites

Before running or building the launcher, ensure you have the following installed:

* **Java Development Kit (JDK):** Version 17 or higher (or your target Java version).
* **Git:** For cloning the repository.
* **Build Tool (Optional):** Maven or Gradle, if included in your project structure.

## Installation & Setup

### Option 1: Download Pre-built Release (Recommended for Users)
1. Go to the **Releases** section on the right side of this GitHub repository.
2. Download the latest `.jar` or `.exe` file.
3. Double-click the file to run, or execute it via terminal:
   ```bash
   java -jar CustomJavaLauncher.jar
   ```

### Option 2: Build from Source (For Developers)
1. **Clone the repository:**
   ```bash
   git clone https://github.com
   cd YOUR_REPO_NAME
   ```
2. **Compile the code:**
   *If using plain `javac`:*
   ```bash
   mkdir out
   javac -d out src/**/*.java
   ```
   *If using Maven:*
   ```bash
   mvn clean package
   ```
3. **Run the launcher:**
   ```bash
   java -cp out Main
   ```
   *(Replace `Main` with the actual name of your main entry-point class).*

## Usage

1. Open the launcher.
2. Set the path to your target `.jar` file or Java executable.
3. *(Optional)* Adjust your preferred RAM allocation and JVM arguments.
4. Click **Launch**.

## Built With

* **Java** — Core programming language
* **Google AI Studio** — Code generation and architecture assistance

## Contributing

Contributions, issues, and feature requests are welcome! Feel free to check the [issues page](https://github.com) or submit a pull request.

## License

This project is open-source and available under the [MIT License](LICENSE).

