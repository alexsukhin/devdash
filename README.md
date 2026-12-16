# DevDash

A desktop dashboard for your working day: a task board, focus timer, typing test and your GitHub activity in one window.

[Video of the first version](https://www.youtube.com/watch?v=IDvA0TmgDBk)

![Tasks, timer, typing test and GitHub commits in the light theme](docs/dashboard-light.png)

- Light and [dark](docs/dashboard-dark.png) themes.
- Everything stays in one file on your computer.
- Works offline, apart from the GitHub panel.

## Run it

You need JDK 21 or newer, with `JAVA_HOME` pointing at it.

```
.\mvnw.cmd javafx:run    Windows
./mvnw javafx:run        macOS and Linux
```

Updating from the first version? Read [this](docs/details.md#updating-from-the-first-version) first.

Built with Java, JavaFX and SQLite. [Shortcuts, security and how it works](docs/details.md).

Made by Alexander Sukhin, summer 2025.
