# DevDash

A desktop dashboard for a working day: tasks and sprints, a focus timer, a typing test, and recent GitHub commits. Built with Java, JavaFX and SQLite.

![Tasks, timer, typing test and GitHub commits in the light theme](docs/dashboard-light.png)

There is also a [dark theme](docs/dashboard-dark.png). The screenshots use made-up data. A [video of the first version](https://www.youtube.com/watch?v=IDvA0TmgDBk) is on YouTube.

## Run it

You need JDK 21 or newer, with `JAVA_HOME` pointing at it. Maven downloads itself the first time.

```
.\mvnw.cmd javafx:run    Windows
./mvnw javafx:run        macOS and Linux
```

Run the tests with `.\mvnw.cmd test`.

The database is created on first run:

- Windows: `%APPDATA%\DevDash\database.db`
- macOS: `~/Library/Application Support/DevDash/database.db`
- Linux: `~/.local/share/DevDash/database.db`

### Updating from the first version

The first time DevDash opens a database from the first version, it saves a copy beside it, such as `database-backup-2026-01-31-101500.db`, and checks the copy before changing anything. If that fails, DevDash says why and closes without touching the database.

The copy holds everything the old file did, including passwords and a GitHub token as plain text. Delete it once you are happy with the new version.

## Keys

| Key | What it does |
| --- | --- |
| Ctrl+N | New task |
| Arrow keys | Go to another task |
| Enter, Delete | Edit or delete the selected task |
| Ctrl+Left, Ctrl+Right | Move the selected task between columns |
| Esc | New typing test, while the text is selected |

## Decisions

- **SQLite, no server.** Everything stays in one file on the computer, and the app works offline apart from the GitHub panel.
- **Passwords** are hashed with PBKDF2 and a random salt. Accounts from the first version, which stored the password itself, are upgraded the next time they log in.
- **The GitHub token** is protected with Windows data protection, through [JNA](https://github.com/java-native-access/jna), so only the Windows account that saved it can read it. A token saved by the first version is protected the next time its account logs in. On macOS and Linux it is stored as plain text. Either way, use a token with read-only access.
- **Accounts keep people's boards apart; they do not protect the file.** Tasks and times in the database are not encrypted.
- **GitHub requests run on a background thread.** An answer that arrives after the filters have changed is ignored. At most 5,000 commits are read.
- **Focus time** counts only while the timer is running, so pauses are left out.
- **The typing trend** leaves out results more than 1.5 interquartile ranges from the middle half, so one interrupted test does not bend the line.
- **The timer card fills up** as a session goes by, so the time left can be read at a glance.

## Code

- `model` has the logic and database access, with no JavaFX, so the tests need no window.
- `controller` connects the models to the layouts in `resources/.../fxml`.
- `helper` has the database connection, session, themes and dialogs.

To draw the screenshots without opening a window, run `.\mvnw.cmd test "-Dtest=Screenshots" "-Ddevdash.shots=target/shots"`.

Poppins is included under the [SIL Open Font License](src/main/resources/fonts/Poppins-OFL.txt).

Made by Alexander Sukhin, summer 2025.
