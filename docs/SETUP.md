# NIRMAN setup

## Spatial backend

The published service is the MySQL Spatial version. Older design material also shows a PostGIS experiment. The repository includes the app logic, an Android client and local examples. It excludes private survey layers and precomputed indexes.

1. Create an isolated MySQL 8 database named `nirman` and a dedicated user. In `backend`, create a Python 3.11 environment and install `python -m pip install -r requirements.txt`.
2. Copy `.env.example` to `.env` and fill in the local MySQL password. Use `python app.py --help` to inspect the available modes.
3. Only use trusted, licensed source files. Check coordinate order, units, coverage and dates. Put prepared inputs under `backend/runtime/extracted/` or point `NIRMAN_DATA_DIR` at a private working folder.
4. Run `python app.py setup` against the disposable database. This may download a model and write derived indexes. Avoid the reset option on any database you care about.
5. Run `python app.py serve --host 127.0.0.1 --port 8080`. Stop the demo server first if it is using this port. Visit [health](http://127.0.0.1:8080/api/nirman/health).

| Route under `/api/nirman` | Purpose |
| --- | --- |
| `GET /health` | Local availability checks |
| `GET /datasets` | Data coverage inventory |
| `POST /analyze` | Evaluate a supplied latitude and longitude against available layers |
| `POST /explain` | Retrieve supporting snippets from a locally built index |

The native map can contact third-party tile and search services. The browser demo uses only fictional geometry. The backend is a local prototype without a shared account system.

## Android client

Open the [android](../android) directory in Android Studio. Use JDK 17 and install the compile SDK requested in the app module. Sync Gradle. From that directory run `./gradlew assembleDebug` on macOS or Linux, or `gradlew.bat assembleDebug` on Windows. The debug emulator uses `10.0.2.2:8080` for its host. Do not put a private network address, signing key or password in source control.

## Verification scope

The browser scenario and [standalone tests](../test_example.py) are the reproducible examples. A complete Android build, physical-device session and live data integration require a separate development environment.
